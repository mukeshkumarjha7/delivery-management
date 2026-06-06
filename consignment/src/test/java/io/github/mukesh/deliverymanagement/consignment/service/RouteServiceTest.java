package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentPersistence;
import io.github.mukesh.deliverymanagement.consignment.persistence.route.RoutePersistence;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.driver.service.DriverService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RouteServiceTest {

    @Mock private RoutePersistence routePersistence;
    @Mock private DriverAssignmentPersistence driverAssignmentPersistence;
    @Mock private LocationService locationService;
    @Mock private DriverService driverService;

    @InjectMocks
    private RouteService routeService;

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

    private Route makeRoute(Long id) {
        Location src = makeLocation(1L, "Source", new BigDecimal("25.0"), new BigDecimal("55.0"));
        Location hub = makeLocation(2L, "Hub",    new BigDecimal("26.0"), new BigDecimal("56.0"));
        Location ter = makeLocation(3L, "Terminal", new BigDecimal("27.0"), new BigDecimal("57.0"));
        Route r = new Route("R1", src, hub, ter, new BigDecimal("200.00"), false);
        ReflectionTestUtils.setField(r, "id", id);
        return r;
    }

    // ─── findAll ──────────────────────────────────────────────────────────────

    @Test
    void findAll_returnsPaged() {
        when(routePersistence.findAll(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of()));
        assertThat(routeService.findAll(PageRequest.of(0, 10))).isNotNull();
    }

    // ─── findById ─────────────────────────────────────────────────────────────

    @Test
    void findById_found() {
        Route route = makeRoute(1L);
        when(routePersistence.findById(1L)).thenReturn(Optional.of(route));

        assertThat(routeService.findById(1L).getName()).isEqualTo("R1");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(routePersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> routeService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── create ───────────────────────────────────────────────────────────────

    @Test
    void create_shortRoute_singleDay() {
        // ~157 km (within 400km limit) → multiDay = false
        Location src = makeLocation(1L, "Src", new BigDecimal("25.0"), new BigDecimal("55.0"));
        Location hub = makeLocation(2L, "Hub", new BigDecimal("26.0"), new BigDecimal("55.0"));
        Location ter = makeLocation(3L, "Ter", new BigDecimal("26.0"), new BigDecimal("56.5"));

        when(locationService.findById(1L)).thenReturn(src);
        when(locationService.findById(2L)).thenReturn(hub);
        when(locationService.findById(3L)).thenReturn(ter);
        when(routePersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Route result = routeService.create("Short Route", 1L, 2L, 3L);

        assertThat(result.isMultiDay()).isFalse();
        assertThat(result.getName()).isEqualTo("Short Route");
    }

    @Test
    void create_longRoute_multiDay() {
        // Source in UAE, Terminal in Egypt → ~2500+ km → multiDay = true
        Location src = makeLocation(1L, "Dubai",  new BigDecimal("25.0"), new BigDecimal("55.0"));
        Location hub = makeLocation(2L, "Hub",    new BigDecimal("25.0"), new BigDecimal("45.0"));
        Location ter = makeLocation(3L, "Cairo",  new BigDecimal("30.0"), new BigDecimal("31.0"));

        when(locationService.findById(1L)).thenReturn(src);
        when(locationService.findById(2L)).thenReturn(hub);
        when(locationService.findById(3L)).thenReturn(ter);
        when(routePersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Route result = routeService.create("Long Route", 1L, 2L, 3L);

        assertThat(result.isMultiDay()).isTrue();
    }

    @Test
    void create_sourceNoCoordinates_throws400() {
        Location src = makeLocation(1L, "NoCoords", null, null);
        Location hub = makeLocation(2L, "Hub", new BigDecimal("26.0"), new BigDecimal("55.0"));
        Location ter = makeLocation(3L, "Ter", new BigDecimal("27.0"), new BigDecimal("56.0"));

        when(locationService.findById(1L)).thenReturn(src);
        when(locationService.findById(2L)).thenReturn(hub);
        when(locationService.findById(3L)).thenReturn(ter);

        assertThatThrownBy(() -> routeService.create("R1", 1L, 2L, 3L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("no coordinates");

        verify(routePersistence, never()).save(any());
    }

    // ─── assignDriverToLocation ───────────────────────────────────────────────

    @Test
    void assignDriverToLocation_success() {
        Location loc = makeLocation(1L, "Hub", new BigDecimal("25.0"), new BigDecimal("55.0"));
        Driver driver = makeDriver(1L);
        DriverAssignment assignment = new DriverAssignment(loc, driver);

        when(driverAssignmentPersistence.existsByLocationIdAndDriverId(1L, 1L)).thenReturn(false);
        when(locationService.findById(1L)).thenReturn(loc);
        when(driverService.findById(1L)).thenReturn(driver);
        when(driverAssignmentPersistence.save(any())).thenReturn(assignment);

        DriverAssignment result = routeService.assignDriverToLocation(1L, 1L);

        assertThat(result).isNotNull();
    }

    @Test
    void assignDriverToLocation_alreadyAssigned_throws409() {
        when(driverAssignmentPersistence.existsByLocationIdAndDriverId(1L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> routeService.assignDriverToLocation(1L, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already assigned");
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_success() {
        when(routePersistence.findById(1L)).thenReturn(Optional.of(makeRoute(1L)));

        routeService.delete(1L);

        verify(routePersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(routePersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> routeService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
