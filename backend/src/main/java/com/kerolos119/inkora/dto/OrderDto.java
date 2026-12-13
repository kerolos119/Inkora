package com.kerolos119.inkora.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.kerolos119.inkora.model.OrderItem;
import com.kerolos119.inkora.model.OrderStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class OrderDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String id;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String orderNumber;

    @NotBlank(message = "shipping address is required")
    private String shippingAddress;

    @NotBlank(message = "shipping phone is required")
    private String shippingPhone;
    private String shippingName;
    private String shippingCity;

    @Size(max = 5000, message = "note must not exceed 5000 character")
    private String note;

    @NotBlank(message = "payment method is required")
    private String paymentMethod;

    private String paymentReference;

    @NotEmpty(message = "order items are required")
    private List<OrderItem> items;

    @JsonProperty(access =  JsonProperty.Access.READ_ONLY)
    private String usersId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private OrderStatus orderStatus;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal subtotal;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal shippingFee;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal totalAmount;

}
