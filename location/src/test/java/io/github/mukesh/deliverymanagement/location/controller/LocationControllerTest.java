package io.github.mukesh.deliverymanagement.location.controller;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LocationControllerTest {

    @Mock private LocationService locationService;
    @InjectMocks private LocationController controller;

    private Location makeLocation() {
        return new Location("Hub", "123 St", LocationType.HUB,
                new BigDecimal("25.0"), new BigDecimal("55.0"));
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
        when(locationService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(locationService.findById(1L)).thenReturn(makeLocation());
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        Location loc = makeLocation();
        when(locationService.create(loc)).thenReturn(loc);
        assertThat(controller.create(adminReq(), loc).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.create(driverReq(), makeLocation()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void update_asAdmin_returns200() {
        Location loc = makeLocation();
        when(locationService.update(1L, loc)).thenReturn(loc);
        var resp = controller.update(adminReq(), 1L, loc);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Location updated");
    }

    @Test
    void update_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.update(driverReq(), 1L, makeLocation()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(locationService).delete(1L);
        var resp = controller.delete(adminReq(), 1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Location deleted");
        verify(locationService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.delete(driverReq(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
