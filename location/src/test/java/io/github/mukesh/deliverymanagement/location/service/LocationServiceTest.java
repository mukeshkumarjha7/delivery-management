package io.github.mukesh.deliverymanagement.location.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.location.persistence.LocationPersistence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
class LocationServiceTest {

    @Mock
    private LocationPersistence locationPersistence;

    @InjectMocks
    private LocationService locationService;

    private Location makeLocation(Long id, String name) {
        Location loc = new Location(name, "123 Main St", LocationType.HUB,
                new BigDecimal("25.000000"), new BigDecimal("55.000000"));
        ReflectionTestUtils.setField(loc, "id", id);
        return loc;
    }

    @Test
    void findAll_returnsPaged() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Location> page = new PageImpl<>(List.of(makeLocation(1L, "Hub A")));
        when(locationPersistence.findAll(pageable)).thenReturn(page);

        Page<Location> result = locationService.findAll(pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void findById_found() {
        Location loc = makeLocation(1L, "Hub A");
        when(locationPersistence.findById(1L)).thenReturn(Optional.of(loc));

        Location result = locationService.findById(1L);

        assertThat(result.getName()).isEqualTo("Hub A");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(locationPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> locationService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_success() {
        Location loc = makeLocation(null, "Terminal B");
        when(locationPersistence.existsByName("Terminal B")).thenReturn(false);
        when(locationPersistence.save(loc)).thenReturn(loc);

        Location result = locationService.create(loc);

        assertThat(result.getName()).isEqualTo("Terminal B");
        verify(locationPersistence).save(loc);
    }

    @Test
    void create_duplicateName_throws409() {
        Location loc = new Location("Hub A", "Addr", LocationType.HUB, null, null);
        when(locationPersistence.existsByName("Hub A")).thenReturn(true);

        assertThatThrownBy(() -> locationService.create(loc))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already exists");

        verify(locationPersistence, never()).save(any());
    }

    @Test
    void update_success() {
        Location existing = makeLocation(1L, "Old Name");
        Location updated = new Location("New Name", "New Addr", LocationType.TERMINAL,
                new BigDecimal("26.000000"), new BigDecimal("56.000000"));
        when(locationPersistence.findById(1L)).thenReturn(Optional.of(existing));
        when(locationPersistence.save(existing)).thenReturn(existing);

        Location result = locationService.update(1L, updated);

        assertThat(result.getName()).isEqualTo("New Name");
    }

    @Test
    void update_notFound_throwsResourceNotFoundException() {
        Location updated = new Location("X", null, LocationType.HUB, null, null);
        when(locationPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> locationService.update(99L, updated))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_success() {
        Location loc = makeLocation(1L, "Hub A");
        when(locationPersistence.findById(1L)).thenReturn(Optional.of(loc));

        locationService.delete(1L);

        verify(locationPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(locationPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> locationService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(locationPersistence, never()).delete(any());
    }
}
