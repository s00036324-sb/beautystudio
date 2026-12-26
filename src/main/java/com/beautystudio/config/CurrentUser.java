package com.beautystudio.config;

import com.beautystudio.exception.ApiException;
import com.beautystudio.model.Role;
import com.beautystudio.model.User;
import com.beautystudio.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUser {
    private final UserRepository users;

    public User get() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken)
            throw ApiException.unauthorized("Authentication required");
        return users.findByEmail(a.getName()).orElseThrow(() -> ApiException.unauthorized("Authentication required"));
    }

    public boolean isAdmin(User u) { return u.getRole() == Role.ADMIN; }

    /** True if the (possibly anonymous) caller is an admin: used by public endpoints with admin-only options. */
    public boolean callerIsAdmin() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.isAuthenticated()
                && a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals("ROLE_ADMIN"));
    }
}
