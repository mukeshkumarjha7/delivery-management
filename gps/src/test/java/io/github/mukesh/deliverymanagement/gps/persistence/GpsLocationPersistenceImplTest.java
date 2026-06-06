package io.github.mukesh.deliverymanagement.gps.persistence;

import io.github.mukesh.deliverymanagement.gps.models.GpsLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GpsLocationPersistenceImplTest {

    @Mock private GpsLocationRepository gpsLocationRepository;
    @InjectMocks private GpsLocationPersistenceImpl impl;

    @Test
    void save_delegatesToRepository() {
        GpsLocation loc = mock(GpsLocation.class);
        when(gpsLocationRepository.save(loc)).thenReturn(loc);
        assertThat(impl.save(loc)).isEqualTo(loc);
    }

    @Test
    void findLatestByVehicleId_delegatesToRepository() {
        GpsLocation loc = mock(GpsLocation.class);
        when(gpsLocationRepository.findFirstByVehicleIdOrderByRecordedAtDesc(5L))
                .thenReturn(Optional.of(loc));
        assertThat(impl.findLatestByVehicleId(5L)).contains(loc);
    }

    @Test
    void findLatestByVehicleId_noData_returnsEmpty() {
        when(gpsLocationRepository.findFirstByVehicleIdOrderByRecordedAtDesc(99L))
                .thenReturn(Optional.empty());
        assertThat(impl.findLatestByVehicleId(99L)).isEmpty();
    }
}
