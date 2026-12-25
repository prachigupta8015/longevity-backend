package com.crystal_global.longevity.user;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.crystal_global.longevity.common.i18n.Language;

import jakarta.persistence.*;

@Entity // this class is stored in the database
@Table(name = "users") // the table name ("user" is a reserved word in Postgres)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID) // Hibernate generates a random UUID
    private UUID id;

    @Column(name = "mobile_number", nullable = false, unique = true)
    private String mobileNumber;

    @Column(nullable = false)
    private String name;

    private String email; // the column name matches, so no @Column needed

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private String city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Language language;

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

    /** People who sign up are always patients. */
    public static User patient(
            String mobileNumber, String name, LocalDate dateOfBirth, Gender gender, String city, Language language) {
        User user = new User();
        user.mobileNumber = mobileNumber;
        user.name = name;
        user.dateOfBirth = dateOfBirth;
        user.gender = gender;
        user.city = city;
        user.language = language;
        user.role = Role.PATIENT;
        return user;
    }

    /** Only MemberService calls this: the account holder's member row has the same details. */
    public void updateDetails(String name, LocalDate dateOfBirth, Gender gender) {
        this.name = name;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
    }

    /** null = leave as it is */
    public void updateSettings(String city, Language language) {
        if (city != null) {
            this.city = city;
        }
        if (language != null) {
            this.language = language;
        }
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

    public String getMobileNumber() {
        return mobileNumber;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public String getCity() {
        return city;
    }

    public Language getLanguage() {
        return language;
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