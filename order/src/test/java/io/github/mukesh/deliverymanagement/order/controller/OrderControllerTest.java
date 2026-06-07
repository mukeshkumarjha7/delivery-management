package io.github.mukesh.deliverymanagement.order.controller;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.consignment.dto.DispatchRequestDto;
import io.github.mukesh.deliverymanagement.consignment.dto.DispatchResultDto;
import io.github.mukesh.deliverymanagement.consignment.service.DispatchService;
import io.github.mukesh.deliverymanagement.consignment.service.DriverLocationService;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.order.dto.OrderCreateDto;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderItem;
import io.github.mukesh.deliverymanagement.order.service.OrderService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.user.models.User;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock private OrderService orderService;
    @Mock private DispatchService dispatchService;
    @Mock private DriverLocationService driverLocationService;
    @InjectMocks private OrderController controller;

    private Order makeOrder() {
        User user = new User("raj@test.com", "hash", UserRole.DRIVER);
        ReflectionTestUtils.setField(user, "id", 1L);
        Driver driver = new Driver("Raj", "LIC001", "555");
        ReflectionTestUtils.setField(driver, "id", 1L);
        driver.assignUser(user);
        Shift shift = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        ReflectionTestUtils.setField(shift, "id", 10L);
        shift.assignDriver(driver);

        Location source = new Location("Delhi-Hub", "Addr", LocationType.HUB,
                new BigDecimal("28.6"), new BigDecimal("77.2"));
        ReflectionTestUtils.setField(source, "id", 1L);
        Location dest = new Location("Mumbai-Hub", "Addr", LocationType.HUB,
                new BigDecimal("19.0"), new BigDecimal("72.8"));
        ReflectionTestUtils.setField(dest, "id", 2L);

        Order order = new Order(source, dest, LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0),
                List.of(new OrderItem(1L, new BigDecimal("100.00"))));
        ReflectionTestUtils.setField(order, "id", 1L);
        order.markDispatched(shift);
        return order;
    }

    private DispatchResultDto emptyDispatchResult() {
        return new DispatchResultDto(1L, "Route A", false, List.of());
    }

    private HttpServletRequest adminReq() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("ADMIN");
        lenient().when(req.getAttribute("currentUserId")).thenReturn(99L);
        return req;
    }

    private HttpServletRequest driverReq(Long userId) {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        when(req.getAttribute("currentUserId")).thenReturn(userId);
        return req;
    }

    private OrderCreateDto makeDto() {
        return new OrderCreateDto("Delhi-Hub", "Mumbai-Hub", LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0),
                List.of(new OrderCreateDto.ItemDto(1L, new BigDecimal("100.00"))));
    }

    @Test
    void findAll_returns200() {
        when(orderService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(null, 0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findAll_byDate_returns200() {
        var date = java.time.LocalDate.of(2026, 6, 7);
        when(orderService.findByDate(date)).thenReturn(List.of());
        assertThat(controller.findAll(date, 0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(orderService.findById(1L)).thenReturn(makeOrder());
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findByDriver_returns200() {
        when(orderService.findByDriverId(1L)).thenReturn(List.of());
        assertThat(controller.findByDriver(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void driverSchedule_returns200() {
        when(orderService.getDriverSchedule(1L)).thenReturn(List.of());
        assertThat(controller.driverSchedule(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        Order order = makeOrder();
        OrderCreateDto dto = makeDto();
        when(orderService.create(dto)).thenReturn(order);
        when(dispatchService.dispatch(any(DispatchRequestDto.class))).thenReturn(emptyDispatchResult());
        when(orderService.markDispatched(anyLong(), nullable(Long.class))).thenReturn(order);

        var resp = controller.create(adminReq(), dto);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        verify(orderService).create(dto);
        verify(dispatchService).dispatch(any());
        verify(orderService).markDispatched(anyLong(), any());
    }

    @Test
    void create_asDriver_throwsForbidden() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        assertThatThrownBy(() -> controller.create(req, makeDto()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void dispatch_asAdmin_returns201() {
        Order order = makeOrder();
        when(orderService.findById(1L)).thenReturn(order);
        when(dispatchService.dispatch(any(DispatchRequestDto.class))).thenReturn(emptyDispatchResult());
        when(orderService.markDispatched(anyLong(), nullable(Long.class))).thenReturn(order);

        var resp = controller.dispatch(adminReq(), 1L);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void dispatch_asDriver_throwsForbidden() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        assertThatThrownBy(() -> controller.dispatch(req, 1L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void start_asOwner_returns200() {
        Order order = makeOrder();
        when(orderService.start(1L, 1L, false)).thenReturn(order);
        var resp = controller.start(driverReq(1L), 1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Order started");
    }

    @Test
    void complete_asOwner_returns200() {
        Order order = makeOrder();
        when(orderService.complete(1L, 1L, false)).thenReturn(order);
        assertThat(controller.complete(driverReq(1L), 1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void fail_delegatesToService() {
        Order order = makeOrder();
        when(orderService.fail(1L, "Customer not home", 1L, false)).thenReturn(order);
        var resp = controller.fail(driverReq(1L), 1L, Map.of("reason", "Customer not home"));
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Order failed");
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(orderService).delete(1L);
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("ADMIN");
        assertThat(controller.delete(req, 1L).getStatusCode().value()).isEqualTo(200);
        verify(orderService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        assertThatThrownBy(() -> controller.delete(req, 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
