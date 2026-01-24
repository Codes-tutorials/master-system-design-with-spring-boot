package com.example.consistency.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Inventory entity tracking stock levels for products.
 * Uses @Version for optimistic locking in strong consistency scenarios.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "inventory")
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false, unique = true)
    private Long productId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "reserved_quantity")
    @Builder.Default
    private Integer reservedQuantity = 0;

    /**
     * Version field for optimistic locking.
     * Prevents lost updates in concurrent scenarios.
     */
    @Version
    private Long version;

    /**
     * Get available quantity (total - reserved)
     */
    public Integer getAvailableQuantity() {
        return quantity - reservedQuantity;
    }

    /**
     * Check if the requested quantity is available.
     */
    public boolean hasAvailableStock(int requestedQuantity) {
        return getAvailableQuantity() >= requestedQuantity;
    }

    /**
     * Reserve stock for an order.
     */
    public void reserveStock(int amount) {
        if (!hasAvailableStock(amount)) {
            throw new IllegalStateException("Insufficient stock available");
        }
        this.reservedQuantity += amount;
    }

    /**
     * Confirm reservation by deducting from total quantity.
     */
    public void confirmReservation(int amount) {
        this.quantity -= amount;
        this.reservedQuantity -= amount;
    }

    /**
     * Release reserved stock (e.g., order cancelled).
     */
    public void releaseReservation(int amount) {
        this.reservedQuantity -= amount;
    }
}
