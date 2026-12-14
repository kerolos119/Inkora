package com.kerolos119.inkora.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.mongodb.client.result.UpdateResult;
import com.kerolos119.inkora.document.Book;
import com.kerolos119.inkora.document.Cart;
import com.kerolos119.inkora.document.Order;
import com.kerolos119.inkora.document.Users;
import com.kerolos119.inkora.dto.OrderDto;
import com.kerolos119.inkora.exception.CustomException;
import com.kerolos119.inkora.exception.ExceptionMessage;
import com.kerolos119.inkora.mapper.OrderMapper;
import com.kerolos119.inkora.model.CartItem;
import com.kerolos119.inkora.model.EmailMessages;
import com.kerolos119.inkora.model.OrderItem;
import com.kerolos119.inkora.model.OrderStatus;
import com.kerolos119.inkora.repository.BookRepository;
import com.kerolos119.inkora.repository.CartRepository;
import com.kerolos119.inkora.repository.OrderRepository;
import com.kerolos119.inkora.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);


    private final CartRepository cartRepo;
    private final OrderRepository orderRepo;
    private final OrderMapper orderMapper;
    private final CartService cartService;
    private final EmailServices emailServices;
    private final EmailMessages emailMessages;
    private final UserRepository userRepo;
    private final BookRepository bookRepo;
    private final MongoTemplate template;
    private final ShippingSettingService shippingSettingService;
    private final SequenceService sequenceService;

    public OrderDto checkout() {
        String userId = getUserId();

        // Refresh prices and stock quantities before processing
        cartService.getCart();
        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new CustomException(ExceptionMessage.CART_NOT_FOUND));

        if (cart.getCartItems().isEmpty()) {
            throw new CustomException(ExceptionMessage.CART_EMPTY);
        }

        // Reject checkout if any item is out of stock (quantity was zeroed during refresh)
        boolean hasOutOfStockItem = cart.getCartItems().stream()
                .anyMatch(i -> i.getQuantity() == 0);
        if (hasOutOfStockItem) {
            throw new CustomException(ExceptionMessage.STOCK_EXCEEDED, HttpStatus.CONFLICT);
        }

        // Pre-validate stock for every item before touching orders or stock counters.
        // This is an optimistic read — the atomic decrement below is the true guard.
        for (CartItem item : cart.getCartItems()) {
            Book book = bookRepo.findById(item.getBookId())
                    .orElseThrow(() -> new CustomException(ExceptionMessage.BOOK_NOT_FOUND));
            if (book.getStock() < item.getQuantity()) {
                throw new CustomException(ExceptionMessage.STOCK_EXCEEDED, HttpStatus.CONFLICT);
            }
        }

        // Persist the order first so we have an ID before touching stock.
        // If the stock decrement subsequently fails we delete the order and
        // re-increment any already-decremented books (compensating transaction).
        Order order = buildOrder(userId, cart);
        Order savedOrder = orderRepo.save(order);

        // Atomically decrement stock for every item.
        // The Criteria checks stock >= quantity so the update only applies when
        // there is enough stock — preventing overselling even under concurrent requests.
        List<CartItem> decremented = new ArrayList<>();
        try {
            for (CartItem item : cart.getCartItems()) {
                Query query = new Query(
                        Criteria.where("_id").is(new ObjectId(item.getBookId()))
                                .and("stock").gte(item.getQuantity())
                );
                Update update = new Update().inc("stock", -item.getQuantity());
                UpdateResult result = template.updateFirst(query, update, Book.class);

                if (result.getMatchedCount() == 0) {
                    // Stock was insufficient — compensate and abort
                    abortOrder(decremented, savedOrder);
                    throw new CustomException(ExceptionMessage.STOCK_EXCEEDED, HttpStatus.CONFLICT);
                }
                decremented.add(item);
            }
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            // Unexpected error — still compensate to keep stock consistent
            abortOrder(decremented, savedOrder);
            throw e;
        }

        cart.getCartItems().clear();
        try {
            cartRepo.save(cart);
        } catch (OptimisticLockingFailureException e) {
            Cart freshCart = cartRepo.findByUserId(userId).orElse(null);
            if (freshCart != null) {
                freshCart.getCartItems().clear();
                cartRepo.save(freshCart);
            }
        }

        Users user = userRepo.findById(userId).orElse(null);
        if (user != null) {
            try {
                emailServices.sendHtmlMail(user.getEmail(),
                        emailMessages.orderConfirmation(
                                user.getUsername(),
                                savedOrder.getId(),
                                savedOrder.getOrderItems(),
                                savedOrder.getTotalAmount()
                        )
                );
            } catch (Exception e) {
                // the order is already saved - a mail problem must not fail the checkout
                log.warn("Order {} saved but confirmation email failed: {}", savedOrder.getId(), e.getMessage());
            }
        }

        return orderMapper.toDto(savedOrder);
    }

    private Order buildOrder(String userId, Cart cart) {
        Order order = new Order();
        order.setUserId(userId);
        order.setOrderItems(cart.getCartItems().stream()
                .map(i -> OrderItem.builder()
                        .bookId(i.getBookId())
                        .bookTitle(i.getBookTitle())
                        .quantity(i.getQuantity())
                        .price(i.getPrice())
                        .build())
                .toList());

        order.setStatus(OrderStatus.PENDING);
        order.setOrderedAt(Instant.now());
        order.setOrderNumber(sequenceService.nextOrderNumber());
        BigDecimal subtotal = cart.calculateTotalPrice();
        BigDecimal shippingFee = shippingSettingService.feeFor(subtotal);
        order.setSubtotal(subtotal);
        order.setShippingFee(shippingFee);
        order.setTotalAmount(subtotal.add(shippingFee));
        return order;
    }

    /** Undo a failed checkout: give the stock back, then remove the order. Never throws. */
    private void abortOrder(List<CartItem> decremented, Order savedOrder) {
        rollbackStock(decremented);
        try {
            orderRepo.delete(savedOrder);
        } catch (Exception e) {
            log.error("Checkout rollback: could not delete order {} - please remove it manually", savedOrder.getId(), e);
        }
    }

    private void rollbackStock(List<CartItem> decremented) {
        for (CartItem item : decremented) {
            try {
                template.updateFirst(
                        Query.query(Criteria.where("_id").is(new ObjectId(item.getBookId()))),
                        new Update().inc("stock", item.getQuantity()),
                        Book.class
                );
            } catch (Exception e) {
                // keep going so the other books still get their stock back
                log.error("Checkout rollback: could not restore {} x book {}", item.getQuantity(), item.getBookId(), e);
            }
        }
    }

    private String getUserId() {
        return SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal()
                .toString();
    }
}