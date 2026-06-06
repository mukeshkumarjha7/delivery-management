package io.github.mukesh.deliverymanagement.location.persistence;

import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LocationPersistenceImplTest {

    @Mock private LocationRepository locationRepository;
    @InjectMocks private LocationPersistenceImpl impl;

    private Location loc() {
        return new Location("Hub", "Addr", LocationType.HUB,
                new BigDecimal("25.0"), new BigDecimal("55.0"));
    }

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.of(loc()));
        when(locationRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        Location l = loc();
        when(locationRepository.findById(1L)).thenReturn(Optional.of(l));
        assertThat(impl.findById(1L)).contains(l);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(locationRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void existsByName_delegatesToRepository() {
        when(locationRepository.existsByName("Hub")).thenReturn(true);
        assertThat(impl.existsByName("Hub")).isTrue();
    }

    @Test
    void save_delegatesToRepository() {
        Location l = loc();
        when(locationRepository.save(l)).thenReturn(l);
        assertThat(impl.save(l)).isEqualTo(l);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(locationRepository).deleteById(1L);
    }
}
