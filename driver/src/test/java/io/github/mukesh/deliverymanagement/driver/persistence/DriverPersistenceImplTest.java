package io.github.mukesh.deliverymanagement.driver.persistence;

import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverPersistenceImplTest {

    @Mock private DriverRepository driverRepository;
    @InjectMocks private DriverPersistenceImpl impl;

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.of(new Driver("John", "LIC001", "555")));
        when(driverRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        Driver d = new Driver("John", "LIC001", "555");
        when(driverRepository.findById(1L)).thenReturn(Optional.of(d));
        assertThat(impl.findById(1L)).contains(d);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(driverRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void existsByLicenseNumber_delegatesToRepository() {
        when(driverRepository.existsByLicenseNumber("LIC001")).thenReturn(true);
        assertThat(impl.existsByLicenseNumber("LIC001")).isTrue();
    }

    @Test
    void save_delegatesToRepository() {
        Driver d = new Driver("John", "LIC001", "555");
        when(driverRepository.save(d)).thenReturn(d);
        assertThat(impl.save(d)).isEqualTo(d);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(driverRepository).deleteById(1L);
    }
}
