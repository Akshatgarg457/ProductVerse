package com.custommarket.backend.repository;

import com.custommarket.backend.model.ReservationStatus;
import com.custommarket.backend.model.StockReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {

    // Find active reservations for a variant to compute available stock
    List<StockReservation> findByVariantIdAndStatus(Long variantId, ReservationStatus status);


    Optional<StockReservation> findByOrderIdAndVariantId(Long orderId, Long variantId);

    // Ordered by variant id so every caller acquires variant row locks in the same sequence
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from StockReservation r where r.order.id = :orderId order by r.variant.id")
    List<StockReservation> findByOrderIdForUpdate(@Param("orderId") Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from StockReservation r where r.id = :id")
    Optional<StockReservation> findByIdForUpdate(@Param("id") Long id);

    @Query("select r.id from StockReservation r where r.status = :status and r.expiresAt < :cutoff")
    List<Long> findIdsByStatusAndExpiresAtBefore(
            @Param("status") ReservationStatus status,
            @Param("cutoff") LocalDateTime cutoff);
}
