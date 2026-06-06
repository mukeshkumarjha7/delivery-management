package io.github.mukesh.deliverymanagement.consignment.controller;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.consignment.dto.AvailableDriverDto;
import io.github.mukesh.deliverymanagement.consignment.dto.RouteDto;
import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.service.AvailableDriverService;
import io.github.mukesh.deliverymanagement.consignment.service.RouteService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RouteControllerTest {

    @Mock private RouteService routeService;
    @Mock private AvailableDriverService availableDriverService;
    @InjectMocks private RouteController controller;

    private Route makeRoute() {
        Location src = new Location("Src", "A", LocationType.HUB,
                new BigDecimal("25.0"), new BigDecimal("55.0"));
        Location hub = new Location("Hub", "B", LocationType.HUB,
                new BigDecimal("26.0"), new BigDecimal("55.0"));
        Location ter = new Location("Ter", "C", LocationType.TERMINAL,
                new BigDecimal("27.0"), new BigDecimal("55.0"));
        ReflectionTestUtils.setField(src, "id", 1L);
        ReflectionTestUtils.setField(hub, "id", 2L);
        ReflectionTestUtils.setField(ter, "id", 3L);
        Route r = new Route("R1", src, hub, ter, new BigDecimal("200.00"), false);
        ReflectionTestUtils.setField(r, "id", 1L);
        return r;
    }

    private HttpServletRequest adminReq() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("ADMIN");
        return req;
    }

    private HttpServletRequest driverReq() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        return req;
    }

    @Test
    void findAll_returns200() {
        when(routeService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(routeService.findById(1L)).thenReturn(makeRoute());
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        when(routeService.create("R1", 1L, 2L, 3L)).thenReturn(makeRoute());
        var resp = controller.create(adminReq(),
                Map.of("name", "R1", "sourceId", 1, "hubId", 2, "terminalId", 3));
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.create(driverReq(),
                Map.of("name", "R1", "sourceId", 1, "hubId", 2, "terminalId", 3)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void assignDriver_asAdmin_returns201() {
        DriverAssignment assignment = mock(DriverAssignment.class);
        when(routeService.assignDriverToLocation(1L, 2L)).thenReturn(assignment);
        assertThat(controller.assignDriver(adminReq(), 1L, 2L).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void assignDriver_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.assignDriver(driverReq(), 1L, 2L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void availableDriversForRoute_returns200() {
        RouteDto dto = RouteDto.from(makeRoute());
        LocalDate date = LocalDate.of(2026, 6, 10);
        LocalTime start = LocalTime.of(8, 0);
        LocalTime end = LocalTime.of(16, 0);
        when(availableDriverService.findForRoute(1L, date, start, end)).thenReturn(dto);
        assertThat(controller.availableDriversForRoute(1L, date, start, end).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void availableDrivers_returns200() {
        when(availableDriverService.findAvailable(1L, LocalDate.now(), LocalTime.of(8, 0),
                LocalTime.of(16, 0), new BigDecimal("25.0"), new BigDecimal("55.0")))
                .thenReturn(List.of());
        var resp = controller.availableDrivers(1L, LocalDate.now(), LocalTime.of(8, 0),
                LocalTime.of(16, 0), new BigDecimal("25.0"), new BigDecimal("55.0"));
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(routeService).delete(1L);
        assertThat(controller.delete(adminReq(), 1L).getStatusCode().value()).isEqualTo(200);
        verify(routeService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.delete(driverReq(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
