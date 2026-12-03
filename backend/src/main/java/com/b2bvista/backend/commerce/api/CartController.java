package com.b2bvista.backend.commerce.api;

import com.b2bvista.backend.commerce.application.CartService;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.infrastructure.security.RequireOrganizationType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/establishment/cart")
@RequireOrganizationType(OrganizationType.ESTABLISHMENT)
@Tag(name = "Establishment Cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    @Operation(summary = "Get the current multi-supplier cart")
    public CartResponse getCart() {
        return cartService.getCart();
    }

    @PostMapping("/items")
    @Operation(summary = "Add a published product to the cart")
    public CartResponse addItem(@Valid @RequestBody CartItemRequest request) {
        return cartService.addItem(request);
    }

    @PatchMapping("/items/{id}")
    @Operation(summary = "Update a cart item quantity")
    public CartResponse updateItem(@PathVariable UUID id, @Valid @RequestBody UpdateCartItemRequest request) {
        return cartService.updateItem(id, request);
    }

    @DeleteMapping("/items/{id}")
    @Operation(summary = "Remove a cart item")
    public CartResponse removeItem(@PathVariable UUID id) {
        return cartService.removeItem(id);
    }
}
