package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.consignment.dto.RouteDto;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentPersistence;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AvailableDriverServiceTest {

    @Mock private DriverAssignmentPersistence driverAssignmentPersistence;
    @Mock private ShiftService shiftService;
    @Mock private LocationService locationService;
    @Mock private RouteService routeService;

    @InjectMocks
    private AvailableDriverService availableDriverService;

    private static final LocalDate DATE = LocalDate.of(2026, 6, 10);
    private static final LocalTime START = LocalTime.of(8, 0);
    private static final LocalTime END   = LocalTime.of(16, 0);

    private Location makeLocation(Long id, String name, BigDecimal lat, BigDecimal lon) {
        Location loc = new Location(name, "Addr", LocationType.HUB, lat, lon);
        ReflectionTestUtils.setField(loc, "id", id);
        return loc;
    }

    private Driver makeDriver(Long id) {
        Driver d = new Driver("Driver " + id, "LIC" + id, "555");
        ReflectionTestUtils.setField(d, "id", id);
        return d;
    }

    private Route makeSingleDayRoute() {
        Location src = makeLocation(1L, "Source",   new BigDecimal("25.0"), new BigDecimal("55.0"));
        Location hub = makeLocation(2L, "Hub",      new BigDecimal("26.0"), new BigDecimal("55.0"));
        Location ter = makeLocation(3L, "Terminal", new BigDecimal("25.5"), new BigDecimal("55.5"));
        Route r = new Route("Route A", src, hub, ter, new BigDecimal("80.00"), false);
        ReflectionTestUtils.setField(r, "id", 1L);
        return r;
    }

    private Route makeMultiDayRoute() {
        Location src = makeLocation(1L, "Source",   new BigDecimal("25.0"), new BigDecimal("55.0"));
        Location hub = makeLocation(2L, "Hub",      new BigDecimal("25.0"), new BigDecimal("45.0"));
        Location ter = makeLocation(3L, "Terminal", new BigDecimal("30.0"), new BigDecimal("31.0"));
        Route r = new Route("Long Route", src, hub, ter, new BigDecimal("2500.00"), true);
        ReflectionTestUtils.setField(r, "id", 2L);
        return r;
    }

    // ─── findForRoute – single-day ────────────────────────────────────────────

    @Test
    void findForRoute_singleDay_returnsOneLeg() {
        Route route = makeSingleDayRoute();
        when(routeService.findById(1L)).thenReturn(route);
        when(driverAssignmentPersistence.findDriversByLocationId(1L)).thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs()).hasSize(1);
        assertThat(result.legs().get(0).day()).isEqualTo(1);
        assertThat(result.legs().get(0).fromLocationId()).isEqualTo(1L);
        assertThat(result.legs().get(0).toLocationId()).isEqualTo(3L);
    }

    @Test
    void findForRoute_singleDay_noAvailableDrivers() {
        Route route = makeSingleDayRoute();
        when(routeService.findById(1L)).thenReturn(route);
        when(driverAssignmentPersistence.findDriversByLocationId(1L)).thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).isEmpty();
    }

    @Test
    void findForRoute_singleDay_withAvailableDriver() {
        Route route = makeSingleDayRoute();
        Driver driver = makeDriver(1L);

        // Driver has a SCHEDULED shift with no vehicle (= available)
        Shift shift = new Shift(DATE, START, END);
        shift.assignDriver(driver);
        ReflectionTestUtils.setField(shift, "id", 10L);

        when(routeService.findById(1L)).thenReturn(route);
        when(driverAssignmentPersistence.findDriversByLocationId(1L)).thenReturn(List.of(driver));
        when(shiftService.findByDriverId(1L)).thenReturn(List.of(shift));

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).hasSize(1);
        assertThat(result.legs().get(0).availableDrivers().get(0).driverId()).isEqualTo(1L);
    }

    // ─── findForRoute – multi-day ─────────────────────────────────────────────

    @Test
    void findForRoute_multiDay_returnsTwoLegs() {
        Route route = makeMultiDayRoute();
        when(routeService.findById(2L)).thenReturn(route);
        when(driverAssignmentPersistence.findDriversByLocationId(1L)).thenReturn(List.of());
        when(driverAssignmentPersistence.findDriversByLocationId(2L)).thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(2L, DATE, START, END);

        assertThat(result.legs()).hasSize(2);
        assertThat(result.legs().get(0).day()).isEqualTo(1);
        assertThat(result.legs().get(1).day()).isEqualTo(2);
    }

    @Test
    void findForRoute_multiDay_day2DateIsDay1PlusOne() {
        Route route = makeMultiDayRoute();
        when(routeService.findById(2L)).thenReturn(route);
        when(driverAssignmentPersistence.findDriversByLocationId(anyLong())).thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(2L, DATE, START, END);

        assertThat(result.legs().get(0).date()).isEqualTo(DATE);
        assertThat(result.legs().get(1).date()).isEqualTo(DATE.plusDays(1));
    }

    @Test
    void findForRoute_multiDay_leg1IsSourceToHub() {
        Route route = makeMultiDayRoute();
        when(routeService.findById(2L)).thenReturn(route);
        when(driverAssignmentPersistence.findDriversByLocationId(anyLong())).thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(2L, DATE, START, END);

        assertThat(result.legs().get(0).fromLocationId()).isEqualTo(1L); // Source
        assertThat(result.legs().get(0).toLocationId()).isEqualTo(2L);   // Hub
        assertThat(result.legs().get(1).fromLocationId()).isEqualTo(2L); // Hub
        assertThat(result.legs().get(1).toLocationId()).isEqualTo(3L);   // Terminal
    }

    // ─── isAvailable – driver filtering ──────────────────────────────────────

    @Test
    void findForRoute_busyDriver_excluded() {
        Route route = makeSingleDayRoute();
        Driver driver = makeDriver(1L);

        // Driver has ACTIVE shift that overlaps → not available
        Shift activeShift = new Shift(DATE, LocalTime.of(6, 0), LocalTime.of(18, 0));
        activeShift.assignDriver(driver);
        activeShift.start();

        when(routeService.findById(1L)).thenReturn(route);
        when(driverAssignmentPersistence.findDriversByLocationId(1L)).thenReturn(List.of(driver));
        when(shiftService.findByDriverId(1L)).thenReturn(List.of(activeShift));

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).isEmpty();
    }

    @Test
    void findForRoute_driverWithScheduledShiftAndVehicle_excluded() {
        Route route = makeSingleDayRoute();
        Driver driver = makeDriver(1L);

        // SCHEDULED shift with vehicle = already committed
        io.github.mukesh.deliverymanagement.vehicle.models.Vehicle vehicle =
                new io.github.mukesh.deliverymanagement.vehicle.models.Vehicle("ABC", "Truck", BigDecimal.TEN);
        Shift scheduledWithVehicle = new Shift(DATE, START, END);
        scheduledWithVehicle.assignDriver(driver);
        scheduledWithVehicle.assignVehicle(vehicle);

        when(routeService.findById(1L)).thenReturn(route);
        when(driverAssignmentPersistence.findDriversByLocationId(1L)).thenReturn(List.of(driver));
        when(shiftService.findByDriverId(1L)).thenReturn(List.of(scheduledWithVehicle));

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).isEmpty();
    }
}
