package com.example.shop.company;

import com.example.auth.user.User;
import com.example.auth.user.UserRepository;
import com.example.shop.common.ConflictException;
import com.example.shop.common.ResourceNotFoundException;
import com.example.shop.company.dto.CompanyResponse;
import com.example.shop.company.dto.CreateCompanyRequest;
import com.example.shop.company.dto.PublicCompanyResponse;
import com.example.shop.company.dto.UpdateCompanyRequest;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.shop.company.dto.CompanyListResponse;
import java.util.List;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class CompanyService {

    private static final String DEFAULT_CURRENCY = "TND";
    private static final int SLUG_MAX_LENGTH = 100;
    private static final int MAX_SUFFIX_ATTEMPTS = 50;
    private static final int MAX_COMPANIES_PER_USER = 5;

    // Mots qui pourraient entrer en conflit avec vos propres routes
    private static final Set<String> RESERVED_SLUGS = Set.of(
            "admin", "api", "www", "app", "auth", "login", "logout", "register",
            "dashboard", "static", "assets", "public", "shop", "support", "help");

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

    public CompanyService(CompanyRepository companyRepository, UserRepository userRepository) {
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
    }

    // ---------------------------------------------------------------- création

    @Transactional
    public CompanyResponse create(UUID userId, CreateCompanyRequest request) {
       if (companyRepository.countByOwnerId(userId) >= MAX_COMPANIES_PER_USER) {
    throw new ConflictException(
            "Limite atteinte : " + MAX_COMPANIES_PER_USER + " boutiques maximum par compte.");
}
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        Company company = new Company(owner, resolveSlug(request));
        company.updateDetails(
                request.name().trim(),
                blankToNull(request.taxId()),
                normalizeEmail(request.email()),
                blankToNull(request.phone()),
                blankToNull(request.address()),
                blankToNull(request.city()),
                blankToNull(request.governorate()),
                currencyOrDefault(request.currency()),
                null);

        return CompanyResponse.from(saveOrTranslate(company));
    }

    // ------------------------------------------------------------ consultation

    @Transactional(readOnly = true)
public CompanyListResponse list(UUID userId, UUID preferredActiveId) {
    List<Company> companies = companyRepository.findAllByOwnerIdOrderByCreatedAtAsc(userId);

    UUID activeId = companies.stream()
            .map(Company::getId)
            .filter(id -> id.equals(preferredActiveId))
            .findFirst()
            .orElse(companies.isEmpty() ? null : companies.get(0).getId());

    return new CompanyListResponse(
            activeId,
            companies.stream().map(CompanyResponse::from).toList());
}

@Transactional(readOnly = true)
public CompanyResponse getOwned(UUID userId, UUID companyId) {
    return CompanyResponse.from(findOwned(userId, companyId));
}

    @Transactional(readOnly = true)
    public PublicCompanyResponse getPublicBySlug(String slug) {
        return PublicCompanyResponse.from(requireActiveBySlug(slug));
    }

    /**
     * Utilisé par le module des commandes : retrouve l'entreprise à partir du slug
     * de la boutique et refuse les entreprises désactivées.
     */
    @Transactional(readOnly = true)
    public Company requireActiveBySlug(String slug) {
        return companyRepository.findBySlugAndActiveTrue(slug.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Boutique introuvable."));
    }

    // ------------------------------------------------------------ modification

    @Transactional
public CompanyResponse update(UUID userId, UUID companyId, UpdateCompanyRequest request) {
    Company company = findOwned(userId, companyId);
    company.updateDetails(
            request.name().trim(),
            blankToNull(request.taxId()),
            normalizeEmail(request.email()),
            blankToNull(request.phone()),
            blankToNull(request.address()),
            blankToNull(request.city()),
            blankToNull(request.governorate()),
            currencyOrDefault(request.currency()),
            blankToNull(request.logoUrl()));

    return CompanyResponse.from(saveOrTranslate(company));
}

    // ------------------------------------------------------------------ interne

   private Company findOwned(UUID userId, UUID companyId) {
    return companyRepository.findByIdAndOwnerId(companyId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Boutique introuvable."));
}

    private String resolveSlug(CreateCompanyRequest request) {
        String requested = blankToNull(request.slug());
        if (requested != null) {
            String slug = requested.toLowerCase(Locale.ROOT);
            if (isSlugTaken(slug)) {
                throw new ConflictException("Ce lien de boutique n'est pas disponible.");
            }
            return slug;
        }
        return generateUniqueSlug(request.name());
    }

    private String generateUniqueSlug(String name) {
        String base = SlugGenerator.slugify(name, SLUG_MAX_LENGTH);
        if (!isSlugTaken(base)) {
            return base;
        }
        for (int i = 2; i < 2 + MAX_SUFFIX_ATTEMPTS; i++) {
            String suffix = "-" + i;
            String candidate = SlugGenerator.slugify(base, SLUG_MAX_LENGTH - suffix.length()) + suffix;
            if (!isSlugTaken(candidate)) {
                return candidate;
            }
        }
        // Dernier recours : suffixe aléatoire
        String suffix = "-" + UUID.randomUUID().toString().substring(0, 6);
        return SlugGenerator.slugify(base, SLUG_MAX_LENGTH - suffix.length()) + suffix;
    }

    private boolean isSlugTaken(String slug) {
        return RESERVED_SLUGS.contains(slug) || companyRepository.existsBySlug(slug);
    }

    /**
     * Les vérifications "exists" ne suffisent pas face à deux requêtes simultanées :
     * les contraintes UNIQUE de la base ont le dernier mot, on traduit leur erreur.
     */
    private Company saveOrTranslate(Company company) {
        try {
            return companyRepository.saveAndFlush(company);
        } catch (DataIntegrityViolationException e) {
            Throwable cause = NestedExceptionUtils.getMostSpecificCause(e);
            String message = cause.getMessage() == null ? "" : cause.getMessage();
            if (message.contains("uq_companies_slug")) {
                throw new ConflictException("Ce lien de boutique n'est pas disponible.");
            }
            throw e;
        }
    }

    private static String currencyOrDefault(String currency) {
        return currency == null || currency.isBlank() ? DEFAULT_CURRENCY : currency;
    }

    private static String normalizeEmail(String email) {
        String value = blankToNull(email);
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
