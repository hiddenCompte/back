
package com.example.shop.product;

import com.example.shop.category.CategoryRepository;
import com.example.shop.common.FieldValidationException;
import com.example.shop.common.PageResponse;
import com.example.shop.common.ResourceNotFoundException;
import com.example.shop.product.dto.CreateProductRequest;
import com.example.shop.product.dto.ProductResponse;
import com.example.shop.product.dto.UpdateProductRequest;
import com.example.shop.stock.StockMovement;
import com.example.shop.stock.StockMovementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;
import java.util.UUID;

/**
 * Toutes les méthodes reçoivent le companyId déjà déterminé par le serveur
 * (ActiveCompanyProvider) : il ne vient jamais du navigateur.
 */
@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 100;
    // Champs de tri autorisés (évite qu'on trie sur n'importe quelle colonne)
    private static final Set<String> SORTABLE_FIELDS = Set.of("name", "price", "createdAt", "stockQuantity");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StockMovementRepository stockMovementRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          StockMovementRepository stockMovementRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    // ------------------------------------------------------------ consultation

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(UUID companyId, String q, UUID categoryId, Boolean active,
                                                int page, int size, String sort, String dir) {
        String field = SORTABLE_FIELDS.contains(sort) ? sort : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(dir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        // L'id sert de critère de départage : l'ordre reste stable d'une page à l'autre
        Sort order = Sort.by(direction, field).and(Sort.by(Sort.Direction.ASC, "id"));
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                order);

        Page<Product> result = productRepository.findAll(
                ProductSpecifications.filter(companyId, blankToNull(q), categoryId, active), pageable);
        return PageResponse.from(result.map(ProductResponse::from));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(UUID companyId, UUID productId) {
        return ProductResponse.from(findOwned(companyId, productId));
    }

    // ---------------------------------------------------------------- création

    @Transactional
    public ProductResponse create(UUID companyId, CreateProductRequest r) {
        BigDecimal price = money(r.price());
        BigDecimal priceBefore = r.priceBeforeDiscount() == null ? null : money(r.priceBeforeDiscount());
        checkDiscount(priceBefore, price);

        boolean trackStock = r.trackStock() == null || r.trackStock();

        Product product = new Product(companyId);
        product.updateDetails(
                r.name().trim(),
                blankToNull(r.description()),
                priceBefore,
                price,
                moneyOrZero(r.cost()),
                moneyOrZero(r.deliveryFee()),
                moneyOrZero(r.deliveryCost()),
                trackStock,
                r.lowStockThreshold() == null ? 0 : r.lowStockThreshold(),
                Boolean.TRUE.equals(r.allowOpenBeforePayment()),
                Boolean.TRUE.equals(r.fragile()),
                blankToNull(r.packagingNote()),
                r.active() == null || r.active());
        product.assignCategory(requireActiveCategory(r.categoryId()));

        // Sans suivi de stock, la quantité n'a pas de sens : on la laisse à 0
        int initialStock = trackStock && r.stockQuantity() != null ? r.stockQuantity() : 0;
        product.initializeStock(initialStock);

        Product saved = productRepository.save(product);
        if (initialStock > 0) {
            // Le journal garde la trace du stock de départ (quantity <> 0 exigé par la base)
            stockMovementRepository.save(StockMovement.initial(companyId, saved.getId(), initialStock));
        }
        return ProductResponse.from(saved);
    }

    // ------------------------------------------------------------ modification

    @Transactional
    public ProductResponse update(UUID companyId, UUID productId, UpdateProductRequest r) {
        Product product = findOwned(companyId, productId);

        BigDecimal price = money(r.price());
        BigDecimal priceBefore = r.priceBeforeDiscount() == null ? null : money(r.priceBeforeDiscount());
        checkDiscount(priceBefore, price);

        // Une catégorie déjà attribuée peut rester même si elle a été désactivée depuis
        UUID categoryId = r.categoryId();
        if (categoryId != null && !categoryId.equals(product.getCategoryId())) {
            requireActiveCategory(categoryId);
        }

        product.updateDetails(
                r.name().trim(),
                blankToNull(r.description()),
                priceBefore,
                price,
                money(r.cost()),
                money(r.deliveryFee()),
                money(r.deliveryCost()),
                r.trackStock(),
                r.lowStockThreshold(),
                r.allowOpenBeforePayment(),
                r.fragile(),
                blankToNull(r.packagingNote()),
                r.active());
        product.assignCategory(categoryId);

        // saveAndFlush : updatedAt est renseigné avant de construire la réponse
        return ProductResponse.from(productRepository.saveAndFlush(product));
    }

    // -------------------------------------------------------------- suppression

    /**
     * Suppression définitive. Les lignes de commandes passées gardent le nom et le prix
     * (product_id passe à NULL), mais l'historique de stock du produit est supprimé avec lui.
     * Pour simplement le retirer de la vente, mettez active à false.
     */
    @Transactional
    public void delete(UUID companyId, UUID productId) {
        productRepository.delete(findOwned(companyId, productId));
    }

    // ------------------------------------------------------------------ interne

    private Product findOwned(UUID companyId, UUID productId) {
        // Même réponse 404 si le produit n'existe pas ou appartient à une autre boutique
        return productRepository.findByIdAndCompanyId(productId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable."));
    }

    private UUID requireActiveCategory(UUID categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findByIdAndActiveTrue(categoryId)
                .map(c -> c.getId())
                .orElseThrow(() -> new FieldValidationException("categoryId", "Catégorie invalide."));
    }

    // Règle aussi présente en base (ck_products_discount) : on renvoie un message clair
    private static void checkDiscount(BigDecimal priceBefore, BigDecimal price) {
        if (priceBefore != null && priceBefore.compareTo(price) < 0) {
            throw new FieldValidationException("priceBeforeDiscount",
                    "Le prix avant remise doit être supérieur ou égal au prix de vente.");
        }
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(3, RoundingMode.HALF_UP);
    }

    private static BigDecimal moneyOrZero(BigDecimal value) {
        return value == null ? money(BigDecimal.ZERO) : money(value);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
