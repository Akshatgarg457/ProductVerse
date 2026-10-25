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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryReservationServiceTest {

    @Mock
    private StockReservationRepository reservationRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @Mock
    private InventoryProperties inventoryProperties;

    @InjectMocks
    private InventoryReservationService reservationService;

    private Order order;
    private Product product;
    private ProductVariant variant;
    private CartItem cartItem;

    @BeforeEach
    void setUp() {
        order = new Order();
        order.setId(100L);

        product = new Product();
        product.setId(1L);
        product.setName("T-Shirt");

        variant = new ProductVariant();
        variant.setId(11L);
        variant.setProduct(product);
        variant.setColor("Black");
        variant.setSize("L");
        variant.setPrice(new BigDecimal("29.99"));
        variant.setStock(10);

        cartItem = new CartItem();
        cartItem.setId(50L);
        cartItem.setProduct(product);
        cartItem.setVariant(variant);
        cartItem.setQuantity(3);
    }

    @Test
    void reserveForOrderCreatesActiveReservationWhenStockIsAvailable() {
        when(inventoryProperties.getReservationTimeoutMinutes()).thenReturn(15);
        when(productVariantRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(variant));
        when(reservationRepository.findByVariantIdAndStatus(11L, ReservationStatus.ACTIVE)).thenReturn(List.of());

        reservationService.reserveForOrder(order, List.of(cartItem));

        ArgumentCaptor<StockReservation> captor = ArgumentCaptor.forClass(StockReservation.class);
        verify(reservationRepository).save(captor.capture());

        StockReservation saved = captor.getValue();
        assertEquals(order, saved.getOrder());
        assertEquals(variant, saved.getVariant());
        assertEquals(3, saved.getQuantity());
        assertEquals(ReservationStatus.ACTIVE, saved.getStatus());
        assertNotNull(saved.getExpiresAt());
    }

    @Test
    void reserveForOrderRejectsWhenAvailableStockIsInsufficientDueToActiveReservations() {
        StockReservation existingActive = new StockReservation();
        existingActive.setId(1L);
        existingActive.setQuantity(8);
        existingActive.setStatus(ReservationStatus.ACTIVE);

        when(productVariantRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(variant));
        when(reservationRepository.findByVariantIdAndStatus(11L, ReservationStatus.ACTIVE)).thenReturn(List.of(existingActive));

        // Available is 10 - 8 = 2. Requested is 3.
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.reserveForOrder(order, List.of(cartItem)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void consumeReservationsDeductsPhysicalStockAndSetsConsumedStatus() {
        StockReservation reservation = new StockReservation();
        reservation.setId(201L);
        reservation.setOrder(order);
        reservation.setVariant(variant);
        reservation.setQuantity(3);
        reservation.setStatus(ReservationStatus.ACTIVE);

        when(reservationRepository.findByOrderIdForUpdate(100L)).thenReturn(List.of(reservation));
        when(productVariantRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(variant));

        reservationService.consumeReservations(order);

        assertEquals(7, variant.getStock());
        assertEquals(ReservationStatus.CONSUMED, reservation.getStatus());
        verify(productVariantRepository).save(variant);
        verify(reservationRepository).save(reservation);
    }

    @Test
    void consumeReservationsSkipsNonActiveReservations() {
        StockReservation reservation = new StockReservation();
        reservation.setId(201L);
        reservation.setOrder(order);
        reservation.setVariant(variant);
        reservation.setQuantity(3);
        reservation.setStatus(ReservationStatus.CONSUMED);

        when(reservationRepository.findByOrderIdForUpdate(100L)).thenReturn(List.of(reservation));

        reservationService.consumeReservations(order);

        verify(productVariantRepository, never()).save(any());
        assertEquals(10, variant.getStock());
    }

    @Test
    void releaseReservationsSetsActiveReservationsToReleased() {
        StockReservation reservation = new StockReservation();
        reservation.setId(201L);
        reservation.setOrder(order);
        reservation.setVariant(variant);
        reservation.setQuantity(3);
        reservation.setStatus(ReservationStatus.ACTIVE);

        when(reservationRepository.findByOrderIdForUpdate(100L)).thenReturn(List.of(reservation));

        reservationService.releaseReservations(order);

        assertEquals(ReservationStatus.RELEASED, reservation.getStatus());
        verify(reservationRepository).save(reservation);
    }

    @Test
    void expireStaleReservationsMarksExpiredStatus() {
        StockReservation reservation = new StockReservation();
        reservation.setId(301L);
        reservation.setOrder(order);
        reservation.setStatus(ReservationStatus.ACTIVE);

        when(reservationRepository.findIdsByStatusAndExpiresAtBefore(eq(ReservationStatus.ACTIVE), any(LocalDateTime.class)))
                .thenReturn(List.of(301L));
        when(reservationRepository.findByIdForUpdate(301L)).thenReturn(Optional.of(reservation));

        reservationService.expireStaleReservations();

        assertEquals(ReservationStatus.EXPIRED, reservation.getStatus());
        verify(reservationRepository).save(reservation);
    }
}
