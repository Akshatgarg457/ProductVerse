package com.custommarket.backend.service;

import com.custommarket.backend.config.InventoryProperties;
import com.custommarket.backend.model.CartItem;
import com.custommarket.backend.model.Order;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.ProductVariant;
import com.custommarket.backend.model.ReservationStatus;
import com.custommarket.backend.model.StockReservation;
import com.custommarket.backend.repository.ProductVariantRepository;
import com.custommarket.backend.repository.StockReservationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InventoryReservationService {

    private static final Logger log = LoggerFactory.getLogger(InventoryReservationService.class);

    private final StockReservationRepository reservationRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryProperties inventoryProperties;

    private String describe(Product product, ProductVariant variant) {
        String name = product != null ? product.getName() : "item";
        List<String> options = new ArrayList<>();
        if (variant.getColor() != null && !variant.getColor().isBlank()) {
            options.add(variant.getColor());
        }
        if (variant.getSize() != null && !variant.getSize().isBlank()) {
            options.add(variant.getSize());
        }
        return options.isEmpty() ? name : name + " (" + String.join(" · ", options) + ")";
    }

    // Reservation lifecycle methods
    @Transactional
    public void reserveForOrder(Order order, List<CartItem> cartItems) {
        // Collect variant IDs and lock rows in a deterministic order.
        Set<Long> variantIds = new HashSet<>();
        for (CartItem ci : cartItems) {
            if (ci.getVariant() != null) {
                variantIds.add(ci.getVariant().getId());
            }
        }
        List<Long> sortedVariantIds = new ArrayList<>(variantIds);
        sortedVariantIds.sort(Long::compare);

        // Load and lock each variant row.
        Map<Long, ProductVariant> lockedVariants = new HashMap<>();
        for (Long vid : sortedVariantIds) {
            ProductVariant variant = productVariantRepository.findByIdForUpdate(vid)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Variant not found"));
            lockedVariants.put(vid, variant);
        }

        // Verify stock availability for each cart line.
        for (CartItem ci : cartItems) {
            ProductVariant variant = ci.getVariant();
            if (variant == null) {
                continue;
            }
            int quantity = ci.getQuantity();
            List<StockReservation> active = reservationRepository.findByVariantIdAndStatus(variant.getId(), ReservationStatus.ACTIVE);
            int reservedQty = active.stream().mapToInt(StockReservation::getQuantity).sum();
            int available = variant.getStock() - reservedQty;
            if (quantity > available) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Insufficient stock for variant " + variant.getId() + " (" + available + " available)");
            }
        }

        // All checks passed – create reservations.
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(inventoryProperties.getReservationTimeoutMinutes());
        for (CartItem ci : cartItems) {
            ProductVariant variant = ci.getVariant();
            if (variant == null) {
                continue;
            }
            StockReservation reservation = new StockReservation();
            reservation.setOrder(order);
            reservation.setVariant(variant);
            reservation.setQuantity(ci.getQuantity());
            reservation.setStatus(ReservationStatus.ACTIVE);
            reservation.setExpiresAt(expiresAt);
            reservationRepository.save(reservation);
        }
    }

    @Transactional
    public void consumeReservations(Order order) {
        List<StockReservation> reservations = reservationRepository.findByOrderIdForUpdate(order.getId());
        for (StockReservation r : reservations) {
            if (r.getStatus() != ReservationStatus.ACTIVE) {
                continue;
            }
            ProductVariant variant = productVariantRepository.findByIdForUpdate(r.getVariant().getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Variant not found"));
            int newStock = variant.getStock() - r.getQuantity();
            if (newStock < 0) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Invariant violation: negative stock after consumption");
            }
            variant.setStock(newStock);
            productVariantRepository.save(variant);
            r.setStatus(ReservationStatus.CONSUMED);
            reservationRepository.save(r);
        }
    }

    @Transactional
    public void releaseReservations(Order order) {
        List<StockReservation> reservations = reservationRepository.findByOrderIdForUpdate(order.getId());
        for (StockReservation r : reservations) {
            if (r.getStatus() == ReservationStatus.ACTIVE) {
                r.setStatus(ReservationStatus.RELEASED);
                reservationRepository.save(r);
            }
        }
    }

    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void expireStaleReservations() {
        LocalDateTime cutoff = LocalDateTime.now();
        List<Long> ids = reservationRepository.findIdsByStatusAndExpiresAtBefore(ReservationStatus.ACTIVE, cutoff);
        for (Long id : ids) {
            StockReservation r = reservationRepository.findByIdForUpdate(id).orElse(null);
            if (r != null && r.getStatus() == ReservationStatus.ACTIVE) {
                r.setStatus(ReservationStatus.EXPIRED);
                reservationRepository.save(r);
                log.info("Expired reservation id {} for order {}", r.getId(), r.getOrder().getId());
            }
        }
    }
}
