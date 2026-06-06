package io.github.mukesh.deliverymanagement.driver.controller;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.driver.service.DriverService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverControllerTest {

    @Mock private DriverService driverService;
    @InjectMocks private DriverController controller;

    private Driver makeDriver() { return new Driver("John", "LIC001", "555"); }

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
        when(driverService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(driverService.findById(1L)).thenReturn(makeDriver());
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        Driver d = makeDriver();
        when(driverService.create(d, 10L)).thenReturn(d);
        assertThat(controller.create(adminReq(), 10L, d).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.create(driverReq(), 10L, makeDriver()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void update_asAdmin_returns200() {
        Driver d = makeDriver();
        when(driverService.update(1L, d)).thenReturn(d);
        var resp = controller.update(adminReq(), 1L, d);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Driver updated");
    }

    @Test
    void update_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.update(driverReq(), 1L, makeDriver()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(driverService).delete(1L);
        var resp = controller.delete(adminReq(), 1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        verify(driverService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.delete(driverReq(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
