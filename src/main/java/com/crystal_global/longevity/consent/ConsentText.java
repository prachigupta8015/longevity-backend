package com.crystal_global.longevity.consent;

import java.util.UUID;

import org.hibernate.annotations.Immutable;

import com.crystal_global.longevity.common.i18n.LocalizedText;

import jakarta.persistence.*;

/** One version of the wording for one purpose. Added by migrations. */
@Entity
@Immutable
@Table(name = "consent_texts")
public class ConsentText {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    private ConsentPurpose purpose;

    private int version;

    @Column(name = "title_en")
    private String titleEn;

    @Column(name = "title_ar")
    private String titleAr;

    @Column(name = "body_en")
    private String bodyEn;

    @Column(name = "body_ar")
    private String bodyAr;

    protected ConsentText() {
    }

    public UUID getId() {
        return id;
    }

    public ConsentPurpose getPurpose() {
        return purpose;
    }

    public int getVersion() {
        return version;
    }

    public LocalizedText getTitle() {
        return new LocalizedText(titleEn, titleAr);
    }

    public LocalizedText getBody() {
        return new LocalizedText(bodyEn, bodyAr);
    }
}
