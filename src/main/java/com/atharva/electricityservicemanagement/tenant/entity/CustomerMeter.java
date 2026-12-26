package com.atharva.electricityservicemanagement.tenant.entity;

import com.atharva.electricityservicemanagement.tenant.enums.CustomerMeterStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "customer_meter")
public class CustomerMeter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "customer_meter_connection_id")
    private CustomerMeterConnection customerMeterConnection;

    @Column(name = "meter_no",unique = true)
    private String meterNo;

    @Column(name = "installation_date")
    private LocalDateTime installationDate;

    @Column(name = "installed_by")
    private Long installedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "meter_status")
    private CustomerMeterStatus customerMeterStatus;

    //the number on the meter when it was installed. Null for meters installed before tenant migration V10
    @Column(name = "initial_reading")
    private Long initialReading;
}
