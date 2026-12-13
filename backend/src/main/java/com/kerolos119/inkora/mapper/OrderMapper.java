package com.kerolos119.inkora.mapper;

import com.kerolos119.inkora.document.Order;
import com.kerolos119.inkora.dto.OrderDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface OrderMapper extends BaseMapper<OrderDto, Order> {

    @Override
    @Mapping(target = "shippingAddress", source = "shippingDetails.address")
    @Mapping(target = "shippingPhone",   source = "shippingDetails.phoneNumber")
    @Mapping(target = "shippingName",    source = "shippingDetails.name")
    @Mapping(target = "shippingCity",    source = "shippingDetails.city")
    @Mapping(target = "orderStatus",     source = "status")
    @Mapping(target = "usersId",         source = "userId")
    @Mapping(target = "items",           source = "orderItems")
    OrderDto toDto(Order entity);

    @Override
    @Mapping(target = "shippingDetails.address",     source = "shippingAddress")
    @Mapping(target = "shippingDetails.phoneNumber", source = "shippingPhone")
    @Mapping(target = "shippingDetails.name",        source = "shippingName")
    @Mapping(target = "shippingDetails.city",        source = "shippingCity")
    @Mapping(target = "status",      source = "orderStatus")
    @Mapping(target = "userId",      source = "usersId")
    @Mapping(target = "orderItems",  source = "items")
    @Mapping(target = "paymentMethod",
            expression = "java(dto.getPaymentMethod() == null ? null :" +
                    "com.kerolos119.inkora.model.PaymentMethod.valueOf(dto.getPaymentMethod().toUpperCase()))")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "orderNumber", ignore = true)
    @Mapping(target = "subtotal", ignore = true)
    @Mapping(target = "shippingFee", ignore = true)
    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "version",   ignore = true)
    Order toEntity(OrderDto dto);

    @Override
    @Mapping(target = "id",      ignore = true)
    @Mapping(target = "shippingDetails.address",     source = "shippingAddress")
    @Mapping(target = "shippingDetails.phoneNumber", source = "shippingPhone")
    @Mapping(target = "shippingDetails.name",        source = "shippingName")
    @Mapping(target = "shippingDetails.city",        source = "shippingCity")
    @Mapping(target = "status",      source = "orderStatus")
    @Mapping(target = "userId",      source = "usersId")
    @Mapping(target = "orderItems",  source = "items")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "orderNumber", ignore = true)
    @Mapping(target = "subtotal", ignore = true)
    @Mapping(target = "shippingFee", ignore = true)
    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "version",   ignore = true)
    void updateToEntity(OrderDto dto, @MappingTarget Order entity);

}