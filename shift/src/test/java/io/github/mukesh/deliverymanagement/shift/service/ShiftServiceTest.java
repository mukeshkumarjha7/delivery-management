package io.github.mukesh.deliverymanagement.shift.service;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.driver.service.DriverService;
import io.github.mukesh.deliverymanagement.shift.dto.ShiftPopulateRequest;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import io.github.mukesh.deliverymanagement.shift.persistence.ShiftPersistence;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import io.github.mukesh.deliverymanagement.vehicle.service.VehicleService;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShiftServiceTest {

    @Mock
    private ShiftPersistence shiftPersistence;
    @Mock
    private DriverService driverService;
    @Mock
    private VehicleService vehicleService;

    @InjectMocks
    private ShiftService shiftService;

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 6);
    private static final LocalTime START = LocalTime.of(8, 0);
    private static final LocalTime END = LocalTime.of(16, 0);

    private User makeUser(Long id) {
        User u = new User("d@test.com", "hash", UserRole.DRIVER);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private Driver makeDriver(Long id, User user) {
        Driver d = new Driver("John", "LIC" + id, "555");
        ReflectionTestUtils.setField(d, "id", id);
        d.assignUser(user);
        return d;
    }

    private Vehicle makeVehicle(Long id) {
        Vehicle v = new Vehicle("PLT" + id, "Truck", new BigDecimal("5000"));
        ReflectionTestUtils.setField(v, "id", id);
        return v;
    }

    private Shift makeScheduledShift(Driver driver) {
        Shift s = new Shift(TODAY, START, END);
        s.assignDriver(driver);
        return s;
    }

    // ─── findAll ──────────────────────────────────────────────────────────────

    @Test
    void findAll_returnsPaged() {
        when(shiftPersistence.findAll(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of()));
        assertThat(shiftService.findAll(PageRequest.of(0, 10))).isNotNull();
    }

    // ─── findById ─────────────────────────────────────────────────────────────

    @Test
    void findById_found() {
        Driver driver = makeDriver(1L, makeUser(10L));
        Shift shift = makeScheduledShift(driver);
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));

        assertThat(shiftService.findById(1L)).isEqualTo(shift);
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(shiftPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shiftService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── findByDriverId ───────────────────────────────────────────────────────

    @Test
    void findByDriverId_returnsList() {
        Driver driver = makeDriver(1L, makeUser(10L));
        Shift shift = makeScheduledShift(driver);
        when(shiftPersistence.findByDriverId(1L)).thenReturn(List.of(shift));

        assertThat(shiftService.findByDriverId(1L)).hasSize(1);
    }

    // ─── findActive ───────────────────────────────────────────────────────────

    @Test
    void findActive_returnsActiveShifts() {
        when(shiftPersistence.findByStatus(ShiftStatus.ACTIVE)).thenReturn(List.of());

        List<Shift> result = shiftService.findActive();

        assertThat(result).isEmpty();
    }

    // ─── create ───────────────────────────────────────────────────────────────

    @Test
    void create_withoutVehicle_success() {
        Driver driver = makeDriver(1L, makeUser(10L));
        Shift shift = new Shift(TODAY, START, END);
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.hasActiveShift(1L)).thenReturn(false);
        when(shiftPersistence.save(any())).thenReturn(shift);

        Shift result = shiftService.create(1L, null, shift);

        assertThat(result).isNotNull();
        verify(shiftPersistence).save(shift);
    }

    @Test
    void create_withVehicle_success() {
        Driver driver = makeDriver(1L, makeUser(10L));
        Vehicle vehicle = makeVehicle(5L);
        Shift shift = new Shift(TODAY, START, END);
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.hasActiveShift(1L)).thenReturn(false);
        when(vehicleService.findById(5L)).thenReturn(vehicle);
        when(shiftPersistence.vehicleAlreadyBookedOnDate(5L, TODAY)).thenReturn(false);
        when(shiftPersistence.save(any())).thenReturn(shift);

        Shift result = shiftService.create(1L, 5L, shift);

        assertThat(result).isNotNull();
    }

    @Test
    void create_driverAlreadyHasActiveShift_throws409() {
        Driver driver = makeDriver(1L, makeUser(10L));
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.hasActiveShift(1L)).thenReturn(true);

        assertThatThrownBy(() -> shiftService.create(1L, null, new Shift(TODAY, START, END)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("active shift");
    }

    @Test
    void create_vehicleAlreadyBooked_throws409() {
        Driver driver = makeDriver(1L, makeUser(10L));
        Vehicle vehicle = makeVehicle(5L);
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.hasActiveShift(1L)).thenReturn(false);
        when(vehicleService.findById(5L)).thenReturn(vehicle);
        when(shiftPersistence.vehicleAlreadyBookedOnDate(5L, TODAY)).thenReturn(true);

        assertThatThrownBy(() -> shiftService.create(1L, 5L, new Shift(TODAY, START, END)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already allocated");
    }

    // ─── allocateVehicle ──────────────────────────────────────────────────────

    @Test
    void allocateVehicle_success() {
        Driver driver = makeDriver(1L, makeUser(10L));
        Shift shift = makeScheduledShift(driver);
        Vehicle vehicle = makeVehicle(5L);
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));
        when(vehicleService.findById(5L)).thenReturn(vehicle);
        when(shiftPersistence.vehicleAlreadyBookedOnDate(5L, TODAY)).thenReturn(false);
        when(shiftPersistence.save(shift)).thenReturn(shift);

        shiftService.allocateVehicle(1L, 5L);

        assertThat(shift.getVehicle()).isEqualTo(vehicle);
    }

    @Test
    void allocateVehicle_shiftNotScheduled_throws400() {
        Driver driver = makeDriver(1L, makeUser(10L));
        Shift shift = makeScheduledShift(driver);
        shift.start();
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));

        assertThatThrownBy(() -> shiftService.allocateVehicle(1L, 5L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("SCHEDULED");
    }

    // ─── start ────────────────────────────────────────────────────────────────

    @Test
    void start_success_byOwner() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        Vehicle vehicle = makeVehicle(5L);
        shift.assignVehicle(vehicle);
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));
        when(shiftPersistence.save(shift)).thenReturn(shift);

        shiftService.start(1L, 10L, false);

        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.ACTIVE);
    }

    @Test
    void start_byAdmin_success() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        shift.assignVehicle(makeVehicle(5L));
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));
        when(shiftPersistence.save(shift)).thenReturn(shift);

        shiftService.start(1L, 99L, true);

        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.ACTIVE);
    }

    @Test
    void start_notOwnerNotAdmin_throwsForbiddenException() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));

        assertThatThrownBy(() -> shiftService.start(1L, 99L, false))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void start_noVehicle_throws400() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));

        assertThatThrownBy(() -> shiftService.start(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("vehicle");
    }

    @Test
    void start_alreadyActive_throws400() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        shift.assignVehicle(makeVehicle(5L));
        shift.start();
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));

        assertThatThrownBy(() -> shiftService.start(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("SCHEDULED");
    }

    // ─── complete ─────────────────────────────────────────────────────────────

    @Test
    void complete_success() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        shift.assignVehicle(makeVehicle(5L));
        shift.start();
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));
        when(shiftPersistence.save(shift)).thenReturn(shift);

        shiftService.complete(1L, 10L, false);

        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.COMPLETED);
    }

    @Test
    void complete_notActive_throws400() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));

        assertThatThrownBy(() -> shiftService.complete(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("ACTIVE");
    }

    // ─── cancel ───────────────────────────────────────────────────────────────

    @Test
    void cancel_scheduledShift_success() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));
        when(shiftPersistence.save(shift)).thenReturn(shift);

        shiftService.cancel(1L, 10L, false);

        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.CANCELLED);
    }

    @Test
    void cancel_activeShift_success() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        shift.assignVehicle(makeVehicle(5L));
        shift.start();
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));
        when(shiftPersistence.save(shift)).thenReturn(shift);

        shiftService.cancel(1L, 10L, false);

        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.CANCELLED);
    }

    @Test
    void cancel_completedShift_throws400() {
        User user = makeUser(10L);
        Driver driver = makeDriver(1L, user);
        Shift shift = makeScheduledShift(driver);
        shift.assignVehicle(makeVehicle(5L));
        shift.start();
        shift.complete();
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(shift));

        assertThatThrownBy(() -> shiftService.cancel(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("COMPLETED");
    }

    // ─── populateMonthlyShifts ────────────────────────────────────────────────

    @Test
    void populateMonthlyShifts_allDriversHaveExactly2OffDaysPerWeek() {
        // June 2026: 30 days, default off = THURSDAY + FRIDAY → 8 off, 22 working
        Driver driver = makeDriver(1L, makeUser(10L));
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.shiftExistsForDriverOnDate(anyLong(), any())).thenReturn(false);
        when(shiftPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ShiftPopulateRequest req = new ShiftPopulateRequest(1L, 2026, 6, null, null, null, null);
        List<Shift> created = shiftService.populateMonthlyShifts(req);

        assertThat(created).hasSize(22);
    }

    @Test
    void populateMonthlyShifts_differentDriversGetDifferentOffDays() {
        // Arjun Sharma: Monday + Tuesday off
        // Rahul Gupta: Saturday + Sunday off
        Driver arjun = makeDriver(1L, makeUser(10L));
        Driver rahul = makeDriver(2L, makeUser(11L));

        when(driverService.findById(1L)).thenReturn(arjun);
        when(driverService.findById(2L)).thenReturn(rahul);
        when(shiftPersistence.shiftExistsForDriverOnDate(anyLong(), any())).thenReturn(false);
        when(shiftPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // June 2026 starts Monday: Mon+Tue off = 5 Mon + 5 Tue = 10 off → 20 working days
        ShiftPopulateRequest req1 = new ShiftPopulateRequest(
                1L, 2026, 6,
                List.of(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.TUESDAY),
                null, null, null);
        List<Shift> arjunShifts = shiftService.populateMonthlyShifts(req1);

        // June 2026: Sat+Sun off = 4 Sat + 4 Sun = 8 off → 22 working days
        ShiftPopulateRequest req2 = new ShiftPopulateRequest(
                2L, 2026, 6,
                List.of(java.time.DayOfWeek.SATURDAY, java.time.DayOfWeek.SUNDAY),
                null, null, null);
        List<Shift> rahulShifts = shiftService.populateMonthlyShifts(req2);

        assertThat(arjunShifts).hasSize(20);
        assertThat(rahulShifts).hasSize(22);
        assertThat(arjunShifts.get(0).getShiftDate().getDayOfWeek())
                .isNotIn(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.TUESDAY);
        assertThat(rahulShifts.get(0).getShiftDate().getDayOfWeek())
                .isNotIn(java.time.DayOfWeek.SATURDAY, java.time.DayOfWeek.SUNDAY);
    }

    @Test
    void populateMonthlyShifts_threeOffDays_throws400() {
        ShiftPopulateRequest req = new ShiftPopulateRequest(
                1L, 2026, 6,
                List.of(java.time.DayOfWeek.MONDAY,
                        java.time.DayOfWeek.TUESDAY,
                        java.time.DayOfWeek.WEDNESDAY),
                null, null, null);

        assertThatThrownBy(() -> shiftService.populateMonthlyShifts(req))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("2 off days");
    }

    @Test
    void populateMonthlyShifts_oneOffDay_throws400() {
        ShiftPopulateRequest req = new ShiftPopulateRequest(
                1L, 2026, 6,
                List.of(java.time.DayOfWeek.FRIDAY),
                null, null, null);

        assertThatThrownBy(() -> shiftService.populateMonthlyShifts(req))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("2 off days");
    }

    @Test
    void populateMonthlyShifts_skipsExistingShifts() {
        Driver driver = makeDriver(1L, makeUser(10L));
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.shiftExistsForDriverOnDate(anyLong(), any())).thenReturn(true);

        ShiftPopulateRequest req = new ShiftPopulateRequest(1L, 2026, 6, null, null, null, null);
        List<Shift> created = shiftService.populateMonthlyShifts(req);

        assertThat(created).isEmpty();
        verify(shiftPersistence, never()).save(any());
    }

    @Test
    void populateMonthlyShifts_rotatingDefault_week1UsesBaseTime() {
        // June 2026, Thu+Fri off. June 2 (Tuesday) is in week 1 → should use base 08:00-16:00
        Driver driver = makeDriver(1L, makeUser(10L));
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.shiftExistsForDriverOnDate(anyLong(), any())).thenReturn(false);
        when(shiftPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ShiftPopulateRequest req = new ShiftPopulateRequest(
                1L, 2026, 6, null,
                LocalTime.of(8, 0), LocalTime.of(16, 0), null);  // constantShift=null → rotating
        List<Shift> created = shiftService.populateMonthlyShifts(req);

        // June 1 (Mon) is week 1 — first working day with Thu+Fri off
        Shift firstShift = created.stream()
                .filter(s -> s.getShiftDate().equals(LocalDate.of(2026, 6, 1)))
                .findFirst().orElseThrow();
        assertThat(firstShift.getStartTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(firstShift.getEndTime()).isEqualTo(LocalTime.of(16, 0));
    }

    @Test
    void populateMonthlyShifts_rotatingDefault_week2ShiftedBy2Hours() {
        // June 8 (Monday) is day 8 → weekIndex = (8-1)/7 = 1 → +2h → 10:00-18:00
        Driver driver = makeDriver(1L, makeUser(10L));
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.shiftExistsForDriverOnDate(anyLong(), any())).thenReturn(false);
        when(shiftPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ShiftPopulateRequest req = new ShiftPopulateRequest(
                1L, 2026, 6, null,
                LocalTime.of(8, 0), LocalTime.of(16, 0), null);
        List<Shift> created = shiftService.populateMonthlyShifts(req);

        Shift week2Shift = created.stream()
                .filter(s -> s.getShiftDate().equals(LocalDate.of(2026, 6, 8)))
                .findFirst().orElseThrow();
        assertThat(week2Shift.getStartTime()).isEqualTo(LocalTime.of(10, 0));
        assertThat(week2Shift.getEndTime()).isEqualTo(LocalTime.of(18, 0));
    }

    @Test
    void populateMonthlyShifts_rotatingDefault_week3ShiftedBy4Hours() {
        // June 15 (Monday) is day 15 → weekIndex = (15-1)/7 = 2 → +4h → 12:00-20:00
        Driver driver = makeDriver(1L, makeUser(10L));
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.shiftExistsForDriverOnDate(anyLong(), any())).thenReturn(false);
        when(shiftPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ShiftPopulateRequest req = new ShiftPopulateRequest(
                1L, 2026, 6, null,
                LocalTime.of(8, 0), LocalTime.of(16, 0), null);
        List<Shift> created = shiftService.populateMonthlyShifts(req);

        Shift week3Shift = created.stream()
                .filter(s -> s.getShiftDate().equals(LocalDate.of(2026, 6, 15)))
                .findFirst().orElseThrow();
        assertThat(week3Shift.getStartTime()).isEqualTo(LocalTime.of(12, 0));
        assertThat(week3Shift.getEndTime()).isEqualTo(LocalTime.of(20, 0));
    }

    @Test
    void populateMonthlyShifts_constantShift_allShiftsHaveSameTime() {
        // With constantShift=true, every working day should have the same 08:00-16:00 window
        Driver driver = makeDriver(1L, makeUser(10L));
        when(driverService.findById(1L)).thenReturn(driver);
        when(shiftPersistence.shiftExistsForDriverOnDate(anyLong(), any())).thenReturn(false);
        when(shiftPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ShiftPopulateRequest req = new ShiftPopulateRequest(
                1L, 2026, 6, null,
                LocalTime.of(8, 0), LocalTime.of(16, 0), true);  // constantShift=true
        List<Shift> created = shiftService.populateMonthlyShifts(req);

        assertThat(created).isNotEmpty();
        assertThat(created).allSatisfy(s -> {
            assertThat(s.getStartTime()).isEqualTo(LocalTime.of(8, 0));
            assertThat(s.getEndTime()).isEqualTo(LocalTime.of(16, 0));
        });
    }

    @Test
    void populateMonthlyShifts_twoDriversSameDay_differentShiftTimes() {
        // Vikram (week 2 = June 8, 08:00 base) gets 10:00-18:00 (rotating)
        // Suresh (constantShift) gets 08:00-16:00 all month
        Driver vikram = makeDriver(1L, makeUser(10L));
        Driver suresh = makeDriver(2L, makeUser(11L));

        when(driverService.findById(1L)).thenReturn(vikram);
        when(driverService.findById(2L)).thenReturn(suresh);
        when(shiftPersistence.shiftExistsForDriverOnDate(anyLong(), any())).thenReturn(false);
        when(shiftPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ShiftPopulateRequest vikramReq = new ShiftPopulateRequest(
                1L, 2026, 6, null,
                LocalTime.of(8, 0), LocalTime.of(16, 0), null);   // rotating
        ShiftPopulateRequest sureshReq = new ShiftPopulateRequest(
                2L, 2026, 6, null,
                LocalTime.of(8, 0), LocalTime.of(16, 0), true);   // constant

        List<Shift> vikramShifts = shiftService.populateMonthlyShifts(vikramReq);
        List<Shift> sureshShifts = shiftService.populateMonthlyShifts(sureshReq);

        // On June 8 (week 2): Vikram works 10:00-18:00, Suresh works 08:00-16:00 → different shifts
        Shift vikramJune8 = vikramShifts.stream()
                .filter(s -> s.getShiftDate().equals(LocalDate.of(2026, 6, 8)))
                .findFirst().orElseThrow();
        Shift sureshJune8 = sureshShifts.stream()
                .filter(s -> s.getShiftDate().equals(LocalDate.of(2026, 6, 8)))
                .findFirst().orElseThrow();

        assertThat(vikramJune8.getStartTime()).isEqualTo(LocalTime.of(10, 0));
        assertThat(sureshJune8.getStartTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(vikramJune8.getStartTime()).isNotEqualTo(sureshJune8.getStartTime());
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_success() {
        Driver driver = makeDriver(1L, makeUser(10L));
        when(shiftPersistence.findById(1L)).thenReturn(Optional.of(makeScheduledShift(driver)));

        shiftService.delete(1L);

        verify(shiftPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(shiftPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shiftService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(shiftPersistence, never()).delete(anyLong());
    }

    // ─── Shift.overlapsWith ───────────────────────────────────────────────────

    @Test
    void overlapsWith_sameDate_overlappingWindow_returnsTrue() {
        Shift shift = new Shift(TODAY, LocalTime.of(8, 0), LocalTime.of(16, 0));
        assertThat(shift.overlapsWith(TODAY, LocalTime.of(10, 0), LocalTime.of(18, 0))).isTrue();
    }

    @Test
    void overlapsWith_differentDate_returnsFalse() {
        Shift shift = new Shift(TODAY, START, END);
        assertThat(shift.overlapsWith(TODAY.plusDays(1), START, END)).isFalse();
    }

    @Test
    void overlapsWith_adjacentWindowNoOverlap_returnsFalse() {
        Shift shift = new Shift(TODAY, LocalTime.of(8, 0), LocalTime.of(16, 0));
        assertThat(shift.overlapsWith(TODAY, LocalTime.of(16, 0), LocalTime.of(20, 0))).isFalse();
    }
}
