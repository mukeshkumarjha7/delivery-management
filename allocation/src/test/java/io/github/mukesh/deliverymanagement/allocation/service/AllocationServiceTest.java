package io.github.mukesh.deliverymanagement.allocation.service;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import io.github.mukesh.deliverymanagement.allocation.models.AllocationStatus;
import io.github.mukesh.deliverymanagement.allocation.persistence.AllocationPersistence;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AllocationServiceTest {

    @Mock private AllocationPersistence allocationPersistence;
    @Mock private ShiftService shiftService;
    @Mock private InventoryService inventoryService;

    @InjectMocks
    private AllocationService allocationService;

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 6);

    private Shift makeScheduledShift() {
        Shift s = new Shift(TODAY, LocalTime.of(8, 0), LocalTime.of(16, 0));
        ReflectionTestUtils.setField(s, "id", 1L);
        return s;
    }

    /** Creates a mocked Shift pre-configured with driver/vehicle IDs and hub location.
     *  Uses lenient stubs — not every test uses every accessor. */
    private Shift mockShiftWithIds(Long shiftId, Long driverId, Long vehicleId, Long hubLocationId) {
        Shift s = mock(Shift.class);
        lenient().when(s.getId()).thenReturn(shiftId);
        lenient().when(s.getShiftDate()).thenReturn(TODAY);
        lenient().when(s.getStatus()).thenReturn(ShiftStatus.SCHEDULED);
        lenient().when(s.getDriverId()).thenReturn(driverId);
        lenient().when(s.getVehicleId()).thenReturn(vehicleId);
        lenient().when(s.getDriverHubLocationId()).thenReturn(hubLocationId);
        return s;
    }

    /** Minimal mock — only stubs getId(). Use when the test only checks inventory identity. */
    private Inventory mockInventory(Long id) {
        Inventory inv = mock(Inventory.class);
        when(inv.getId()).thenReturn(id);
        return inv;
    }

    private Allocation makeAllocation(Long id, AllocationStatus status) {
        Allocation a = new Allocation(new BigDecimal("100.00"));
        ReflectionTestUtils.setField(a, "id", id);
        if (status == AllocationStatus.LOADED) a.markLoaded();
        if (status == AllocationStatus.RETURNED) { a.markLoaded(); a.markReturned(); }
        return a;
    }

    // ─── findAll ──────────────────────────────────────────────────────────────

    @Test
    void findAll_returnsPaged() {
        when(allocationPersistence.findAll(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of()));
        assertThat(allocationService.findAll(PageRequest.of(0, 10))).isNotNull();
    }

    // ─── findById ─────────────────────────────────────────────────────────────

    @Test
    void findById_found() {
        Allocation a = makeAllocation(1L, AllocationStatus.PENDING);
        when(allocationPersistence.findById(1L)).thenReturn(Optional.of(a));

        assertThat(allocationService.findById(1L).getStatus()).isEqualTo(AllocationStatus.PENDING);
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(allocationPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> allocationService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── findByShiftId ────────────────────────────────────────────────────────

    @Test
    void findByShiftId_returnsList() {
        when(allocationPersistence.findByShiftId(1L))
                .thenReturn(List.of(makeAllocation(1L, AllocationStatus.PENDING)));

        assertThat(allocationService.findByShiftId(1L)).hasSize(1);
    }

    // ─── create ───────────────────────────────────────────────────────────────

    @Test
    void create_scheduledShift_success() {
        Shift shift = makeScheduledShift();
        Inventory inv = mock(Inventory.class);
        Allocation allocation = new Allocation(new BigDecimal("100.00"));

        when(shiftService.findById(1L)).thenReturn(shift);
        when(inventoryService.consume(1L, new BigDecimal("100.00"))).thenReturn(inv);
        when(allocationPersistence.save(allocation)).thenReturn(allocation);

        Allocation result = allocationService.create(1L, 1L, allocation);

        assertThat(result.getStatus()).isEqualTo(AllocationStatus.PENDING);
        assertThat(result.getShift()).isEqualTo(shift);
    }

    @Test
    void create_activeShift_success() {
        Shift shift = makeScheduledShift();
        shift.start();
        Inventory inv = mock(Inventory.class);
        Allocation allocation = new Allocation(new BigDecimal("100.00"));

        when(shiftService.findById(1L)).thenReturn(shift);
        when(inventoryService.consume(1L, new BigDecimal("100.00"))).thenReturn(inv);
        when(allocationPersistence.save(allocation)).thenReturn(allocation);

        assertThat(allocationService.create(1L, 1L, allocation)).isNotNull();
    }

    @Test
    void create_completedShift_throws400() {
        Shift shift = makeScheduledShift();
        shift.start();
        shift.complete();
        when(shiftService.findById(1L)).thenReturn(shift);

        assertThatThrownBy(() -> allocationService.create(1L, 1L, new Allocation(new BigDecimal("100.00"))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("COMPLETED");
    }

    @Test
    void create_cancelledShift_throws400() {
        Shift shift = makeScheduledShift();
        shift.cancel();
        when(shiftService.findById(1L)).thenReturn(shift);

        assertThatThrownBy(() -> allocationService.create(1L, 1L, new Allocation(new BigDecimal("50.00"))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("CANCELLED");
    }

    // ─── markLoaded ───────────────────────────────────────────────────────────

    @Test
    void markLoaded_pendingAllocation_success() {
        Allocation a = makeAllocation(1L, AllocationStatus.PENDING);
        when(allocationPersistence.findById(1L)).thenReturn(Optional.of(a));
        when(allocationPersistence.save(a)).thenReturn(a);

        allocationService.markLoaded(1L);

        assertThat(a.getStatus()).isEqualTo(AllocationStatus.LOADED);
    }

    @Test
    void markLoaded_notPending_throws400() {
        Allocation a = makeAllocation(1L, AllocationStatus.LOADED);
        when(allocationPersistence.findById(1L)).thenReturn(Optional.of(a));

        assertThatThrownBy(() -> allocationService.markLoaded(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("PENDING");
    }

    // ─── returnAllocation ─────────────────────────────────────────────────────

    @Test
    void returnAllocation_loadedAllocation_restocksInventory() {
        Inventory inv = mockInventory(5L);
        Allocation a = makeAllocation(1L, AllocationStatus.LOADED);
        a.assignTo(makeScheduledShift(), inv);

        when(allocationPersistence.findById(1L)).thenReturn(Optional.of(a));
        when(inventoryService.restock(5L, new BigDecimal("100.00"))).thenReturn(inv);
        when(allocationPersistence.save(a)).thenReturn(a);

        allocationService.returnAllocation(1L);

        verify(inventoryService).restock(5L, new BigDecimal("100.00"));
        assertThat(a.getStatus()).isEqualTo(AllocationStatus.RETURNED);
    }

    @Test
    void returnAllocation_notLoaded_throws400() {
        Allocation a = makeAllocation(1L, AllocationStatus.PENDING);
        when(allocationPersistence.findById(1L)).thenReturn(Optional.of(a));

        assertThatThrownBy(() -> allocationService.returnAllocation(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("LOADED");
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_success() {
        when(allocationPersistence.findById(1L))
                .thenReturn(Optional.of(makeAllocation(1L, AllocationStatus.PENDING)));

        allocationService.delete(1L);

        verify(allocationPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(allocationPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> allocationService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── vehicle conflict ─────────────────────────────────────────────────────

    @Test
    void create_vehicleAlreadyAllocatedOnDate_throws409() {
        // Vehicle 7 drives in shift 1; trying to allocate same vehicle again in shift 2
        Shift shift = mockShiftWithIds(2L, 8L, 7L, null);
        Allocation allocation = new Allocation(new BigDecimal("200.00"));

        when(shiftService.findById(2L)).thenReturn(shift);
        when(allocationPersistence.existsActiveAllocationForVehicle(7L, TODAY, 2L)).thenReturn(true);

        assertThatThrownBy(() -> allocationService.create(2L, 1L, allocation))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Vehicle is already allocated");
    }

    // ─── driver conflict ──────────────────────────────────────────────────────

    @Test
    void create_driverAlreadyAllocatedOnDate_throws409() {
        // Driver 9 already in shift 3; trying to allocate same driver in shift 4
        Shift shift = mockShiftWithIds(4L, 9L, 11L, null);
        Allocation allocation = new Allocation(new BigDecimal("150.00"));

        when(shiftService.findById(4L)).thenReturn(shift);
        when(allocationPersistence.existsActiveAllocationForVehicle(11L, TODAY, 4L)).thenReturn(false);
        when(allocationPersistence.existsActiveAllocationForDriver(9L, TODAY, 4L)).thenReturn(true);

        assertThatThrownBy(() -> allocationService.create(4L, 1L, allocation))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Driver is already allocated");
    }

    // ─── hub priority ─────────────────────────────────────────────────────────

    @Test
    void findPreferredShift_returnsShiftWhoseDriverHubMatchesDestination() {
        // Arjun Sharma's shift: hub = Mumbai (id=1) ← matches destination
        // Rahul Gupta's shift:  hub = Pune   (id=3)
        Shift mumbaiShift = mockShiftWithIds(10L, 1L, 5L, 1L);   // hub=Mumbai
        Shift puneShift   = mockShiftWithIds(20L, 2L, 6L, 3L);   // hub=Pune

        Shift preferred = allocationService.findPreferredShift(
                List.of(puneShift, mumbaiShift), 1L);

        assertThat(preferred).isEqualTo(mumbaiShift);
    }

    @Test
    void findPreferredShift_noHubMatch_returnsFirstCandidate() {
        Shift shiftA = mockShiftWithIds(10L, 1L, 5L, 3L);  // hub=Pune
        Shift shiftB = mockShiftWithIds(20L, 2L, 6L, 4L);  // hub=Nashik

        Shift preferred = allocationService.findPreferredShift(List.of(shiftA, shiftB), 1L);

        assertThat(preferred).isEqualTo(shiftA);  // first in list when no hub match
    }
}
