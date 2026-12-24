package com.crystal_global.longevity.user;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.*;

@Entity // this class is stored in the database
@Table(name = "users") // the table name ("user" is a reserved word in Postgres)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID) // Hibernate generates a random UUID
    private UUID id;

    @Column(name = "phone_number", nullable = false, unique = true)
    private String phoneNumber;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    private String email; // the column name matches, so no @Column needed

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING) // saves "PATIENT", not 0. Never use ORDINAL.
    @Column(nullable = false)
    private Role role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
        // JPA needs an empty constructor. "protected" stops your own code from using
        // it.
    }

    public User(String phoneNumber, String fullName, String email, LocalDate dateOfBirth, Role role) {
        this.phoneNumber = phoneNumber;
        this.fullName = fullName;
        this.email = email;
        this.dateOfBirth = dateOfBirth;
        this.role = role;
    }

    @PrePersist // runs automatically just before the first INSERT
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate // runs automatically just before every UPDATE
    void onUpdate() {
        updatedAt = Instant.now();
    }

    // Getters only. We add setters when a feature actually needs to change a field.
    public UUID getId() {
        return id;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}