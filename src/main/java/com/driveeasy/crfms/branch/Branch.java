package com.driveeasy.crfms.branch;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "branches")
@Getter
@Setter
@NoArgsConstructor
public class Branch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String branchCode;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 60)
    private String city;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(nullable = false)
    private boolean active = true;

    public Branch(String branchCode, String name, String city, String address, String phone, boolean active) {
        this.branchCode = branchCode;
        this.name = name;
        this.city = city;
        this.address = address;
        this.phone = phone;
        this.active = active;
    }
}
