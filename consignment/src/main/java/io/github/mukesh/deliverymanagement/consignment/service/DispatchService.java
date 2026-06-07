package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import io.github.mukesh.deliverymanagement.allocation.service.AllocationService;
import io.github.mukesh.deliverymanagement.consignment.dto.AvailableDriverDto;
import io.github.mukesh.deliverymanagement.consignment.dto.DispatchRequestDto;
import io.github.mukesh.deliverymanagement.consignment.dto.DispatchResultDto;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.consignment.persistence.route.RoutePersistence;
import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripPersistence;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.driver.service.DriverService;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Fulfils a PENDING order:
 *   1. Resolves the route between the order's source and destination.
 *   2. For each route leg (1 for single-day, 2 for multi-day) finds available vehicles.
 *   3. Distributes each product's quantity across vehicles (greedy first-fit, split if needed).
 *   4. Assigns one driver per vehicle, creates a Trip record, and creates an Allocation
 *      that reserves and consumes the product's inventory at the source location.
 *
 * All steps run in a single transaction — any failure rolls back trips, allocations, and
 * inventory consumption together.
 *
 * Advancing the order to DISPATCHED is the caller's responsibility — this service has
 * no dependency on the order module; all order data is passed in via DispatchRequestDto.
 *
 * Phase 2: co-load candidates (vehicles already in transit with spare capacity) will be
 * queried via TripPersistence and passed to distributeItemAcrossVehicles() for filling first.
 */
@Service
public class DispatchService {

    @Autowired private RoutePersistence routePersistence;
    @Autowired private AvailableDriverService availableDriverService;
    @Autowired private VehicleAvailabilityService vehicleAvailabilityService;
    @Autowired private TripPersistence tripPersistence;
    @Autowired private AllocationService allocationService;
    @Autowired private InventoryService inventoryService;
    @Autowired private DriverService driverService;
    @Autowired private LocationService locationService;
    @Autowired private ShiftService shiftService;

    /** One vehicle assigned to carry one product's partial-or-full quantity on a leg. */
    private record VehicleLoad(Long productId, Vehicle vehicle, BigDecimal quantity) {}

    @Transactional
    public DispatchResultDto dispatch(DispatchRequestDto req) {
        Route route = routePersistence.findBySourceAndDestination(
                        req.sourceLocationId(), req.destinationLocationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "No active route found from location " + req.sourceLocationId()
                        + " to location " + req.destinationLocationId()));

        Location source      = locationService.findById(req.sourceLocationId());
        Location destination = locationService.findById(req.destinationLocationId());
        Location hub         = route.isMultiDay() ? route.getHub() : null;

        record LegSpec(int day, LocalDate date, Location from, Location to) {}
        List<LegSpec> legSpecs = route.isMultiDay()
                ? List.of(
                    new LegSpec(1, req.date(), source, hub),
                    new LegSpec(2, req.date().plusDays(1), hub, destination))
                : List.of(
                    new LegSpec(1, req.date(), source, destination));

        List<DispatchResultDto.LegResult> legResults = new ArrayList<>();
        for (LegSpec leg : legSpecs) {
            legResults.add(planLeg(route, req.orderId(), leg.day(), leg.date(),
                    leg.from(), leg.to(), req.startTime(), req.endTime(), req.items()));
        }

