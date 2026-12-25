package com.crystal_global.longevity.consent;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.Immutable;

import com.crystal_global.longevity.common.i18n.Language;

import jakarta.persistence.*;

/** One yes or no. Never changed: a new decision is a new row. */
@Entity
@Immutable
@Table(name = "consent_decisions")
public class ConsentDecision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "text_id")
    private ConsentText text;

    private boolean granted;

    @Enumerated(EnumType.STRING)
    private Language language;

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(name = "decided_at")
    private Instant decidedAt;

    protected ConsentDecision() {
    }

    ConsentDecision(UUID userId, ConsentText text, boolean granted, Language language, String ipAddress) {
        this.userId = userId;
        this.text = text;
        this.granted = granted;
        this.language = language;
        this.ipAddress = ipAddress;
        this.decidedAt = Instant.now();
    }

    /** A yes to older wording is not a yes to this one. */
    boolean allows(ConsentText current) {
        return granted && isAbout(current);
    }

    boolean isAbout(ConsentText current) {
        return text.getId().equals(current.getId());
    }

    ConsentText getText() {
        return text;
    }

    boolean isGranted() {
        return granted;
    }

    Instant getDecidedAt() {
        return decidedAt;
    }
}
