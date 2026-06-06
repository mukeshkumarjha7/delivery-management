package io.github.mukesh.deliverymanagement.order.dto;

import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;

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
        VehicleInfo vehicle,
        List<OrderInfo> orders
) {

    public record VehicleInfo(
            Long vehicleId,
            String plateNumber,
            String model,
            BigDecimal capacity
    ) {}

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
        Vehicle v = shift.getVehicle();
        VehicleInfo vehicleInfo = v == null ? null :
                new VehicleInfo(v.getId(), v.getPlateNumber(), v.getModel(), v.getCapacity());

        List<OrderInfo> orderInfos = orders.stream()
                .map(order -> new OrderInfo(
                        order.getId(),
                        order.getStatus().name(),
                        order.getLocation().getId(),
                        order.getLocation().getName(),
                        order.getLocation().getAddress(),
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
                vehicleInfo,
                orderInfos);
    }
}
