package io.github.mukesh.deliverymanagement.order.service;

import io.github.mukesh.deliverymanagement.allocation.service.AllocationService;
import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.order.dto.OrderCreateDto;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderItem;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
import io.github.mukesh.deliverymanagement.order.persistence.OrderPersistence;
import io.github.mukesh.deliverymanagement.product.models.Product;
import io.github.mukesh.deliverymanagement.product.service.ProductService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.user.models.User;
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
    @Mock private AllocationService allocationService;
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

    /** Creates a PENDING order with source (id=1) and destination (id=2). */
    private Order makeOrder(Long orderId) {
        Location source = makeLocation(1L, "Delhi-Hub");
        Location dest   = makeLocation(2L, "Mumbai-Hub");
        OrderItem item  = new OrderItem(1L, new BigDecimal("100.00"));
        Order order = new Order(source, dest, LocalDate.now(),
                LocalTime.of(8, 0), LocalTime.of(16, 0), List.of(item));
        ReflectionTestUtils.setField(order, "id", orderId);
        return order;
    }

    /** Creates a DISPATCHED order (owner is the driver of makeShiftForUser(shiftUserId)). */
    private Order makeDispatchedOrder(Long orderId, Long shiftUserId) {
        Order order = makeOrder(orderId);
        order.markDispatched(makeShiftForUser(shiftUserId));
        return order;
    }

    private List<Order> all15Orders() {
        return java.util.stream.LongStream.rangeClosed(1, 15)
                .mapToObj(this::makeOrder)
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
        Order order = makeOrder(1L);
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
        when(orderPersistence.findByShiftIds(List.of(shift.getId()))).thenReturn(List.of());

        var schedule = orderService.getDriverSchedule(1L);

        assertThat(schedule).hasSize(1);
    }

    // ─── create ───────────────────────────────────────────────────────────────

    @Test
    void create_success() {
        Location source = makeLocation(1L, "Delhi-Hub");
        Location dest   = makeLocation(2L, "Mumbai-Hub");
        Product product = makeProduct(1L, "HSD Diesel");

        OrderCreateDto dto = new OrderCreateDto(
                "Delhi-Hub", "Mumbai-Hub", LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0),
                List.of(new OrderCreateDto.ItemDto(1L, new BigDecimal("100.00"))));

        when(locationService.findByName("Delhi-Hub")).thenReturn(source);
        when(locationService.findByName("Mumbai-Hub")).thenReturn(dest);
        when(productService.findById(1L)).thenReturn(product);
        when(orderPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.create(dto);

        assertThat(result.getSourceLocation()).isEqualTo(source);
        assertThat(result.getDestinationLocation()).isEqualTo(dest);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(productService).findById(1L);
    }

    @Test
    void create_multipleProductsInOneOrder_allResolved() {
        Location source = makeLocation(1L, "Delhi-Hub");
        Location dest   = makeLocation(2L, "Pune-Hub");
        Product diesel  = makeProduct(1L, "HSD Diesel");
        Product petrol  = makeProduct(2L, "MS Petrol");

        OrderCreateDto dto = new OrderCreateDto(
                "Delhi-Hub", "Pune-Hub", LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0),
                List.of(
                        new OrderCreateDto.ItemDto(1L, new BigDecimal("100.00")),
                        new OrderCreateDto.ItemDto(2L, new BigDecimal("150.00"))));

        when(locationService.findByName("Delhi-Hub")).thenReturn(source);
        when(locationService.findByName("Pune-Hub")).thenReturn(dest);
        when(productService.findById(1L)).thenReturn(diesel);
        when(productService.findById(2L)).thenReturn(petrol);
        when(orderPersistence.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.create(dto);

        assertThat(result.getItems()).hasSize(2);
        verify(productService).findById(1L);
        verify(productService).findById(2L);
    }

    @Test
    void create_locationNotFound_throwsResourceNotFoundException() {
        OrderCreateDto dto = new OrderCreateDto(
                "Unknown-Hub", "Mumbai-Hub", LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0),
                List.of(new OrderCreateDto.ItemDto(99L, new BigDecimal("100.00"))));

        when(locationService.findByName("Unknown-Hub"))
                .thenThrow(new ResourceNotFoundException("Location 'Unknown-Hub'"));

        assertThatThrownBy(() -> orderService.create(dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── start ────────────────────────────────────────────────────────────────

    @Test
    void start_byOwner_success() {
        Order order = makeDispatchedOrder(1L, 10L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));
        when(orderPersistence.save(order)).thenReturn(order);

        orderService.start(1L, 10L, false);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.IN_PROGRESS);
    }

    @Test
    void start_byAdmin_success() {
        Order order = makeDispatchedOrder(1L, 10L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));
        when(orderPersistence.save(order)).thenReturn(order);

        orderService.start(1L, 99L, true);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.IN_PROGRESS);
    }

    @Test
    void start_notOwnerNotAdmin_throwsForbiddenException() {
        Order order = makeDispatchedOrder(1L, 10L);
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.start(1L, 99L, false))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void start_notDispatched_throws400() {
        Order order = makeOrder(1L);  // PENDING, not DISPATCHED
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.start(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("DISPATCHED");
    }

    // ─── complete ─────────────────────────────────────────────────────────────

    @Test
    void complete_allItemsDelivered_success() {
        Order order = makeDispatchedOrder(1L, 10L);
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
        Order order = makeDispatchedOrder(1L, 10L);
        order.start();
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.complete(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("delivered quantity");
    }

    @Test
    void complete_restocksDestinationInventory() {
        Order order = makeDispatchedOrder(1L, 10L);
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
        Order order = makeDispatchedOrder(1L, 10L);  // DISPATCHED, not IN_PROGRESS
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.complete(1L, 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("IN_PROGRESS");
    }

    // ─── fail ─────────────────────────────────────────────────────────────────

    @Test
    void fail_inProgressOrder_success() {
        Order order = makeDispatchedOrder(1L, 10L);
        order.start();
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));
        when(orderPersistence.save(order)).thenReturn(order);

        orderService.fail(1L, "Customer not home", 10L, false);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(order.getFailureReason()).isEqualTo("Customer not home");
        verify(allocationService).returnAllByShiftId(order.getShift().getId());
    }

    @Test
    void fail_notInProgress_throws400() {
        Order order = makeDispatchedOrder(1L, 10L);  // DISPATCHED, not IN_PROGRESS
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.fail(1L, "reason", 10L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("IN_PROGRESS");
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_success() {
        when(orderPersistence.findById(1L)).thenReturn(Optional.of(makeOrder(1L)));

        orderService.delete(1L);

        verify(orderPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(orderPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

}
