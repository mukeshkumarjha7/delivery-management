package io.github.mukesh.deliverymanagement.consignment.persistence;

import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.persistence.route.RoutePersistenceImpl;
import io.github.mukesh.deliverymanagement.consignment.persistence.route.RouteRepository;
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
class RoutePersistenceImplTest {

    @Mock private RouteRepository routeRepository;
    @InjectMocks private RoutePersistenceImpl impl;

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.<Route>of());
        when(routeRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        Route r = mock(Route.class);
        when(routeRepository.findById(1L)).thenReturn(Optional.of(r));
        assertThat(impl.findById(1L)).contains(r);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(routeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void save_delegatesToRepository() {
        Route r = mock(Route.class);
        when(routeRepository.save(r)).thenReturn(r);
        assertThat(impl.save(r)).isEqualTo(r);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(routeRepository).deleteById(1L);
    }
}
