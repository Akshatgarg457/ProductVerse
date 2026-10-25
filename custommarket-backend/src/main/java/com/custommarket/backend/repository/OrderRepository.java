package com.custommarket.backend.repository;

import com.custommarket.backend.model.Order;
import com.custommarket.backend.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserId(Long userId);
    Optional<Order> findByIdAndUserId(Long id, Long userId);
    List<Order> findByStatus(OrderStatus status);
    List<Order> findTop5ByOrderByCreatedAtDesc();

    @Query("select o.status as status, count(o) as count from Order o group by o.status")
    List<OrderStatusCount> countOrdersByStatus();

    interface OrderStatusCount {
        OrderStatus getStatus();

        long getCount();
    }
}
