package com.crystal_global.longevity.member;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.crystal_global.longevity.user.Gender;
import com.crystal_global.longevity.user.User;

import jakarta.persistence.*;

/** Someone whose health we track: the account holder or a family member. */
@Entity
@Table(name = "members")
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Relationship relationship;

    @Column(nullable = false)
    private String name;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "removed_at")
    private Instant removedAt;

    protected Member() {
    }

    Member(UUID userId, Relationship relationship, String name, LocalDate dateOfBirth, Gender gender) {
        this.userId = userId;
        this.relationship = relationship;
        this.name = name;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
    }

    static Member accountHolder(User user) {
        return new Member(user.getId(), Relationship.SELF, user.getName(), user.getDateOfBirth(), user.getGender());
    }

    void update(Relationship relationship, String name, LocalDate dateOfBirth, Gender gender) {
        this.relationship = relationship;
        this.name = name;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
    }

    void remove() {
        removedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public boolean isAccountHolder() {
        return relationship == Relationship.SELF;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public Relationship getRelationship() {
        return relationship;
    }

    public String getName() {
        return name;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }
}
