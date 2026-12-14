
package com.example.shop.category;

import com.example.shop.category.dto.CategoryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** Liste des catégories actives, pour le formulaire produit (utilisateur connecté). */
    @GetMapping("/api/categories")
    public List<CategoryResponse> list() {
        return categoryService.listActive();
    }
}
