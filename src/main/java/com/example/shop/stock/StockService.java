package com.example.shop.stock;

import com.example.shop.common.ConflictException;
import com.example.shop.common.ResourceNotFoundException;
import com.example.shop.product.Product;
import com.example.shop.product.ProductRepository;
import com.example.shop.product.dto.ProductResponse;
import com.example.shop.stock.dto.RestockRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StockService {

    private final ProductRepository productRepository;
    private final StockMovementRepository movementRepository;

    public StockService(ProductRepository productRepository,
                        StockMovementRepository movementRepository) {
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
    }

    @Transactional
    public ProductResponse restock(UUID companyId, UUID productId, RestockRequest request) {
        // 404 identique si le produit n'existe pas ou appartient à une autre boutique
        Product product = productRepository.findForUpdate(productId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable."));

        if (!product.isTrackStock()) {
            throw new ConflictException("Le suivi du stock est désactivé pour ce produit.");
        }

        int quantity = request.quantity();
        product.addStock(quantity);
        movementRepository.save(StockMovement.restock(
                companyId, product.getId(), quantity, blankToNull(request.note())));

        return ProductResponse.from(productRepository.saveAndFlush(product));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}