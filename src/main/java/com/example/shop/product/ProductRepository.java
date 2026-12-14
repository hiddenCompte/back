package com.example.shop.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository
        extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {

    // Toujours chercher par id ET boutique : un produit d'une autre boutique est invisible
    Optional<Product> findByIdAndCompanyId(UUID id, UUID companyId);
}
