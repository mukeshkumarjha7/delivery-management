package io.github.mukesh.deliverymanagement.driver.service;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.driver.models.DriverStatus;
import io.github.mukesh.deliverymanagement.driver.persistence.DriverPersistence;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.user.service.UserService;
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

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    @Mock private DriverPersistence driverPersistence;
    @Mock private UserService userService;

    @InjectMocks private DriverService driverService;

    // ─── Indian male names, state-specific licenses ──────────────────────────

    private static final String[][] DRIVERS = {
        // {name, license, phone, state}
        {"Arjun Sharma",    "LIC-MH-0001", "9800000001"},
        {"Rahul Gupta",     "LIC-UP-0002", "9800000002"},
        {"Vikram Singh",    "LIC-DL-0003", "9800000003"},
        {"Rohit Patel",     "LIC-GJ-0004", "9800000004"},
        {"Amit Verma",      "LIC-MP-0005", "9800000005"},
        {"Suresh Kumar",    "LIC-TN-0006", "9800000006"},
        {"Ravi Krishnan",   "LIC-KA-0007", "9800000007"},
        {"Manoj Tiwari",    "LIC-UP-0008", "9800000008"},
        {"Sanjay Mishra",   "LIC-MH-0009", "9800000009"},
        {"Deepak Nair",     "LIC-KL-0010", "9800000010"},
        {"Karan Mehta",     "LIC-GJ-0011", "9800000011"},
        {"Aakash Yadav",    "LIC-BR-0012", "9800000012"},
        {"Prashant Joshi",  "LIC-MH-0013", "9800000013"},
        {"Nitin Bhatt",     "LIC-RJ-0014", "9800000014"},
        {"Rajesh Iyer",     "LIC-TN-0015", "9800000015"},
    };

    private Driver makeDriver(Long id, int idx) {
        Driver d = new Driver(DRIVERS[idx][0], DRIVERS[idx][1], DRIVERS[idx][2]);
        ReflectionTestUtils.setField(d, "id", id);
        return d;
    }

    private User makeUser(Long id) {
        User u = new User("user" + id + "@test.com", "hash", UserRole.DRIVER);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private List<Driver> all15Drivers() {
        return java.util.stream.IntStream.range(0, 15)
                .mapToObj(i -> makeDriver((long) (i + 1), i))
                .toList();
    }

    // ─── findAll ──────────────────────────────────────────────────────────────

    @Test
    void findAll_defaultPage_returnsFirst10OrderedById() {
        Pageable pageable = PageRequest.of(0, 10);
        List<Driver> first10 = all15Drivers().subList(0, 10);
        when(driverPersistence.findAll(pageable)).thenReturn(new PageImpl<>(first10));

        Page<Driver> result = driverService.findAll(pageable);

        assertThat(result.getContent()).hasSize(10);
        assertThat(result.getContent().get(0).getLicenseNumber()).isEqualTo("LIC-MH-0001");
        assertThat(result.getContent().get(9).getLicenseNumber()).isEqualTo("LIC-KL-0010");
    }

    @Test
    void findAll_secondPage_returnsRemaining5() {
        Pageable pageable = PageRequest.of(1, 10);
        List<Driver> last5 = all15Drivers().subList(10, 15);
        when(driverPersistence.findAll(pageable))
                .thenReturn(new PageImpl<>(last5, pageable, 15));

        Page<Driver> result = driverService.findAll(pageable);

        assertThat(result.getContent()).hasSize(5);
        assertThat(result.getTotalElements()).isEqualTo(15);
    }

    // ─── findById ─────────────────────────────────────────────────────────────

    @Test
    void findById_found() {
        Driver driver = makeDriver(1L, 0);
        when(driverPersistence.findById(1L)).thenReturn(Optional.of(driver));

        assertThat(driverService.findById(1L).getName()).isEqualTo("Arjun Sharma");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(driverPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> driverService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── create ───────────────────────────────────────────────────────────────

    @Test
    void create_success() {
        Driver driver = makeDriver(1L, 0);
        User user = makeUser(10L);
        when(driverPersistence.existsByLicenseNumber("LIC-MH-0001")).thenReturn(false);
        when(userService.findById(10L)).thenReturn(user);
        when(driverPersistence.save(driver)).thenReturn(driver);

        Driver result = driverService.create(driver, 10L);

        assertThat(result.getUser()).isEqualTo(user);
        verify(driverPersistence).save(driver);
    }

    @Test
    void create_duplicateLicense_sameDriverDifferentUser_throws409() {
        Driver arjun = makeDriver(1L, 0);           // LIC-MH-0001
        Driver rahul = new Driver("Rahul Gupta", "LIC-MH-0001", "9800000002");

        when(driverPersistence.existsByLicenseNumber("LIC-MH-0001")).thenReturn(true);

        assertThatThrownBy(() -> driverService.create(rahul, 2L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already exists");

        verify(driverPersistence, never()).save(any());
    }

    @Test
    void create_userNotFound_throwsResourceNotFoundException() {
        Driver driver = makeDriver(3L, 2);           // Vikram Singh
        when(driverPersistence.existsByLicenseNumber("LIC-DL-0003")).thenReturn(false);
        when(userService.findById(99L)).thenThrow(new ResourceNotFoundException("User", 99L));

        assertThatThrownBy(() -> driverService.create(driver, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── update ───────────────────────────────────────────────────────────────

    @Test
    void update_success_nameAndPhone() {
        Driver existing = makeDriver(1L, 0);         // Arjun Sharma, LIC-MH-0001
        Driver updated  = new Driver("Arjun Sharma Updated", "LIC-MH-0001", "9900000001");
        updated.update("Arjun Sharma Updated", "9900000001", DriverStatus.ACTIVE);

        when(driverPersistence.findById(1L)).thenReturn(Optional.of(existing));
        when(driverPersistence.save(existing)).thenReturn(existing);

        driverService.update(1L, updated);

        assertThat(existing.getName()).isEqualTo("Arjun Sharma Updated");
        verify(driverPersistence).save(existing);
    }

    @Test
    void update_licenseChangedToUniqueValue_success() {
        Driver existing = makeDriver(1L, 0);          // LIC-MH-0001
        Driver updated  = new Driver("Arjun Sharma", "LIC-MH-0099", "9800000001");

        when(driverPersistence.findById(1L)).thenReturn(Optional.of(existing));
        when(driverPersistence.existsByLicenseNumber("LIC-MH-0099")).thenReturn(false);
        when(driverPersistence.save(existing)).thenReturn(existing);

        driverService.update(1L, updated);

        assertThat(existing.getLicenseNumber()).isEqualTo("LIC-MH-0099");
    }

    @Test
    void update_licenseChangedToExistingLicense_throws409() {
        Driver existing = makeDriver(1L, 0);           // LIC-MH-0001
        Driver updated  = new Driver("Arjun Sharma", "LIC-UP-0002", "9800000001");

        when(driverPersistence.findById(1L)).thenReturn(Optional.of(existing));
        when(driverPersistence.existsByLicenseNumber("LIC-UP-0002")).thenReturn(true);

        assertThatThrownBy(() -> driverService.update(1L, updated))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already exists");

        verify(driverPersistence, never()).save(any());
    }

    @Test
    void update_notFound_throwsResourceNotFoundException() {
        when(driverPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> driverService.update(99L, new Driver("X", "LIC-XX-9999", "0")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_success() {
        when(driverPersistence.findById(1L)).thenReturn(Optional.of(makeDriver(1L, 0)));

        driverService.delete(1L);

        verify(driverPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(driverPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> driverService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(driverPersistence, never()).delete(any());
    }
}
