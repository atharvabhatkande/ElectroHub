package com.atharva.electricityservicemanagement.platform.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "master_customer")
public class MasterCustomer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    private PlatformUsers customer;

    @ManyToOne
    @JoinColumn(name = "tenant_id")
    private Tenant tenant;

    //id of the platform user who added the customer, empty for customers added before this was stored
    @Column(name = "added_by")
    private Long addedBy;

}
