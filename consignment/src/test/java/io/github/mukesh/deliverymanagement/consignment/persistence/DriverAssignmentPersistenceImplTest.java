package io.github.mukesh.deliverymanagement.consignment.persistence;

import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentPersistenceImpl;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentRepository;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverAssignmentPersistenceImplTest {

    @Mock private DriverAssignmentRepository driverAssignmentRepository;
    @InjectMocks private DriverAssignmentPersistenceImpl impl;

    @Test
    void findDriversByLocationId_delegatesToRepository() {
        Driver d = new Driver("John", "LIC001", "555");
        when(driverAssignmentRepository.findDriversByLocationId(1L)).thenReturn(List.of(d));
        assertThat(impl.findDriversByLocationId(1L)).containsExactly(d);
    }

    @Test
    void existsByLocationIdAndDriverId_delegatesToRepository() {
        when(driverAssignmentRepository.existsByLocationIdAndDriverId(1L, 2L)).thenReturn(true);
        assertThat(impl.existsByLocationIdAndDriverId(1L, 2L)).isTrue();
    }

    @Test
    void save_delegatesToRepository() {
        DriverAssignment da = mock(DriverAssignment.class);
        when(driverAssignmentRepository.save(da)).thenReturn(da);
        assertThat(impl.save(da)).isEqualTo(da);
    }
}
