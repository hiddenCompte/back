
package com.example.shop.product;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "id", columnDefinition = "BINARY(16)", updatable = false, nullable = false)
    private UUID id;

    // La boutique propriétaire du produit. Jamais modifiable, jamais reçue du navigateur :
    // elle vient de ActiveCompanyProvider.requireActive().
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "company_id", columnDefinition = "BINARY(16)", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // Catégorie facultative (liste commune). Vérifiée par le service avant l'attribution.
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "category_id", columnDefinition = "BINARY(16)")
    private UUID categoryId;

    // ---- Prix ----

    @Column(name = "price_before_discount", precision = 14, scale = 3)
    private BigDecimal priceBeforeDiscount;   // prix barré, facultatif

    @Column(name = "price", nullable = false, precision = 14, scale = 3)
    private BigDecimal price = BigDecimal.ZERO;

    @Column(name = "cost", nullable = false, precision = 14, scale = 3)
    private BigDecimal cost = BigDecimal.ZERO;

    @Column(name = "delivery_fee", nullable = false, precision = 14, scale = 3)
    private BigDecimal deliveryFee = BigDecimal.ZERO;    // facturé au client

    @Column(name = "delivery_cost", nullable = false, precision = 14, scale = 3)
    private BigDecimal deliveryCost = BigDecimal.ZERO;   // payé au transporteur

    // ---- Stock ----

    @Column(name = "track_stock", nullable = false)
    private boolean trackStock = true;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity = 0;

    @Column(name = "low_stock_threshold", nullable = false)
    private int lowStockThreshold = 0;

    @Column(name = "damaged_quantity", nullable = false)
    private int damagedQuantity = 0;

    // ---- Emballage ----

    @Column(name = "allow_open_before_payment", nullable = false)
    private boolean allowOpenBeforePayment = false;

    @Column(name = "is_fragile", nullable = false)
    private boolean fragile = false;

    @Column(name = "packaging_note", length = 500)
    private String packagingNote;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Product() {}

    public Product(UUID companyId) {
        this.companyId = companyId;
    }

    /**
     * Modifie les informations du produit.
     *
     * Les quantités (stock disponible, stock endommagé) n'en font PAS partie : elles ne
     * changent que par des mouvements de stock (vente, retour, ajustement), qui sont
     * enregistrés dans stock_movements pour garder l'historique.
     */
    public void updateDetails(String name, String description,
                              BigDecimal priceBeforeDiscount, BigDecimal price, BigDecimal cost,
                              BigDecimal deliveryFee, BigDecimal deliveryCost,
                              boolean trackStock, int lowStockThreshold,
                              boolean allowOpenBeforePayment, boolean fragile, String packagingNote,
                              boolean active) {
        this.name = name;
        this.description = description;
        this.priceBeforeDiscount = priceBeforeDiscount;
        this.price = price;
        this.cost = cost;
        this.deliveryFee = deliveryFee;
        this.deliveryCost = deliveryCost;
        this.trackStock = trackStock;
        this.lowStockThreshold = lowStockThreshold;
        this.allowOpenBeforePayment = allowOpenBeforePayment;
        this.fragile = fragile;
        this.packagingNote = packagingNote;
        this.active = active;
    }

    /** null = produit sans catégorie. */
    public void assignCategory(UUID categoryId) {
        this.categoryId = categoryId;
    }

    /**
     * Stock de départ, à appeler une seule fois à la création du produit
     * (le service ajoute en même temps un mouvement 'initial' dans stock_movements).
     */
    public void initializeStock(int quantity) {
        this.stockQuantity = quantity;
    }

    /** Ajoute une entrée de stock (arrivage). Le service enregistre aussi le mouvement. */
    public void addStock(int quantity) {
        this.stockQuantity += quantity;
    }

    /** Vrai si le stock est suivi et qu'il est passé sous le seuil d'alerte. */
    public boolean isLowStock() {
        return trackStock && stockQuantity <= lowStockThreshold;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public UUID getCategoryId() { return categoryId; }
    public BigDecimal getPriceBeforeDiscount() { return priceBeforeDiscount; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getCost() { return cost; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getDeliveryCost() { return deliveryCost; }
    public boolean isTrackStock() { return trackStock; }
    public int getStockQuantity() { return stockQuantity; }
    public int getLowStockThreshold() { return lowStockThreshold; }
    public int getDamagedQuantity() { return damagedQuantity; }
    public boolean isAllowOpenBeforePayment() { return allowOpenBeforePayment; }
    public boolean isFragile() { return fragile; }
    public String getPackagingNote() { return packagingNote; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
