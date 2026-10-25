package com.custommarket.backend.repository;

import com.custommarket.backend.model.Payment;
import com.custommarket.backend.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByOrderId(Long orderId);
    Optional<Payment> findByTransactionId(String transactionId);
    boolean existsByOrderId(Long orderId);

    @Query("select p from Payment p where p.order.user.id = :userId order by p.createdAt desc")
    List<Payment> findByOrderUserId(@Param("userId") Long userId);

    @Query("select sum(p.amount) from Payment p where p.status = :status")
    BigDecimal sumAmountByStatus(@Param("status") PaymentStatus status);
}
