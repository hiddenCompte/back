
package com.example.shop.category;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    // Liste affichée dans les formulaires et les filtres, dans l'ordre voulu
    List<Category> findAllByActiveTrueOrderBySortOrderAscNameAsc();

    // Vérifie qu'une catégorie choisie pour un produit existe et est active
    Optional<Category> findByIdAndActiveTrue(UUID id);
}
