
package com.example.shop.company;

import com.example.shop.common.CurrentUserProvider;
import com.example.shop.company.dto.CompanyResponse;
import com.example.shop.company.dto.CreateCompanyRequest;
import com.example.shop.company.dto.PublicCompanyResponse;
import com.example.shop.company.dto.UpdateCompanyRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.example.shop.company.dto.CompanyListResponse;
import java.util.UUID;

@RestController
public class CompanyController {

    private final CompanyService companyService;
    private final CurrentUserProvider currentUser;
    private final ActiveCompanyProvider activeCompany;

    public CompanyController(CompanyService companyService,
                         ActiveCompanyProvider activeCompany,
                         CurrentUserProvider currentUser) {
    this.companyService = companyService;
    this.activeCompany = activeCompany;
    this.currentUser = currentUser;
}
    // ---- Espace privé (authentification requise) ----

    @GetMapping("/api/companies")
public CompanyListResponse list() {
    return companyService.list(currentUser.requireUserId(), activeCompany.storedId());
}

@PostMapping("/api/companies")
@ResponseStatus(HttpStatus.CREATED)
public CompanyResponse create(@Valid @RequestBody CreateCompanyRequest request) {
    CompanyResponse created = companyService.create(currentUser.requireUserId(), request);
    activeCompany.setActive(created.id());
    return created;
}

@PostMapping("/api/companies/{id}/activate")
public CompanyResponse activate(@PathVariable UUID id) {
    CompanyResponse company = companyService.getOwned(currentUser.requireUserId(), id);
    activeCompany.setActive(id);
    return company;
}

@GetMapping("/api/companies/me")
public CompanyResponse getActive() {
    return CompanyResponse.from(activeCompany.requireActive());
}

@PutMapping("/api/companies/me")
public CompanyResponse updateActive(@Valid @RequestBody UpdateCompanyRequest request) {
    UUID userId = currentUser.requireUserId();
    Company active = activeCompany.requireActive();
    return companyService.update(userId, active.getId(), request);
}
    // ---- Boutique publique (sans authentification) ----

    @GetMapping("/api/public/companies/{slug}")
    public PublicCompanyResponse getPublic(@PathVariable String slug) {
        return companyService.getPublicBySlug(slug);
    }
}
