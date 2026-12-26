package com.beautystudio.controller;

import com.beautystudio.dto.Dtos.*;
import com.beautystudio.model.Role;
import com.beautystudio.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class UserController {
    private final UserService users;

    @GetMapping("/api/users/me")
    public UserResponse me() { return users.me(); }

    @PutMapping("/api/users/me")
    public UserResponse update(@Valid @RequestBody UpdateProfileRequest r) { return users.updateProfile(r); }

    @PutMapping("/api/users/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(@Valid @RequestBody ChangePasswordRequest r) { users.changePassword(r); }

    @PutMapping(value = "/api/users/me/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse image(@RequestPart("file") MultipartFile file) { return users.updateImage(file); }

    // ---- admin ----
    @GetMapping("/api/admin/users")
    public PageResponse<UserResponse> list(@RequestParam(required = false) Role role,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return users.list(role, q, page, size);
    }

    @PatchMapping("/api/admin/users/{id}/role")
    public UserResponse role(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest r) {
        return users.changeRole(id, r.role());
    }

    @DeleteMapping("/api/admin/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { users.delete(id); }
}
