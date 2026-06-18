package com.coditas.electricityservicemanagement.tenant.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "customer")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username")
    private String username; //for master table users reference

    @Column(name = "customer_name")
    private String name;

    @Column(name = "mobile_no")
    private String mobileNo;

    @Column(name = "is_active")
    private Boolean isActive;

    @OneToMany(mappedBy = "customer",fetch = FetchType.EAGER)
    private List<CustomerAddress> customerAddressList=new ArrayList<>();

}
