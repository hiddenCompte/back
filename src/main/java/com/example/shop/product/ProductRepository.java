package com.example.shop.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository
        extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {

    // Toujours chercher par id ET boutique : un produit d'une autre boutique est invisible
    Optional<Product> findByIdAndCompanyId(UUID id, UUID companyId);

    // Verrou d'écriture : les modifications de stock du même produit passent l'une après l'autre
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id and p.companyId = :companyId")
    Optional<Product> findForUpdate(@Param("id") UUID id, @Param("companyId") UUID companyId);
}
