package com.beautystudio.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false) private String firstName;
    @Column(nullable = false) private String lastName;
    private String phone;
    private String profileImageUrl;

    @Column(nullable = false, updatable = false)
    private Instant registeredAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.CLIENT;

    /** Only meaningful for STAFF: the treatments this beautician can perform. */
    @ManyToMany
    @JoinTable(name = "staff_services",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "service_id"))
    private Set<BeautyService> services = new HashSet<>();
}
