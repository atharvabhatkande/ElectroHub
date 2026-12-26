package com.atharva.electricityservicemanagement.tenant.entity;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

//history: one row for every technician who was sent to a complaint
@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "complaint_assignment")
public class ComplaintAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "complaint_id")
    private Complaint complaint;

    @ManyToOne
    @JoinColumn(name = "technician_id")
    private PlatformUsers technician;

    @ManyToOne
    @JoinColumn(name = "assigned_by")
    private TenantUsers assignedBy;

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    //stays empty if another technician was sent before this one finished
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    //what the technician did
    @Column(name = "note")
    private String note;
}
