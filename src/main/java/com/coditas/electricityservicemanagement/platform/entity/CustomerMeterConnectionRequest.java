package com.coditas.electricityservicemanagement.platform.entity;

import com.coditas.electricityservicemanagement.platform.enums.ConnectionRequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "customer_meter_connection_request")
public class CustomerMeterConnectionRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_user_id")
    private PlatformUsers customerUser;

    @ManyToOne
    @JoinColumn(name = "technician_id")
    private PlatformUsers technician;

    @Column(name = "tenant_id")
    private String tenantId;

    @ManyToOne
    @JoinColumn(name = "assigned_by")
    private PlatformUsers assignedBy;

    @Column(name = "customer_meter_connection_id")
    private Long customerMeterConnectionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_status")
    private ConnectionRequestStatus requestStatus;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;


}