        return new DispatchResultDto(route.getId(), route.getName(), route.isMultiDay(), legResults);
    }

    // ── private helpers ──────────────────────────────────────────────────────

    private DispatchResultDto.LegResult planLeg(Route route, Long orderId,
                                                 int day, LocalDate date,
                                                 Location from, Location to,
                                                 LocalTime startTime, LocalTime endTime,
                                                 List<DispatchRequestDto.ItemRequest> items) {
        String legLabel = "Leg " + day + " (" + from.getName() + " → " + to.getName() + ")";

        // Step 1 — vehicles available at the leg's source location
        List<Vehicle> pool = new ArrayList<>(
                vehicleAvailabilityService.findAvailable(from.getId(), date, startTime, endTime));

        if (pool.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    legLabel + ": no vehicles available at " + from.getName());
        }

        // Step 2 — distribute each item's quantity across available vehicles
        List<VehicleLoad> vehicleLoads = new ArrayList<>();
        for (DispatchRequestDto.ItemRequest item : items) {
            vehicleLoads.addAll(
                    distributeItemAcrossVehicles(item.productId(), item.quantity(), pool, legLabel));
        }

        // Step 3 — one driver per vehicle
        int driversNeeded = vehicleLoads.size();
        List<AvailableDriverDto> candidates = availableDriverService
                .findDriversForLeg(from.getId(), to.getId(), date, startTime, endTime);

        if (candidates.size() < driversNeeded) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    legLabel + ": need " + driversNeeded + " driver(s) but only "
                    + candidates.size() + " available");
        }

        // Step 4 — create one Trip + one Allocation per vehicle/driver pair.
        // Batch-fetch all drivers and shifts upfront to avoid N+1 queries.
        List<Long> driverIds = candidates.stream().map(AvailableDriverDto::driverId).toList();
        List<Long> shiftIds  = candidates.stream().map(AvailableDriverDto::shiftId)
                .filter(Objects::nonNull).toList();
        Map<Long, Driver> driversById = driverService.findAllByIds(driverIds).stream()
                .collect(Collectors.toMap(Driver::getId, d -> d));
        Map<Long, Shift> shiftsById = shiftService.findAllByIds(shiftIds).stream()
                .collect(Collectors.toMap(Shift::getId, s -> s));

        List<Inventory> sourceInventory = inventoryService.findByLocationId(from.getId());

        List<DispatchResultDto.TripAssignment> assignments = new ArrayList<>();
        for (int i = 0; i < vehicleLoads.size(); i++) {
            VehicleLoad        load      = vehicleLoads.get(i);
            AvailableDriverDto candidate = candidates.get(i);

            Driver driver = driversById.get(candidate.driverId());
            Trip trip = new Trip(route, driver, load.vehicle(), from, to, date, startTime, endTime);
            trip.assignOrder(orderId);

            if (candidate.shiftId() != null) {
                Shift shift = shiftsById.get(candidate.shiftId());
                trip.assignShift(shift);

                // Reserve and consume inventory at the source location for this product.
                // AllocationService.create() validates shift status, checks driver conflicts,
                // and deducts the quantity from available inventory — all in the same transaction.
                Inventory inventory = sourceInventory.stream()
                        .filter(inv -> inv.getProduct().getId().equals(load.productId()))
                        .findFirst()
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                                legLabel + ": no inventory at " + from.getName()
                                + " for product " + load.productId()));

                allocationService.create(candidate.shiftId(), inventory.getId(),
                        new Allocation(load.quantity()));
            }

            trip = tripPersistence.save(trip);

            assignments.add(new DispatchResultDto.TripAssignment(
                    trip.getId(), candidate.shiftId(),
                    driver.getId(), driver.getName(),
                    load.vehicle().getId(), load.vehicle().getPlateNumber(),
                    load.productId(), load.quantity()));
        }

        return new DispatchResultDto.LegResult(day, date, from.getName(), to.getName(), assignments);
    }

    /**
     * Distributes one product's quantity across available vehicles using greedy first-fit.
     * Removes assigned vehicles from {@code pool} so they are not double-assigned across items.
     *
     * Phase 2: accept co-load candidates (vehicles already in transit with spare capacity)
     * and fill those first — query TripPersistence for existing trips on the same leg/date.
     */
    private List<VehicleLoad> distributeItemAcrossVehicles(
            Long productId, BigDecimal requestedQuantity,
            List<Vehicle> pool, String legLabel) {

        List<VehicleLoad> result = new ArrayList<>();
        BigDecimal remaining = requestedQuantity;

        while (remaining.compareTo(BigDecimal.ZERO) > 0) {
            if (pool.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        legLabel + ": insufficient vehicle capacity for product "
                        + productId + "; still unallocated: " + remaining);
            }
            Vehicle v   = pool.remove(0);
            BigDecimal cap  = v.getCapacity() != null ? v.getCapacity() : remaining;
            BigDecimal load = remaining.min(cap);
            result.add(new VehicleLoad(productId, v, load));
            remaining = remaining.subtract(load);
        }

        return result;
    }
}
