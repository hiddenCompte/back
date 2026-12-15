
package com.example.shop.stock;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Une ligne du journal des mouvements de stock (table stock_movements).
 * quantity est signée : positive pour une entrée, négative pour une sortie.
 * Une ligne n'est jamais modifiée : on corrige par un nouveau mouvement.
 */
@Entity
@Table(name = "stock_movements")
public class StockMovement {

    // Valeurs autorisées par le CHECK ck_mov_type de la base
    public static final String INITIAL = "initial";
    public static final String SALE = "sale";
    public static final String SALE_CANCEL = "sale_cancel";
    public static final String RETURN = "return";
    public static final String ADJUSTMENT = "adjustment";
    public static final String DAMAGE = "damage";
    public static final String RESTOCK = "restock";


    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "id", columnDefinition = "BINARY(16)", updatable = false, nullable = false)
    private UUID id;

    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "company_id", columnDefinition = "BINARY(16)", nullable = false, updatable = false)
    private UUID companyId;

    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "product_id", columnDefinition = "BINARY(16)", nullable = false, updatable = false)
    private UUID productId;

    @Column(name = "movement_type", nullable = false, length = 20, updatable = false)
    private String movementType;

    @Column(name = "quantity", nullable = false, updatable = false)
    private int quantity;

    // Renseigné pour sale / sale_cancel / return
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "order_id", columnDefinition = "BINARY(16)", updatable = false)
    private UUID orderId;

    @Column(name = "note", length = 255, updatable = false)
    private String note;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected StockMovement() {}

    private StockMovement(UUID companyId, UUID productId, String movementType,
                          int quantity, UUID orderId, String note) {
        this.companyId = companyId;
        this.productId = productId;
        this.movementType = movementType;
        this.quantity = quantity;
        this.orderId = orderId;
        this.note = note;
    }

    /** Stock de départ saisi à la création du produit. */
    public static StockMovement initial(UUID companyId, UUID productId, int quantity) {
        return new StockMovement(companyId, productId, INITIAL, quantity, null, "Stock initial");
    }
    /** Arrivage de marchandise : entrée de stock. */
    public static StockMovement restock(UUID companyId, UUID productId, int quantity, String note) {
        return new StockMovement(companyId, productId, RESTOCK, quantity, null,
                note == null ? "Arrivage" : note);
    }
    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getProductId() { return productId; }
    public String getMovementType() { return movementType; }
    public int getQuantity() { return quantity; }
    public UUID getOrderId() { return orderId; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
