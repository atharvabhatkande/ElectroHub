package com.atharva.electricityservicemanagement.platform.entity;

import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "invitation")
public class Invitation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "email")
    private String email;
    @Column(name = "tenant_id")
    private String tenantId;
    @Column(name = "code")
    private String code;
    @Column(name = "expire_at")
    private Instant expireAt;

    @ManyToOne
    @JoinColumn(name = "invited_by")
    private PlatformUsers invitedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private RoleType role;

    //set only when the invitation was created together with a new state, district or city
    @ManyToOne
    @JoinColumn(name = "state_id")
    private State state;

    @ManyToOne
    @JoinColumn(name = "district_id")
    private District district;

    @ManyToOne
    @JoinColumn(name = "city_id")
    private City city;

}
