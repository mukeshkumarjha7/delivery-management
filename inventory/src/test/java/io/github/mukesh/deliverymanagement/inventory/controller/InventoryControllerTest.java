package io.github.mukesh.deliverymanagement.inventory.controller;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.inventory.dto.InventoryTransactionDto;
import io.github.mukesh.deliverymanagement.inventory.dto.LocationInventorySummaryDto;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryControllerTest {

    @Mock private InventoryService inventoryService;
    @InjectMocks private InventoryController controller;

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
        when(inventoryService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(inventoryService.findById(1L)).thenReturn(mock(Inventory.class));
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findByLocation_returns200() {
        when(inventoryService.findByLocationId(1L)).thenReturn(List.of());
        assertThat(controller.findByLocation(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void summary_returns200() {
        when(inventoryService.getSummary()).thenReturn(List.of());
        assertThat(controller.summary().getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        when(inventoryService.create(1L, 2L, new BigDecimal("500"))).thenReturn(mock(Inventory.class));
        var resp = controller.create(adminReq(), 1L, 2L, Map.of("quantityGallons", new BigDecimal("500")));
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.create(driverReq(), 1L, 2L, Map.of()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void restock_asAdmin_returns200() {
        when(inventoryService.restock(1L, new BigDecimal("100"), "manual"))
                .thenReturn(mock(Inventory.class));
        var resp = controller.restock(adminReq(), 1L,
                Map.of("amount", "100", "note", "manual"));
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void restock_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.restock(driverReq(), 1L, Map.of("amount", "100")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void consume_asAdmin_returns200() {
        when(inventoryService.consume(1L, new BigDecimal("50"), null))
                .thenReturn(mock(Inventory.class));
        var resp = controller.consume(adminReq(), 1L, Map.of("amount", "50"));
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void consume_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.consume(driverReq(), 1L, Map.of("amount", "50")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void transactions_returns200() {
        when(inventoryService.getTransactions(1L, null)).thenReturn(List.of());
        assertThat(controller.transactions(1L, null).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(inventoryService).delete(1L);
        assertThat(controller.delete(adminReq(), 1L).getStatusCode().value()).isEqualTo(200);
        verify(inventoryService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.delete(driverReq(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
