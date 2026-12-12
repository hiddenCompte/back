package com.example.shop.company;

import com.example.shop.common.CurrentUserProvider;
import com.example.shop.common.ResourceNotFoundException;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
public class ActiveCompanyProvider {

    private static final String SESSION_KEY = "ACTIVE_COMPANY_ID";

    private final CompanyRepository companyRepository;
    private final CurrentUserProvider currentUser;
    private final HttpSession session;

    public ActiveCompanyProvider(CompanyRepository companyRepository,
                                 CurrentUserProvider currentUser,
                                 HttpSession session) {
        this.companyRepository = companyRepository;
        this.currentUser = currentUser;
        this.session = session;
    }

    @Transactional(readOnly = true)
    public Company requireActive() {
        UUID userId = currentUser.requireUserId();
        return resolve(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vous n'avez pas encore de boutique."));
    }

    @Transactional(readOnly = true)
    public Optional<Company> resolve(UUID userId) {
        UUID stored = storedId();
        if (stored != null) {
            Optional<Company> company = companyRepository.findByIdAndOwnerId(stored, userId);
            if (company.isPresent()) {
                return company;
            }
            session.removeAttribute(SESSION_KEY);
        }
        return companyRepository.findFirstByOwnerIdOrderByCreatedAtAsc(userId);
    }

    public void setActive(UUID companyId) {
        session.setAttribute(SESSION_KEY, companyId);
    }

    public UUID storedId() {
        return session.getAttribute(SESSION_KEY) instanceof UUID id ? id : null;
    }
}