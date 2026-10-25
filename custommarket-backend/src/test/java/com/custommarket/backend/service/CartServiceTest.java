package com.custommarket.backend.service;

import com.custommarket.backend.dto.CartItemRequest;
import com.custommarket.backend.dto.CartItemResponse;
import com.custommarket.backend.dto.CartItemUpdateRequest;
import com.custommarket.backend.dto.CartResponse;
import com.custommarket.backend.model.Cart;
import com.custommarket.backend.model.CartItem;
import com.custommarket.backend.model.Design;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.ProductVariant;
import com.custommarket.backend.model.Role;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.CartItemRepository;
import com.custommarket.backend.repository.CartRepository;
import com.custommarket.backend.repository.DesignRepository;
import com.custommarket.backend.repository.ProductVariantRepository;
import com.custommarket.backend.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @Mock
    private DesignRepository designRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CartService cartService;

    private User user;
    private Cart cart;
    private Product product;
    private ProductVariant variant;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(7L);
        user.setUsername("john");
        user.setRole(Role.USER);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john", null, List.of()));
        lenient().when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        cart = new Cart();
        cart.setId(100L);
        cart.setUser(user);

        product = new Product();
        product.setId(1L);
        product.setName("T-Shirt");
        product.setActive(true);

        variant = new ProductVariant();
        variant.setId(11L);
        variant.setProduct(product);
        variant.setPrice(new BigDecimal("49.99"));
        variant.setStock(10);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private CartItem item(Long id, Product itemProduct, int quantity, String price) {
        CartItem cartItem = new CartItem();
        cartItem.setId(id);
        cartItem.setCart(cart);
        cartItem.setProduct(itemProduct);
        cartItem.setVariant(variant);
        cartItem.setQuantity(quantity);
        cartItem.setPrice(new BigDecimal(price));
        return cartItem;
    }

    @Test
    void getCartCreatesCartForNewUser() {
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(cartItemRepository.findByCartId(100L)).thenReturn(List.of());

        CartResponse response = cartService.getCart();

        assertEquals(100L, response.getId());
        assertEquals(7L, response.getUserId());
        assertNotNull(response.getItems());
        assertEquals(0, response.getItems().size());
        assertEquals(0, response.getTotalPrice().compareTo(BigDecimal.ZERO));
        verify(cartRepository).save(any(Cart.class));
    }

    @Test
    void getCartReturnsExistingCartWithItemsAndTotals() {
        Product secondProduct = new Product();
        secondProduct.setId(2L);
        secondProduct.setName("Mug");

        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(100L)).thenReturn(List.of(
                item(55L, product, 2, "49.99"),
                item(56L, secondProduct, 1, "19.99")
        ));

        CartResponse response = cartService.getCart();

        assertEquals(2, response.getItems().size());
        assertEquals(0, response.getItems().get(0).getSubtotal().compareTo(new BigDecimal("99.98")));
        assertEquals(0, response.getItems().get(1).getSubtotal().compareTo(new BigDecimal("19.99")));
        assertEquals(0, response.getTotalPrice().compareTo(new BigDecimal("119.97")));
    }

    @Test
    void addItemCreatesCartItemWithVariantPriceFromDatabase() {
        CartItemRequest request = new CartItemRequest(11L, 2, null);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignIsNull(100L, 11L)).thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CartItemResponse response = cartService.addItem(request);

        assertEquals(1L, response.getProductId());
        assertEquals("T-Shirt", response.getProductName());
        assertEquals(2, response.getQuantity());
        assertEquals(0, response.getPrice().compareTo(new BigDecimal("49.99")));
        assertEquals(0, response.getSubtotal().compareTo(new BigDecimal("99.98")));

        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    void addItemMergesQuantityForDuplicateProductEntry() {
        CartItem existing = item(55L, product, 2, "39.99");
        CartItemRequest request = new CartItemRequest(11L, 3, null);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignIsNull(100L, 11L)).thenReturn(Optional.of(existing));
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CartItemResponse response = cartService.addItem(request);

        assertEquals(55L, response.getId());
        assertEquals(5, response.getQuantity());
        assertEquals(0, response.getPrice().compareTo(new BigDecimal("49.99")));
        assertEquals(0, response.getSubtotal().compareTo(new BigDecimal("249.95")));
    }

    @Test
    void addItemRejectsMissingVariant() {
        CartItemRequest request = new CartItemRequest(999L, 1, null);
        when(productVariantRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void addItemRejectsInactiveProduct() {
        product.setActive(false);
        CartItemRequest request = new CartItemRequest(11L, 1, null);
        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Product is not active", exception.getReason());
        verify(cartItemRepository, never()).save(any());
    }

    private Design design(Long id, User owner, DesignVisibility visibility) {
        Design attached = new Design();
        attached.setId(id);
        attached.setName("My design");
        attached.setUser(owner);
        attached.setProduct(product);
        attached.setVisibility(visibility);
        return attached;
    }

    @Test
    void addItemAttachesOwnedDesignToCartItem() {
        Design owned = design(31L, user, DesignVisibility.PRIVATE);
        CartItemRequest request = new CartItemRequest(11L, 2, 31L);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(designRepository.findById(31L)).thenReturn(Optional.of(owned));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignId(100L, 11L, 31L)).thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CartItemResponse response = cartService.addItem(request);

        assertEquals(31L, response.getDesignId());
        assertEquals(2, response.getQuantity());
        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    void addItemMergesQuantityForSameDesignEntry() {
        Design owned = design(31L, user, DesignVisibility.PRIVATE);
        CartItem existing = item(55L, product, 2, "39.99");
        existing.setDesign(owned);
        CartItemRequest request = new CartItemRequest(11L, 3, 31L);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(designRepository.findById(31L)).thenReturn(Optional.of(owned));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignId(100L, 11L, 31L)).thenReturn(Optional.of(existing));
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CartItemResponse response = cartService.addItem(request);

        assertEquals(55L, response.getId());
        assertEquals(5, response.getQuantity());
        assertEquals(0, response.getPrice().compareTo(new BigDecimal("49.99")));
    }

    @Test
    void addItemAcceptsCommunityDesignFromAnotherUser() {
        User otherUser = new User();
        otherUser.setId(8L);
        otherUser.setUsername("alice");
        Design community = design(32L, otherUser, DesignVisibility.COMMUNITY);
        CartItemRequest request = new CartItemRequest(11L, 1, 32L);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(designRepository.findById(32L)).thenReturn(Optional.of(community));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignId(100L, 11L, 32L)).thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CartItemResponse response = cartService.addItem(request);

        assertEquals(32L, response.getDesignId());
    }

    @Test
    void addItemRejectsMissingDesign() {
        CartItemRequest request = new CartItemRequest(11L, 1, 999L);
        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(designRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Design not found", exception.getReason());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void addItemRejectsAnotherUsersPrivateDesign() {
        User otherUser = new User();
        otherUser.setId(8L);
        otherUser.setUsername("alice");
        CartItemRequest request = new CartItemRequest(11L, 1, 33L);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(designRepository.findById(33L)).thenReturn(Optional.of(design(33L, otherUser, DesignVisibility.PRIVATE)));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void addItemRejectsDesignForDifferentProduct() {
        Product otherProduct = new Product();
        otherProduct.setId(2L);
        otherProduct.setName("Mug");
        otherProduct.setActive(true);

        Design foreign = design(34L, user, DesignVisibility.PRIVATE);
        foreign.setProduct(otherProduct);
        CartItemRequest request = new CartItemRequest(11L, 1, 34L);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(designRepository.findById(34L)).thenReturn(Optional.of(foreign));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Design does not belong to this product", exception.getReason());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void addItemRejectsQuantityAboveVariantStock() {
        CartItemRequest request = new CartItemRequest(11L, 11, null);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignIsNull(100L, 11L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Insufficient stock: only 10 available for this variant", exception.getReason());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void addItemAllowsQuantityEqualToVariantStock() {
        CartItemRequest request = new CartItemRequest(11L, 10, null);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignIsNull(100L, 11L)).thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CartItemResponse response = cartService.addItem(request);

        assertEquals(10, response.getQuantity());
        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    void addItemRejectsMergedQuantityAboveVariantStock() {
        CartItem existing = item(55L, product, 8, "49.99");
        CartItemRequest request = new CartItemRequest(11L, 3, null);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignIsNull(100L, 11L)).thenReturn(Optional.of(existing));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(8, existing.getQuantity());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void addItemRejectsWhenVariantOutOfStock() {
        variant.setStock(0);
        CartItemRequest request = new CartItemRequest(11L, 1, null);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignIsNull(100L, 11L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Insufficient stock: only 0 available for this variant", exception.getReason());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void addItemRejectsMergedQuantityAboveStockForDesignEntry() {
        Design owned = design(31L, user, DesignVisibility.PRIVATE);
        CartItem existing = item(55L, product, 8, "39.99");
        existing.setDesign(owned);
        CartItemRequest request = new CartItemRequest(11L, 3, 31L);

        when(productVariantRepository.findById(11L)).thenReturn(Optional.of(variant));
        when(designRepository.findById(31L)).thenReturn(Optional.of(owned));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantIdAndDesignId(100L, 11L, 31L)).thenReturn(Optional.of(existing));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void updateItemChangesQuantity() {
        CartItem existing = item(55L, product, 2, "49.99");
        when(cartItemRepository.findById(55L)).thenReturn(Optional.of(existing));
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CartItemResponse response = cartService.updateItem(55L, new CartItemUpdateRequest(4));

        assertEquals(4, response.getQuantity());
        assertEquals(0, response.getSubtotal().compareTo(new BigDecimal("199.96")));
        verify(cartItemRepository).save(existing);
    }

    @Test
    void updateItemRejectsMissingItem() {
        when(cartItemRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.updateItem(999L, new CartItemUpdateRequest(1)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updateItemRejectsItemInAnotherUsersCart() {
        User otherUser = new User();
        otherUser.setId(8L);
        otherUser.setUsername("alice");

        Cart otherCart = new Cart();
        otherCart.setId(200L);
        otherCart.setUser(otherUser);

        CartItem foreignItem = item(77L, product, 1, "49.99");
        foreignItem.setCart(otherCart);

        when(cartItemRepository.findById(77L)).thenReturn(Optional.of(foreignItem));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.updateItem(77L, new CartItemUpdateRequest(1)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void removeItemDeletesOwnedItem() {
        CartItem existing = item(55L, product, 2, "49.99");
        when(cartItemRepository.findById(55L)).thenReturn(Optional.of(existing));

        cartService.removeItem(55L);

        verify(cartItemRepository).delete(existing);
    }

    @Test
    void removeItemRejectsMissingItem() {
        when(cartItemRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.removeItem(999L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void removeItemRejectsItemInAnotherUsersCart() {
        User otherUser = new User();
        otherUser.setId(8L);
        otherUser.setUsername("alice");

        Cart otherCart = new Cart();
        otherCart.setId(200L);
        otherCart.setUser(otherUser);

        CartItem foreignItem = item(77L, product, 1, "49.99");
        foreignItem.setCart(otherCart);

        when(cartItemRepository.findById(77L)).thenReturn(Optional.of(foreignItem));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.removeItem(77L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(cartItemRepository, never()).delete(any());
    }

    @Test
    void clearCartDeletesAllItems() {
        List<CartItem> items = List.of(
                item(55L, product, 2, "49.99"),
                item(56L, product, 1, "19.99")
        );
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(100L)).thenReturn(items);

        cartService.clearCart();

        verify(cartItemRepository).deleteAll(items);
    }

    @Test
    void clearCartWithNoItemsSucceeds() {
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(100L)).thenReturn(List.of());

        cartService.clearCart();

        verify(cartItemRepository).deleteAll(List.of());
    }
}
