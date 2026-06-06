package io.github.mukesh.deliverymanagement.vehicle.controller;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import io.github.mukesh.deliverymanagement.vehicle.service.VehicleService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    @Mock private VehicleService vehicleService;
    @InjectMocks private VehicleController controller;

    private Vehicle makeVehicle() { return new Vehicle("ABC-001", "Tanker", new BigDecimal("5000")); }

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
        when(vehicleService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(vehicleService.findById(1L)).thenReturn(makeVehicle());
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        Vehicle v = makeVehicle();
        when(vehicleService.create(v)).thenReturn(v);
        assertThat(controller.create(adminReq(), v).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.create(driverReq(), makeVehicle()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void update_asAdmin_returns200() {
        Vehicle v = makeVehicle();
        when(vehicleService.update(1L, v)).thenReturn(v);
        var resp = controller.update(adminReq(), 1L, v);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Vehicle updated");
    }

    @Test
    void update_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.update(driverReq(), 1L, makeVehicle()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(vehicleService).delete(1L);
        var resp = controller.delete(adminReq(), 1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        verify(vehicleService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.delete(driverReq(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
