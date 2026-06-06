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
        Long vehicleId = shift.getVehicleId();
        if (vehicleId != null &&
                allocationPersistence.existsActiveAllocationForVehicle(
                        vehicleId, shift.getShiftDate(), shiftId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vehicle is already allocated to another shift on this date");
        }
        Long driverId = shift.getDriverId();
        if (driverId != null &&
                allocationPersistence.existsActiveAllocationForDriver(
                        driverId, shift.getShiftDate(), shiftId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Driver is already allocated to another shift on this date");
        }
        Inventory inventory = inventoryService.consume(inventoryId, allocation.getAllocatedQuantity());
        allocation.assignTo(shift, inventory);
        return allocationPersistence.save(allocation);
    }

    public Shift findPreferredShift(List<Shift> candidates, Long destinationLocationId) {
        return candidates.stream()
                .filter(s -> destinationLocationId.equals(s.getDriverHubLocationId()))
                .findFirst()
                .orElseGet(() -> candidates.isEmpty() ? null : candidates.get(0));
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

    @Transactional
    public void delete(Long id) {
        findById(id);
        allocationPersistence.delete(id);
    }
}
