package io.github.mukesh.deliverymanagement.allocation.service;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import io.github.mukesh.deliverymanagement.allocation.models.AllocationStatus;
import io.github.mukesh.deliverymanagement.allocation.persistence.AllocationPersistence;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AllocationService {

    @Autowired
    private AllocationPersistence allocationPersistence;

    @Autowired
    private ShiftService shiftService;

    @Autowired
    private InventoryService inventoryService;

    @Transactional(readOnly = true)
    public Page<Allocation> findAll(Pageable pageable) {
        return allocationPersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Allocation findById(Long id) {
        return allocationPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation", id));
    }

    @Transactional(readOnly = true)
    public List<Allocation> findByShiftId(Long shiftId) {
        return allocationPersistence.findByShiftId(shiftId);
    }

    @Transactional
    public Allocation create(Long shiftId, Long inventoryId, Allocation allocation) {
        Shift shift = shiftService.findById(shiftId);
        if (shift.getStatus() != ShiftStatus.SCHEDULED && shift.getStatus() != ShiftStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot allocate to a shift that is COMPLETED or CANCELLED");
        }
        Long driverId = shift.getDriverId();
        if (driverId != null &&
                allocationPersistence.hasConflictingAllocationOnDate(
                        driverId, shift.getShiftDate(), shiftId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Driver is already allocated to another shift on this date");
        }
        Inventory inventory = inventoryService.consume(inventoryId, allocation.getAllocatedQuantity());
        allocation.assignTo(shift, inventory);
        return allocationPersistence.save(allocation);
    }

    @Transactional
    public Allocation markLoaded(Long id) {
        Allocation allocation = findById(id);
        if (allocation.getStatus() != AllocationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only PENDING allocations can be marked as loaded");
        }
        allocation.markLoaded();
        return allocationPersistence.save(allocation);
    }

    /**
     * Returns inventory to source for both PENDING (never loaded, cancel reservation) and
     * LOADED (driver returned cargo) allocations.  RETURNED allocations are idempotent.
     */
    @Transactional
    public Allocation returnAllocation(Long id) {
        Allocation allocation = findById(id);
        if (allocation.getStatus() == AllocationStatus.RETURNED) {
            return allocation;
        }
        if (allocation.getStatus() != AllocationStatus.PENDING
                && allocation.getStatus() != AllocationStatus.LOADED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only PENDING or LOADED allocations can be returned");
        }
        inventoryService.restock(allocation.getInventory().getId(), allocation.getAllocatedQuantity());
        allocation.markReturned();
        return allocationPersistence.save(allocation);
    }

    /**
     * Marks all PENDING allocations for a shift as LOADED in a single batch.
     * Replaces per-allocation findById + save loop in the order-load flow.
     */
    @Transactional
    public void markAllLoadedByShiftId(Long shiftId) {
        List<Allocation> toLoad = allocationPersistence.findByShiftId(shiftId).stream()
                .filter(a -> a.getStatus() == AllocationStatus.PENDING)
                .peek(Allocation::markLoaded)
                .toList();
        if (!toLoad.isEmpty()) allocationPersistence.saveAll(toLoad);
    }

    /**
     * Returns all PENDING or LOADED allocations for a shift to source inventory in one batch.
     * Replaces per-allocation findById + restock + save loop in the order-fail flow.
     */
    @Transactional
    public void returnAllByShiftId(Long shiftId) {
        List<Allocation> toReturn = allocationPersistence.findByShiftId(shiftId).stream()
                .filter(a -> a.getStatus() == AllocationStatus.PENDING
                          || a.getStatus() == AllocationStatus.LOADED)
                .toList();
        for (Allocation a : toReturn) {
            inventoryService.restock(a.getInventory().getId(), a.getAllocatedQuantity());
            a.markReturned();
        }
        if (!toReturn.isEmpty()) allocationPersistence.saveAll(toReturn);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        allocationPersistence.delete(id);
    }
}
