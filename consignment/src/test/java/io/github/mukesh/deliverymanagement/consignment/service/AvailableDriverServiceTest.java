package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.consignment.dto.RouteDto;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentPersistence;
import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripPersistence;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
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
    @Mock private TripPersistence tripPersistence;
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

    private Shift makeShift(Long id, Driver driver) {
        Shift s = new Shift(DATE, START, END);
        s.assignDriver(driver);
        ReflectionTestUtils.setField(s, "id", id);
        return s;
    }

    // ─── findForRoute – single-day ────────────────────────────────────────────

    @Test
    void findForRoute_singleDay_returnsOneLeg() {
        Route route = makeSingleDayRoute();
        when(routeService.findById(1L)).thenReturn(route);
        // Tier 1 empty → Tier 2 also empty
        when(shiftService.findScheduledShiftsMatchingWindow(DATE, START, END, 3L)).thenReturn(List.of());
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(DATE, START, END, 1L)).thenReturn(List.of());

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
        when(shiftService.findScheduledShiftsMatchingWindow(DATE, START, END, 3L)).thenReturn(List.of());
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(DATE, START, END, 1L)).thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).isEmpty();
    }

    @Test
    void findForRoute_singleDay_tier2DriverReturned() {
        Route route = makeSingleDayRoute();   // Source(1) → Terminal(3)
        Driver driver = makeDriver(4L);
        Shift shift = makeShift(40L, driver);

        when(routeService.findById(1L)).thenReturn(route);
        // Tier 1: no candidates
        when(shiftService.findScheduledShiftsMatchingWindow(DATE, START, END, 3L)).thenReturn(List.of());
        // Tier 2: driver found via merged query
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(DATE, START, END, 1L))
                .thenReturn(List.of(shift));

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).hasSize(1);
        assertThat(result.legs().get(0).availableDrivers().get(0).driverId()).isEqualTo(4L);
    }

    // ─── findForRoute – multi-day ─────────────────────────────────────────────

    @Test
    void findForRoute_multiDay_returnsTwoLegs() {
        Route route = makeMultiDayRoute();
        when(routeService.findById(2L)).thenReturn(route);
        // Both legs: Tier 1 empty, Tier 2 empty
        when(shiftService.findScheduledShiftsMatchingWindow(eq(DATE), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(shiftService.findScheduledShiftsMatchingWindow(eq(DATE.plusDays(1)), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(eq(DATE), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(eq(DATE.plusDays(1)), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(2L, DATE, START, END);

        assertThat(result.legs()).hasSize(2);
        assertThat(result.legs().get(0).day()).isEqualTo(1);
        assertThat(result.legs().get(1).day()).isEqualTo(2);
    }

    @Test
    void findForRoute_multiDay_day2DateIsDay1PlusOne() {
        Route route = makeMultiDayRoute();
        when(routeService.findById(2L)).thenReturn(route);
        when(shiftService.findScheduledShiftsMatchingWindow(eq(DATE), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(shiftService.findScheduledShiftsMatchingWindow(eq(DATE.plusDays(1)), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(eq(DATE), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(eq(DATE.plusDays(1)), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(2L, DATE, START, END);

        assertThat(result.legs().get(0).date()).isEqualTo(DATE);
        assertThat(result.legs().get(1).date()).isEqualTo(DATE.plusDays(1));
    }

    @Test
    void findForRoute_multiDay_leg1IsSourceToHub() {
        Route route = makeMultiDayRoute();
        when(routeService.findById(2L)).thenReturn(route);
        when(shiftService.findScheduledShiftsMatchingWindow(eq(DATE), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(shiftService.findScheduledShiftsMatchingWindow(eq(DATE.plusDays(1)), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(eq(DATE), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(eq(DATE.plusDays(1)), eq(START), eq(END), anyLong()))
                .thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(2L, DATE, START, END);

        assertThat(result.legs().get(0).fromLocationId()).isEqualTo(1L); // Source
        assertThat(result.legs().get(0).toLocationId()).isEqualTo(2L);   // Hub
        assertThat(result.legs().get(1).fromLocationId()).isEqualTo(2L); // Hub
        assertThat(result.legs().get(1).toLocationId()).isEqualTo(3L);   // Terminal
    }

    // ─── Tier 1: hub-match + last trip at source ──────────────────────────────

    @Test
    void tier1_driverHubMatchesDestination_andLastTripEndedAtSource_selected() {
        Route route = makeSingleDayRoute();   // Source(1) → Terminal(3)
        Driver arjun = makeDriver(1L);
        Shift shift = makeShift(10L, arjun);

        when(routeService.findById(1L)).thenReturn(route);
        // Tier 1: shift found
        when(shiftService.findScheduledShiftsMatchingWindow(DATE, START, END, 3L)).thenReturn(List.of(shift));
        // Combined query: arjun qualifies (last trip at Source(1), not busy today)
        when(tripPersistence.findTier1QualifiedDriverIds(List.of(1L), 1L, DATE)).thenReturn(List.of(1L));

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).hasSize(1);
        assertThat(result.legs().get(0).availableDrivers().get(0).driverId()).isEqualTo(1L);
        // Tier 2 should NOT be consulted when Tier 1 returns results
        verify(driverAssignmentPersistence, never()).findAvailableShiftsForLocation(any(), any(), any(), any());
    }

    @Test
    void tier1_driverHubMatchesDestination_butLastTripNotAtSource_fallsToTier2() {
        Route route = makeSingleDayRoute();   // Source(1) → Terminal(3)
        Driver rahul = makeDriver(2L);
        Shift shift = makeShift(20L, rahul);

        when(routeService.findById(1L)).thenReturn(route);
        when(shiftService.findScheduledShiftsMatchingWindow(DATE, START, END, 3L)).thenReturn(List.of(shift));
        // Rahul's last trip did NOT end at Source(1) — not in qualified set
        when(tripPersistence.findTier1QualifiedDriverIds(List.of(2L), 1L, DATE)).thenReturn(List.of());
        // Falls to Tier 2: nothing there either
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(DATE, START, END, 1L)).thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).isEmpty();
        verify(driverAssignmentPersistence).findAvailableShiftsForLocation(DATE, START, END, 1L);
    }

    @Test
    void tier1_driverHasTripToday_excluded() {
        Route route = makeSingleDayRoute();
        Driver vikram = makeDriver(3L);
        Shift shift = makeShift(30L, vikram);

        when(routeService.findById(1L)).thenReturn(route);
        // Tier 1 candidate but busy today → not in qualified set
        when(shiftService.findScheduledShiftsMatchingWindow(DATE, START, END, 3L)).thenReturn(List.of(shift));
        when(tripPersistence.findTier1QualifiedDriverIds(List.of(3L), 1L, DATE)).thenReturn(List.of());
        // Falls to Tier 2: nothing there either
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(DATE, START, END, 1L)).thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).isEmpty();
    }

    // ─── Tier 2: source-assigned or hub=source, free, has shift in window ─────

    @Test
    void tier2_driverAssignedToSource_noTripToday_onWorkingDay_selected() {
        Route route = makeSingleDayRoute();
        Driver rohit = makeDriver(4L);
        Shift shift = makeShift(40L, rohit);

        when(routeService.findById(1L)).thenReturn(route);
        // Tier 1 empty
        when(shiftService.findScheduledShiftsMatchingWindow(DATE, START, END, 3L)).thenReturn(List.of());
        // Tier 2: merged query returns rohit's shift
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(DATE, START, END, 1L))
                .thenReturn(List.of(shift));

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).hasSize(1);
        assertThat(result.legs().get(0).availableDrivers().get(0).driverId()).isEqualTo(4L);
    }

    @Test
    void tier2_driverOnOffDay_excluded() {
        Route route = makeSingleDayRoute();

        when(routeService.findById(1L)).thenReturn(route);
        when(shiftService.findScheduledShiftsMatchingWindow(DATE, START, END, 3L)).thenReturn(List.of());
        // Tier 2 merged query: no shift for this driver on off-day → empty result
        when(driverAssignmentPersistence.findAvailableShiftsForLocation(DATE, START, END, 1L))
                .thenReturn(List.of());

        RouteDto result = availableDriverService.findForRoute(1L, DATE, START, END);

        assertThat(result.legs().get(0).availableDrivers()).isEmpty();
    }
}
