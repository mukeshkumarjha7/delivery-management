package io.github.mukesh.deliverymanagement.consignment.persistence;

import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripPersistenceImpl;
import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripRepository;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripPersistenceImplTest {

    @Mock private TripRepository tripRepository;
    @InjectMocks private TripPersistenceImpl impl;

    @Test
    void save_delegatesToRepository() {
        Trip t = mock(Trip.class);
        when(tripRepository.save(t)).thenReturn(t);
        assertThat(impl.save(t)).isEqualTo(t);
    }

    @Test
    void findById_delegatesToRepository() {
        Trip t = mock(Trip.class);
        when(tripRepository.findById(1L)).thenReturn(Optional.of(t));
        assertThat(impl.findById(1L)).contains(t);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(tripRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void findByRouteId_delegatesToRepository() {
        Trip t = mock(Trip.class);
        when(tripRepository.findByRouteId(1L)).thenReturn(List.of(t));
        assertThat(impl.findByRouteId(1L)).containsExactly(t);
    }

    @Test
    void findDriversWhoArrivedAt_delegatesToRepository() {
        LocalDate from = LocalDate.of(2026, 6, 1);
        LocalDate to   = LocalDate.of(2026, 6, 7);
        Driver d = new Driver("John", "LIC001", "555");
        when(tripRepository.findDriversWhoArrivedAt(1L, from, to)).thenReturn(List.of(d));
        assertThat(impl.findDriversWhoArrivedAt(1L, from, to)).containsExactly(d);
    }

    @Test
    void findActiveTripsForDriver_delegatesToRepository() {
        LocalDate from = LocalDate.of(2026, 6, 1);
        LocalDate to   = LocalDate.of(2026, 6, 7);
        when(tripRepository.findActiveTripsForDriver(1L, from, to)).thenReturn(List.of());
        assertThat(impl.findActiveTripsForDriver(1L, from, to)).isEmpty();
    }
}
