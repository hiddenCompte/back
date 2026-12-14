
package com.example.shop.category;

import com.example.shop.category.dto.CategoryResponse;
import com.example.shop.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listActive() {
        return categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    /**
     * Utilisé par le futur ProductService : vérifie qu'une catégorie existe et est active
     * avant de l'attribuer à un produit. Renvoie 404 sinon.
     */
    @Transactional(readOnly = true)
    public Category requireActive(UUID categoryId) {
        return categoryRepository.findByIdAndActiveTrue(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable."));
    }
}
