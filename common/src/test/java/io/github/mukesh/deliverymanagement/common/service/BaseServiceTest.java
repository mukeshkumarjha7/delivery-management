package io.github.mukesh.deliverymanagement.common.service;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BaseServiceTest {

    private static class ConcreteService extends BaseService {
        void check(Long assigned, Long current, boolean isAdmin) {
            assertOwnerOrAdmin(assigned, current, isAdmin);
        }
    }

    private final ConcreteService service = new ConcreteService();

    @Test
    void admin_alwaysPasses() {
        assertDoesNotThrow(() -> service.check(1L, 99L, true));
    }

    @Test
    void owner_passes() {
        assertDoesNotThrow(() -> service.check(5L, 5L, false));
    }

    @Test
    void nonOwnerNonAdmin_throwsForbiddenException() {
        assertThrows(ForbiddenException.class, () -> service.check(1L, 2L, false));
    }

    @Test
    void adminOwner_passes() {
        assertDoesNotThrow(() -> service.check(3L, 3L, true));
    }
}
