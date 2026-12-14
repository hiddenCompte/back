
package com.example.shop.product;

import com.example.shop.common.PageResponse;
import com.example.shop.company.ActiveCompanyProvider;
import com.example.shop.product.dto.CreateProductRequest;
import com.example.shop.product.dto.ProductResponse;
import com.example.shop.product.dto.UpdateProductRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Gestion des produits de la boutique active de l'utilisateur connecté.
 * Le companyId vient de la session (ActiveCompanyProvider), jamais de la requête.
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ActiveCompanyProvider activeCompany;

    public ProductController(ProductService productService, ActiveCompanyProvider activeCompany) {
        this.productService = productService;
        this.activeCompany = activeCompany;
    }

    @GetMapping
    public PageResponse<ProductResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String dir) {
        return productService.search(companyId(), q, categoryId, active, page, size, sort, dir);
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable UUID id) {
        return productService.get(companyId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) {
        return productService.create(companyId(), request);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable UUID id,
                                  @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(companyId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        productService.delete(companyId(), id);
    }

    private UUID companyId() {
        return activeCompany.requireActive().getId();
    }
}
