
package com.hungrynest;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false, unique = true)
    public String phone;

    @Column(nullable = false, unique = true)
    public String qrToken;

    public int stamps = 0;

    public Instant lastStampAt;

    public Instant createdAt = Instant.now();

    protected Customer() {}

    public Customer(String name, String phone) {
        this.name = name;
        this.phone = phone;
        this.qrToken = UUID.randomUUID().toString();
    }
}
