package io.github.mukesh.deliverymanagement.allocation;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.inventory.Inventory;
import io.github.mukesh.deliverymanagement.inventory.InventoryService;
import io.github.mukesh.deliverymanagement.shift.Shift;
import io.github.mukesh.deliverymanagement.shift.ShiftPersistence;
import io.github.mukesh.deliverymanagement.shift.ShiftStatus;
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
    private ShiftPersistence shiftPersistence;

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
        Shift shift = shiftPersistence.findById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Shift", shiftId));
        if (shift.getStatus() != ShiftStatus.SCHEDULED && shift.getStatus() != ShiftStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot allocate to a shift that is COMPLETED or CANCELLED");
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

    @Transactional
    public Allocation returnAllocation(Long id) {
        Allocation allocation = findById(id);
        if (allocation.getStatus() != AllocationStatus.LOADED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only LOADED allocations can be returned");
        }
        inventoryService.restock(allocation.getInventory().getId(), allocation.getAllocatedQuantity());
        allocation.markReturned();
        return allocationPersistence.save(allocation);
    }
}
