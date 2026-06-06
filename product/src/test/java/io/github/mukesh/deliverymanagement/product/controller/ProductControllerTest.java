package io.github.mukesh.deliverymanagement.product.controller;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import io.github.mukesh.deliverymanagement.product.models.Product;
import io.github.mukesh.deliverymanagement.product.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock private ProductService productService;
    @InjectMocks private ProductController controller;

    private Product makeProduct() { return new Product("Diesel", "fuel"); }

    private HttpServletRequest adminReq() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("ADMIN");
        return req;
    }

    private HttpServletRequest driverReq() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getAttribute("currentUserRole")).thenReturn("DRIVER");
        return req;
    }

    @Test
    void findAll_returns200() {
        when(productService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        when(productService.findById(1L)).thenReturn(makeProduct());
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_asAdmin_returns201() {
        Product p = makeProduct();
        when(productService.create(p)).thenReturn(p);
        assertThat(controller.create(adminReq(), p).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.create(driverReq(), makeProduct()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void update_asAdmin_returns200() {
        Product p = makeProduct();
        when(productService.update(1L, p)).thenReturn(p);
        var resp = controller.update(adminReq(), 1L, p);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Product updated");
    }

    @Test
    void update_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.update(driverReq(), 1L, makeProduct()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void delete_asAdmin_returns200() {
        doNothing().when(productService).delete(1L);
        var resp = controller.delete(adminReq(), 1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        verify(productService).delete(1L);
    }

    @Test
    void delete_asDriver_throwsForbidden() {
        assertThatThrownBy(() -> controller.delete(driverReq(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
