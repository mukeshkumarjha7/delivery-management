package io.github.mukesh.deliverymanagement.order.dto;

import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.shift.models.Shift;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record DriverShiftScheduleDto(
        Long shiftId,
        LocalDate shiftDate,
        LocalTime startTime,
        LocalTime endTime,
        String status,
        List<OrderInfo> orders
) {

    public record OrderInfo(
            Long orderId,
            String status,
            Long locationId,
            String locationName,
            String locationAddress,
            List<ItemInfo> items
    ) {}

    public record ItemInfo(
            Long productId,
            String productName,
            BigDecimal assignedQuantity,
            BigDecimal deliveredQuantity
    ) {}

    public static DriverShiftScheduleDto from(Shift shift, List<Order> orders) {
        List<OrderInfo> orderInfos = orders.stream()
                .map(order -> new OrderInfo(
                        order.getId(),
                        order.getStatus().name(),
                        order.getDestinationLocation() != null ? order.getDestinationLocation().getId() : null,
                        order.getDestinationLocation() != null ? order.getDestinationLocation().getName() : null,
                        order.getDestinationLocation() != null ? order.getDestinationLocation().getAddress() : null,
                        order.getItems().stream()
                                .map(item -> new ItemInfo(
                                        item.getProduct().getId(),
                                        item.getProduct().getName(),
                                        item.getAssignedQuantity(),
                                        item.getDeliveredQuantity()))
                                .toList()))
                .toList();

        return new DriverShiftScheduleDto(
                shift.getId(),
                shift.getShiftDate(),
                shift.getStartTime(),
                shift.getEndTime(),
                shift.getStatus().name(),
                orderInfos);
    }
}
