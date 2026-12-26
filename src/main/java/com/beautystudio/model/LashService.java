package com.beautystudio.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "lash_services")
@Getter @Setter @NoArgsConstructor
public class LashService extends BeautyService {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LashStyle style;

    private boolean refill; // true = infill appointment for existing extensions
    private String curl;    // e.g. C, CC, D
}
