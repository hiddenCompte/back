
package com.example.shop.company;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface CompanyRepository extends JpaRepository<Company, UUID> {

    // Boutique publique : seulement les entreprises actives
    Optional<Company> findBySlugAndActiveTrue(String slug);


    boolean existsBySlug(String slug);

    List<Company> findAllByOwnerIdOrderByCreatedAtAsc(UUID ownerId);

Optional<Company> findFirstByOwnerIdOrderByCreatedAtAsc(UUID ownerId);

Optional<Company> findByIdAndOwnerId(UUID id, UUID ownerId);

long countByOwnerId(UUID ownerId);
}
