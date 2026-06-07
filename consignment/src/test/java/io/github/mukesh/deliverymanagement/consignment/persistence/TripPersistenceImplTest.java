package io.github.mukesh.deliverymanagement.consignment.persistence;

import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripPersistenceImpl;
import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
}
