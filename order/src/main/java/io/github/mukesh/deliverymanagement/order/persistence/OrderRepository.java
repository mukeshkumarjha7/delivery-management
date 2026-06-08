package io.github.mukesh.deliverymanagement.order.persistence;

import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query(value = """
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.sourceLocation
            LEFT JOIN FETCH o.destinationLocation
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.product
            """,
           countQuery = "SELECT COUNT(DISTINCT o) FROM Order o")
    Page<Order> findAllWithDetails(Pageable pageable);

    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.sourceLocation
            LEFT JOIN FETCH o.destinationLocation
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.product
            WHERE o.id = :id
            """)
    Optional<Order> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.sourceLocation
            LEFT JOIN FETCH o.destinationLocation
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.product
            WHERE o.status = :status
            """)
    List<Order> findByStatusWithDetails(@Param("status") OrderStatus status);

    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.sourceLocation
            LEFT JOIN FETCH o.destinationLocation
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.product
            WHERE o.requestedDate = :date
            """)
    List<Order> findByRequestedDateWithDetails(@Param("date") LocalDate date);

    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.sourceLocation
            LEFT JOIN FETCH o.destinationLocation
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.product
            WHERE o.shift.driverId = :driverId
            """)
    List<Order> findByDriverIdWithDetails(@Param("driverId") Long driverId);

    List<Order> findByShiftId(Long shiftId);

    List<Order> findByShiftIdIn(List<Long> shiftIds);

    boolean existsByShift_DriverIdAndStatus(Long driverId, OrderStatus status);
}
