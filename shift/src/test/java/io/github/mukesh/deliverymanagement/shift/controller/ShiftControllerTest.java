package io.github.mukesh.deliverymanagement.shift.controller;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.shift.dto.ShiftPopulateRequest;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShiftControllerTest {

    @Mock private ShiftService shiftService;
    @InjectMocks private ShiftController controller;

    private Shift makeShift() {
        Shift s = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        Driver d = new Driver("John", "LIC001", "555");
        ReflectionTestUtils.setField(d, "id", 1L);
        s.assignDriver(d);
        return s;
    }

    private HttpServletRequest adminReq() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("ADMIN");
        return req;
    }

    private HttpServletRequest driverReq(Long userId) {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        when(req.getAttribute("currentUserId")).thenReturn(userId);
        return req;
    }

    @Test
    void findAll_returns200() {
        when(shiftService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(shiftService.findById(1L)).thenReturn(makeShift());
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findByDriverId_returnsList() {
        when(shiftService.findByDriverId(1L)).thenReturn(List.of(makeShift()));
        assertThat(controller.findByDriverId(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        Shift s = makeShift();
        when(shiftService.create(1L, null, s)).thenReturn(s);
        assertThat(controller.create(adminReq(), 1L, null, s).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_asDriver_throwsForbidden() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        assertThatThrownBy(() -> controller.create(req, 1L, null, makeShift()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void allocateVehicle_asAdmin_returns200() {
        when(shiftService.allocateVehicle(1L, 5L)).thenReturn(makeShift());
        assertThat(controller.allocateVehicle(adminReq(), 1L, 5L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void allocateVehicle_asDriver_throwsForbidden() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        assertThatThrownBy(() -> controller.allocateVehicle(req, 1L, 5L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void populate_asAdmin_returns201() {
        ShiftPopulateRequest populateReq = new ShiftPopulateRequest(1L, 2026, 6, null, null, null, null);
        when(shiftService.populateMonthlyShifts(populateReq)).thenReturn(List.of(makeShift()));
        assertThat(controller.populate(adminReq(), populateReq).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void start_byDriver_returns200() {
        Shift s = makeShift();
        when(shiftService.start(1L, 1L, false)).thenReturn(s);
        assertThat(controller.start(driverReq(1L), 1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void start_byAdmin_returns200() {
        Shift s = makeShift();
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserId")).thenReturn(99L);
        when(req.getAttribute("currentUserRole")).thenReturn("ADMIN");
        when(shiftService.start(1L, 99L, true)).thenReturn(s);
        assertThat(controller.start(req, 1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void complete_delegatesToService() {
        when(shiftService.complete(1L, 1L, false)).thenReturn(makeShift());
        assertThat(controller.complete(driverReq(1L), 1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void cancel_delegatesToService() {
        when(shiftService.cancel(1L, 1L, false)).thenReturn(makeShift());
        assertThat(controller.cancel(driverReq(1L), 1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(shiftService).delete(1L);
        var resp = controller.delete(adminReq(), 1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        verify(shiftService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        assertThatThrownBy(() -> controller.delete(req, 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
