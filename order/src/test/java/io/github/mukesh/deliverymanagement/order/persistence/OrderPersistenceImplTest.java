package io.github.mukesh.deliverymanagement.order.persistence;

import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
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
class OrderPersistenceImplTest {

    @Mock private OrderRepository orderRepository;
    @InjectMocks private OrderPersistenceImpl impl;

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.<Order>of());
        when(orderRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        Order o = mock(Order.class);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(o));
        assertThat(impl.findById(1L)).contains(o);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void findByShiftId_delegatesToRepository() {
        when(orderRepository.findByShiftId(10L)).thenReturn(List.of());
        assertThat(impl.findByShiftId(10L)).isEmpty();
    }

    @Test
    void findByDriverId_delegatesToRepository() {
        when(orderRepository.findByShift_DriverId(1L)).thenReturn(List.of());
        assertThat(impl.findByDriverId(1L)).isEmpty();
    }

    @Test
    void findByStatus_delegatesToRepository() {
        when(orderRepository.findByStatus(OrderStatus.PENDING)).thenReturn(List.of());
        assertThat(impl.findByStatus(OrderStatus.PENDING)).isEmpty();
    }

    @Test
    void save_delegatesToRepository() {
        Order o = mock(Order.class);
        when(orderRepository.save(o)).thenReturn(o);
        assertThat(impl.save(o)).isEqualTo(o);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(orderRepository).deleteById(1L);
    }
}
