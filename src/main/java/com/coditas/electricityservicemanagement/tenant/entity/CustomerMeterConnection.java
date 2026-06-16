package com.coditas.electricityservicemanagement.tenant.entity;

import com.coditas.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "customer_meter_connection")
public class CustomerMeterConnection {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "customer_address")
    private CustomerAddress customerAddress;

    @ManyToOne
    @JoinColumn(name = "meter_type_id")
    private MeterType meterType;

    @Enumerated(EnumType.STRING)
    @Column(name = "connectionStatus")
    private MeterConnectionStatus connectionStatus;


}
