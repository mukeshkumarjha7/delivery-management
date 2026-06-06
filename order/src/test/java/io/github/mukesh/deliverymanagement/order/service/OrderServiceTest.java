package io.github.mukesh.deliverymanagement.order.service;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.order.dto.CoLoadOpportunity;
import io.github.mukesh.deliverymanagement.order.dto.VehicleAssignment;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderItem;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
import io.github.mukesh.deliverymanagement.order.persistence.OrderPersistence;
import io.github.mukesh.deliverymanagement.product.models.Product;
import io.github.mukesh.deliverymanagement.product.service.ProductService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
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
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderPersistence orderPersistence;
    @Mock private ShiftService shiftService;
    @Mock private LocationService locationService;
    @Mock private ProductService productService;
    @Mock private InventoryService inventoryService;

    @InjectMocks private OrderService orderService;

    // ─── Indian male names ────────────────────────────────────────────────────

    private static final String[] NAMES = {
        "Arjun Sharma", "Rahul Gupta", "Vikram Singh", "Rohit Patel", "Amit Verma",
        "Suresh Kumar", "Ravi Krishnan", "Manoj Tiwari", "Sanjay Mishra", "Deepak Nair",
        "Karan Mehta", "Aakash Yadav", "Prashant Joshi", "Nitin Bhatt", "Rajesh Iyer"
    };

    private User makeUser(Long id) {
        User u = new User("user" + id + "@test.com", "hash", UserRole.DRIVER);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private Driver makeDriver(Long id, User user) {
        Driver d = new Driver(NAMES[(int)(id - 1) % 15], "LIC-MH-" + String.format("%04d", id), "98" + id);
        ReflectionTestUtils.setField(d, "id", id);
        d.assignUser(user);
        return d;
    }

    private Shift makeShiftForUser(Long userId) {
        User user = makeUser(userId);
        Driver driver = makeDriver(userId, user);
        Shift shift = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        ReflectionTestUtils.setField(shift, "id", 10L + userId);
        shift.assignDriver(driver);
        return shift;
    }

    private Location makeLocation(Long id, String name) {
        Location loc = new Location(name, name + " Address", LocationType.HUB,
                new BigDecimal("19.0"), new BigDecimal("72.0"));
        ReflectionTestUtils.setField(loc, "id", id);
        return loc;
    }

    private Product makeProduct(Long id, String name) {
        Product p = new Product(name, "category");
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    private Inventory mockInventory(Long productId, BigDecimal qty) {
        Inventory inv = mock(Inventory.class);
        Product prod = makeProduct(productId, "Product-" + productId);
        when(inv.getProduct()).thenReturn(prod);
        when(inv.getQuantityGallons()).thenReturn(qty);
        return inv;
    }

    private Order makeOrder(Long shiftUserId, Long orderId) {
        OrderItem item = new OrderItem(1L, new BigDecimal("100.00"));
        Order order = new Order(List.of(item));
        ReflectionTestUtils.setField(order, "id", orderId);
        Shift shift = makeShiftForUser(shiftUserId);
        order.assignTo(shift, makeLocation(2L, "Mumbai-Hub"));
        return order;
    }

    private List<Order> all15Orders() {
        return java.util.stream.LongStream.rangeClosed(1, 15)
                .mapToObj(i -> makeOrder(i, i))
                .toList();
    }

    // ─── findAll ──────────────────────────────────────────────────────────────

    @Test
    void findAll_defaultPage_returnsFirst10OrderedById() {
        List<Order> first10 = all15Orders().subList(0, 10);
        when(orderPersistence.findAll(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(first10));

        var result = orderService.findAll(PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(10);
    }

    @Test
    void findAll_secondPage_returnsRemaining5() {
        List<Order> last5 = all15Orders().subList(10, 15);
        when(orderPersistence.findAll(PageRequest.of(1, 10)))
                .thenReturn(new PageImpl<>(last5, PageRequest.of(1, 10), 15));

        var result = orderService.findAll(PageRequest.of(1, 10));

        assertThat(result.getContent()).hasSize(5);
        assertThat(result.getTotalElements()).isEqualTo(15);
    }

    // ─── findById ─────────────────────────────────────────────────────────────

    @Test
    void findById_found() {
        Order order = makeOrder(10L, 1L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThat(orderService.findById(1L).getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(orderPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── findByShiftId / findByDriverId ───────────────────────────────────────

    @Test
    void findByShiftId_returnsList() {
        when(orderPersistence.findByShiftId(10L)).thenReturn(List.of());
        assertThat(orderService.findByShiftId(10L)).isEmpty();
    }

    @Test
    void findByDriverId_returnsList() {
        when(orderPersistence.findByDriverId(1L)).thenReturn(List.of());
        assertThat(orderService.findByDriverId(1L)).isEmpty();
    }

    // ─── getDriverSchedule ────────────────────────────────────────────────────

    @Test
    void getDriverSchedule_returnsSchedulePerShift() {
        Shift shift = makeShiftForUser(10L);
        when(shiftService.findByDriverId(1L)).thenReturn(List.of(shift));
        when(orderPersistence.findByShiftId(shift.getId())).thenReturn(List.of());

        var schedule = orderService.getDriverSchedule(1L);

        assertThat(schedule).hasSize(1);
    }

    // ─── create ───────────────────────────────────────────────────────────────

    @Test
    void create_success() {
        Shift shift      = makeShiftForUser(10L);
        Location destLoc = makeLocation(2L, "Mumbai-Hub");
        Product product  = makeProduct(1L, "HSD Diesel");
        Inventory srcInv = mockInventory(1L, new BigDecimal("500.00"));
        OrderItem item   = new OrderItem(1L, new BigDecimal("100.00"));
        Order order      = new Order(List.of(item));

        when(shiftService.findById(10L)).thenReturn(shift);
        when(locationService.findById(2L)).thenReturn(destLoc);
        when(productService.findById(1L)).thenReturn(product);
        when(inventoryService.findByLocationId(1L)).thenReturn(List.of(srcInv));
        when(orderPersistence.save(order)).thenReturn(order);

        Order result = orderService.create(10L, 1L, 2L, order);

        assertThat(result.getShift()).isEqualTo(shift);
        assertThat(result.getLocation()).isEqualTo(destLoc);
        verify(productService).findById(1L);
    }

    @Test
    void create_productNotAtSourceLocation_throws400() {
        Shift shift      = makeShiftForUser(10L);
        Location destLoc = makeLocation(2L, "Mumbai-Hub");
        Product product  = makeProduct(99L, "Unknown Product");
        OrderItem item   = new OrderItem(99L, new BigDecimal("50.00"));
        Order order      = new Order(List.of(item));

        when(shiftService.findById(10L)).thenReturn(shift);
        when(locationService.findById(2L)).thenReturn(destLoc);
        when(productService.findById(99L)).thenReturn(product);
        when(inventoryService.findByLocationId(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> orderService.create(10L, 1L, 2L, order))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void create_insufficientQuantityAtSource_throws400() {
        Shift shift      = makeShiftForUser(10L);
        Location destLoc = makeLocation(2L, "Mumbai-Hub");
        Product product  = makeProduct(1L, "HSD Diesel");
        Inventory srcInv = mockInventory(1L, new BigDecimal("50.00"));
        OrderItem item   = new OrderItem(1L, new BigDecimal("200.00"));
        Order order      = new Order(List.of(item));

        when(shiftService.findById(10L)).thenReturn(shift);
        when(locationService.findById(2L)).thenReturn(destLoc);
        when(productService.findById(1L)).thenReturn(product);
        when(inventoryService.findByLocationId(1L)).thenReturn(List.of(srcInv));

        assertThatThrownBy(() -> orderService.create(10L, 1L, 2L, order))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Insufficient quantity");
    }

    @Test
    void create_multipleProductsInOneOrder_allResolved() {
        Shift shift      = makeShiftForUser(10L);
        Location destLoc = makeLocation(2L, "Pune-Hub");
        Product diesel   = makeProduct(1L, "HSD Diesel");
        Product petrol   = makeProduct(2L, "MS Petrol");
        Inventory srcDiesel = mockInventory(1L, new BigDecimal("500.00"));
        Inventory srcPetrol = mockInventory(2L, new BigDecimal("500.00"));

        OrderItem dieselItem = new OrderItem(1L, new BigDecimal("100.00"));
        OrderItem petrolItem = new OrderItem(2L, new BigDecimal("150.00"));
        Order order = new Order(List.of(dieselItem, petrolItem));

        when(shiftService.findById(10L)).thenReturn(shift);
        when(locationService.findById(2L)).thenReturn(destLoc);
        when(productService.findById(1L)).thenReturn(diesel);
        when(productService.findById(2L)).thenReturn(petrol);
        when(inventoryService.findByLocationId(1L)).thenReturn(List.of(srcDiesel, srcPetrol));
        when(orderPersistence.save(order)).thenReturn(order);

        Order result = orderService.create(10L, 1L, 2L, order);

        assertThat(result.getItems()).hasSize(2);
        verify(productService).findById(1L);
        verify(productService).findById(2L);
    }

    @Test
    void create_productNotFound_throwsResourceNotFoundException() {
        Shift shift      = makeShiftForUser(10L);
        Location destLoc = makeLocation(2L, "Mumbai-Hub");
        OrderItem item   = new OrderItem(99L, new BigDecimal("100.00"));
        Order order      = new Order(List.of(item));

        when(shiftService.findById(10L)).thenReturn(shift);
        when(locationService.findById(2L)).thenReturn(destLoc);
        when(productService.findById(99L)).thenThrow(new ResourceNotFoundException("Product", 99L));

        assertThatThrownBy(() -> orderService.create(10L, 1L, 2L, order))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── start ────────────────────────────────────────────────────────────────

    @Test
    void start_byOwner_success() {
        Order order = makeOrder(10L, 1L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));
        when(orderPersistence.save(order)).thenReturn(order);

        orderService.start(1L, 10L, false);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.IN_PROGRESS);
    }

    @Test
    void start_byAdmin_success() {
        Order order = makeOrder(10L, 1L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));
        when(orderPersistence.save(order)).thenReturn(order);

        orderService.start(1L, 99L, true);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.IN_PROGRESS);
    }

    @Test
    void start_notOwnerNotAdmin_throwsForbiddenException() {
        Order order = makeOrder(10L, 1L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.start(1L, 99L, false))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void start_notPending_throws400() {
        Order order = makeOrder(10L, 1L);
        order.start();
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.start(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("PENDING");
    }

    // ─── complete ─────────────────────────────────────────────────────────────

    @Test
    void complete_allItemsDelivered_success() {
        Order order = makeOrder(10L, 1L);
        order.start();
        order.getItems().get(0).markDelivered(new BigDecimal("100.00"));

        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));
        when(inventoryService.findByLocationId(2L)).thenReturn(List.of());
        when(orderPersistence.save(order)).thenReturn(order);

        orderService.complete(1L, 10L, false);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void complete_unrecordedDelivery_throws400() {
        Order order = makeOrder(10L, 1L);
        order.start();
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.complete(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("delivered quantity");
    }

    @Test
    void complete_restocksDestinationInventory() {
        Order order = makeOrder(10L, 1L);
        order.start();
        order.getItems().get(0).markDelivered(new BigDecimal("80.00"));

        Product product = makeProduct(1L, "HSD Diesel");
        order.getItems().get(0).assignProduct(product);

        Inventory inv = mock(Inventory.class);
        when(inv.getId()).thenReturn(5L);
        when(inv.getProduct()).thenReturn(product);

        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));
        when(inventoryService.findByLocationId(2L)).thenReturn(List.of(inv));
        when(orderPersistence.save(order)).thenReturn(order);

        orderService.complete(1L, 10L, false);

        verify(inventoryService).restock(eq(5L), eq(new BigDecimal("80.00")), contains("Order"));
    }

    @Test
    void complete_notInProgress_throws400() {
        Order order = makeOrder(10L, 1L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.complete(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("IN_PROGRESS");
    }

    // ─── fail ─────────────────────────────────────────────────────────────────

    @Test
    void fail_inProgressOrder_success() {
        Order order = makeOrder(10L, 1L);
        order.start();
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));
        when(orderPersistence.save(order)).thenReturn(order);

        orderService.fail(1L, "Customer not home", 10L, false);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(order.getFailureReason()).isEqualTo("Customer not home");
    }

    @Test
    void fail_notInProgress_throws400() {
        Order order = makeOrder(10L, 1L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.fail(1L, "reason", 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("IN_PROGRESS");
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_success() {
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(makeOrder(10L, 1L)));

        orderService.delete(1L);

        verify(orderPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(orderPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── planVehicleAssignments helpers ───────────────────────────────────────

    /** Creates a Shift with a vehicle of the given capacity — ready for fresh assignment. */
    private Shift makeShiftWithVehicle(Long shiftId, Long driverId, BigDecimal vehicleCapacity) {
        Driver driver = makeDriver(driverId, makeUser(driverId));
        Vehicle vehicle = new Vehicle("MH-" + String.format("%02d", shiftId), "Tanker", vehicleCapacity);
        ReflectionTestUtils.setField(vehicle, "id", shiftId * 100);

        Shift shift = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        ReflectionTestUtils.setField(shift, "id", shiftId);
        shift.assignDriver(driver);
        shift.assignVehicle(vehicle);
        return shift;
    }

    // ─── planVehicleAssignments — scenario 1: multi-vehicle split ─────────────

    @Test
    void planVehicleAssignments_quantityFitsOneVehicle_singleAssignment() {
        // 800L requested, vehicle capacity 1000L → one vehicle suffices
        Shift fresh = makeShiftWithVehicle(1L, 1L, new BigDecimal("1000"));

        List<VehicleAssignment> result = orderService.planVehicleAssignments(
                new BigDecimal("800"), List.of(), List.of(fresh));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).shiftId()).isEqualTo(1L);
        assertThat(result.get(0).quantity()).isEqualByComparingTo("800");
    }

    @Test
    void planVehicleAssignments_exceedsOneVehicle_splitsAcrossTwo() {
        // 1800L requested, two vehicles of 1000L each → [1000, 800]
        // Arjun Sharma drives first tanker, Rahul Gupta drives second
        Shift arjunShift = makeShiftWithVehicle(1L, 1L, new BigDecimal("1000"));
        Shift rahulShift = makeShiftWithVehicle(2L, 2L, new BigDecimal("1000"));

        List<VehicleAssignment> result = orderService.planVehicleAssignments(
                new BigDecimal("1800"), List.of(), List.of(arjunShift, rahulShift));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).shiftId()).isEqualTo(1L);
        assertThat(result.get(0).quantity()).isEqualByComparingTo("1000");
        assertThat(result.get(1).shiftId()).isEqualTo(2L);
        assertThat(result.get(1).quantity()).isEqualByComparingTo("800");
    }

    @Test
    void planVehicleAssignments_needs3Vehicles_eachCarriesItsShare() {
        // 2200L across three 1000L tankers → [1000, 1000, 200]
        Shift arjun  = makeShiftWithVehicle(1L, 1L, new BigDecimal("1000"));
        Shift rahul  = makeShiftWithVehicle(2L, 2L, new BigDecimal("1000"));
        Shift vikram = makeShiftWithVehicle(3L, 3L, new BigDecimal("1000"));

        List<VehicleAssignment> result = orderService.planVehicleAssignments(
                new BigDecimal("2200"), List.of(), List.of(arjun, rahul, vikram));

        assertThat(result).hasSize(3);
        assertThat(result.get(0).quantity()).isEqualByComparingTo("1000");
        assertThat(result.get(1).quantity()).isEqualByComparingTo("1000");
        assertThat(result.get(2).quantity()).isEqualByComparingTo("200");
    }

    @Test
    void planVehicleAssignments_insufficientVehicles_throws400() {
        // Only 1000L of vehicle capacity available, but 2000L ordered
        Shift arjun = makeShiftWithVehicle(1L, 1L, new BigDecimal("1000"));

        assertThatThrownBy(() -> orderService.planVehicleAssignments(
                new BigDecimal("2000"), List.of(), List.of(arjun)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Insufficient vehicles");
    }

    // ─── planVehicleAssignments — scenario 2: co-loading optimisation ─────────

    @Test
    void planVehicleAssignments_coLoadFillsVehicle_noFreshVehicleNeeded() {
        // driver1 already delivering petrol Mumbai→Nashik; vehicle capacity 1000L,
        // 500L already loaded → 500L remaining.
        // New order2: 300L petrol Mumbai→Nashik → fits entirely in driver1's vehicle.
        CoLoadOpportunity driver1Vehicle = new CoLoadOpportunity(10L, new BigDecimal("500"));

        List<VehicleAssignment> result = orderService.planVehicleAssignments(
                new BigDecimal("300"), List.of(driver1Vehicle), List.of());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).shiftId()).isEqualTo(10L);
        assertThat(result.get(0).quantity()).isEqualByComparingTo("300");
    }

    @Test
    void planVehicleAssignments_coLoadMaximisesUtilisation_remainderGoesToFreshVehicle() {
        // driver1: 500L remaining on in-flight vehicle (capacity 1000, already has 500L).
        // New order2: 1100L → fill driver1's vehicle to capacity (500L) first,
        // then assign the remaining 600L to a fresh vehicle.
        CoLoadOpportunity driver1Vehicle = new CoLoadOpportunity(10L, new BigDecimal("500"));
        Shift freshShift = makeShiftWithVehicle(20L, 2L, new BigDecimal("1000"));

        List<VehicleAssignment> result = orderService.planVehicleAssignments(
                new BigDecimal("1100"), List.of(driver1Vehicle), List.of(freshShift));

        assertThat(result).hasSize(2);
        // co-load vehicle gets filled to its limit first
        assertThat(result.get(0).shiftId()).isEqualTo(10L);
        assertThat(result.get(0).quantity()).isEqualByComparingTo("500");
        // remainder flows to the fresh vehicle
        assertThat(result.get(1).shiftId()).isEqualTo(20L);
        assertThat(result.get(1).quantity()).isEqualByComparingTo("600");
    }
}
