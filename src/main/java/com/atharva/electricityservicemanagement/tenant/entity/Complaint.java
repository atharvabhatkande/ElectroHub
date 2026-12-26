package com.atharva.electricityservicemanagement.tenant.entity;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Complaint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "customer_meter_id")
    private CustomerMeter customerMeter;

    @Column(name = "description")
    private String description;
    @Column(name = "complaint_status")
    private ComplaintStatus complaintStatus;

    @ManyToOne
    @JoinColumn(name = "personnel_id")
    private TenantUsers personnel; //the staff member who handled the complaint last

    //the technician who works on it now, a platform user. Earlier ones are in ComplaintAssignment
    @ManyToOne
    @JoinColumn(name = "technician_id")
    private PlatformUsers technician;
    //the level that must solve the complaint: PERSONNEL, MANAGER or HIGHER_MANAGER
    @Enumerated(EnumType.STRING)
    @Column(name = "handler_role")
    private RoleType handlerRole;
    @Column(name = "resolution_note")
    private String resolutionNote;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;
}
