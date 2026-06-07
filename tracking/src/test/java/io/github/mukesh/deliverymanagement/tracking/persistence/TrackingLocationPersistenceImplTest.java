package io.github.mukesh.deliverymanagement.tracking.persistence;

import io.github.mukesh.deliverymanagement.tracking.models.TrackingLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrackingLocationPersistenceImplTest {

    @Mock private TrackingLocationRepository trackingLocationRepository;
    @InjectMocks private TrackingLocationPersistenceImpl impl;

    @Test
    void save_delegatesToRepository() {
        TrackingLocation loc = mock(TrackingLocation.class);
        when(trackingLocationRepository.save(loc)).thenReturn(loc);
        assertThat(impl.save(loc)).isEqualTo(loc);
    }

    @Test
    void findLatestByVehicleId_delegatesToRepository() {
        TrackingLocation loc = mock(TrackingLocation.class);
        when(trackingLocationRepository.findFirstByVehicleIdOrderByRecordedAtDesc(5L))
                .thenReturn(Optional.of(loc));
        assertThat(impl.findLatestByVehicleId(5L)).contains(loc);
    }

    @Test
    void findLatestByVehicleId_noData_returnsEmpty() {
        when(trackingLocationRepository.findFirstByVehicleIdOrderByRecordedAtDesc(99L))
                .thenReturn(Optional.empty());
        assertThat(impl.findLatestByVehicleId(99L)).isEmpty();
    }
}
