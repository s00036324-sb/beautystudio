package com.beautystudio.service;

import com.beautystudio.config.CurrentUser;
import com.beautystudio.dto.Dtos.*;
import com.beautystudio.dto.Mappers;
import com.beautystudio.exception.ApiException;
import com.beautystudio.model.Role;
import com.beautystudio.model.User;
import com.beautystudio.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private final UserRepository users;
    private final CurrentUser currentUser;
    private final PasswordEncoder encoder;
    private final FileStorageService storage;

    @Transactional(readOnly = true)
    public UserResponse me() { return Mappers.user(currentUser.get()); }

    public UserResponse updateProfile(UpdateProfileRequest r) {
        User u = currentUser.get();
        u.setFirstName(r.firstName().trim());
        u.setLastName(r.lastName().trim());
        u.setPhone(r.phone());
        return Mappers.user(users.save(u));
    }

    public void changePassword(ChangePasswordRequest r) {
        User u = currentUser.get();
        if (!encoder.matches(r.currentPassword(), u.getPassword()))
            throw ApiException.badRequest("Current password is incorrect");
        u.setPassword(encoder.encode(r.newPassword()));
        users.save(u);
    }

    public UserResponse updateImage(MultipartFile file) {
        User u = currentUser.get();
        String old = u.getProfileImageUrl();
        u.setProfileImageUrl(storage.storeImage(file));
        users.save(u);
        storage.delete(old);
        return Mappers.user(u);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Role role, String q, int page, int size) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (role != null) p.add(cb.equal(root.get("role"), role));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(root.get("firstName")), like),
                        cb.like(cb.lower(root.get("lastName")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("registeredAt").descending());
        return PageResponse.from(users.findAll(spec, pageable).map(Mappers::user));
    }

    public UserResponse changeRole(Long id, Role role) {
        User target = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        if (target.getId().equals(currentUser.get().getId()))
            throw ApiException.badRequest("You cannot change your own role");
        target.setRole(role);
        if (role != Role.STAFF) target.getServices().clear();
        return Mappers.user(users.save(target));
    }

    public void delete(Long id) {
        User target = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        if (target.getId().equals(currentUser.get().getId()))
            throw ApiException.badRequest("You cannot delete your own account");
        users.delete(target);
        users.flush(); // FK violation (user has appointments) -> 409 via exception handler
        storage.delete(target.getProfileImageUrl());
    }
}
