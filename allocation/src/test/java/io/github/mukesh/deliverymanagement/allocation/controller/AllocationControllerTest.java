package io.github.mukesh.deliverymanagement.allocation.controller;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import io.github.mukesh.deliverymanagement.allocation.models.AllocationStatus;
import io.github.mukesh.deliverymanagement.allocation.service.AllocationService;
import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AllocationControllerTest {

    @Mock private AllocationService allocationService;
    @InjectMocks private AllocationController controller;

    private Allocation makeAllocation() {
        Allocation a = new Allocation(new BigDecimal("100.00"));
        ReflectionTestUtils.setField(a, "id", 1L);
        return a;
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
        when(allocationService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(allocationService.findById(1L)).thenReturn(makeAllocation());
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findByShiftId_returnsList() {
        when(allocationService.findByShiftId(1L)).thenReturn(List.of(makeAllocation()));
        assertThat(controller.findByShiftId(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        Allocation a = makeAllocation();
        when(allocationService.create(1L, 2L, a)).thenReturn(a);
        assertThat(controller.create(adminReq(), 1L, 2L, a).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.create(driverReq(), 1L, 2L, makeAllocation()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void markLoaded_returns200() {
        Allocation a = makeAllocation();
        a.markLoaded();
        when(allocationService.markLoaded(1L)).thenReturn(a);
        var resp = controller.markLoaded(1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Allocation marked as loaded");
    }

    @Test
    void returnAllocation_returns200() {
        Allocation a = makeAllocation();
        a.markLoaded();
        a.markReturned();
        when(allocationService.returnAllocation(1L)).thenReturn(a);
        var resp = controller.returnAllocation(1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Allocation returned to inventory");
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(allocationService).delete(1L);
        assertThat(controller.delete(adminReq(), 1L).getStatusCode().value()).isEqualTo(200);
        verify(allocationService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.delete(driverReq(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
