package com.mcloud.order;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "addresses")
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "address_type", nullable = false, length = 20)
    private String addressType; // BILL_TO | SHIP_TO

    @Column(nullable = false, length = 200)
    private String company;

    @Column(name = "contact_name", length = 160)
    private String contactName;

    @Column(nullable = false, columnDefinition = "text")
    private String street;

    @Column(length = 200)
    private String email;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public String getAddressType() { return addressType; }
    public void setAddressType(String addressType) { this.addressType = addressType; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
