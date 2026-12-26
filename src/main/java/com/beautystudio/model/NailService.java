package com.beautystudio.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "nail_services")
@Getter @Setter @NoArgsConstructor
public class NailService extends BeautyService {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NailTechnique technique;

    private boolean nailArtIncluded;
}
