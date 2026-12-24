-- What patients are asked to agree to. New wording = a new version, and everyone is asked again.
CREATE TABLE consent_texts (
    id           UUID PRIMARY KEY,
    purpose      VARCHAR(40)  NOT NULL CHECK (purpose IN ('SERVICE', 'MEDICAL_DISCLAIMER', 'LONG_TERM_STORAGE',
        'AI_INTERPRETATION', 'FAMILY_DATA', 'WEARABLES', 'CROSS_BORDER_TRANSFER', 'MARKETING')),
    version      INT          NOT NULL,
    title_en     VARCHAR(200) NOT NULL,
    title_ar     VARCHAR(200) NOT NULL,
    body_en      TEXT         NOT NULL,
    body_ar      TEXT         NOT NULL,
    published_at TIMESTAMPTZ  NOT NULL,
    UNIQUE (purpose, version)
);

-- Every yes and no, forever. The newest row per purpose counts.
CREATE TABLE consent_decisions (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id),
    text_id    UUID        NOT NULL REFERENCES consent_texts (id), -- the exact wording that was shown
    granted    BOOLEAN     NOT NULL,
    language   VARCHAR(2)  NOT NULL CHECK (language IN ('EN', 'AR')),
    ip_address VARCHAR(45) NOT NULL,
    decided_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_consent_decisions_user_id ON consent_decisions (user_id, id);

-- This is legal evidence, so the database refuses changes
CREATE FUNCTION reject_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% is append-only', TG_TABLE_NAME;
END;
$$;
CREATE TRIGGER consent_texts_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON consent_texts
    FOR EACH STATEMENT EXECUTE FUNCTION reject_change();
CREATE TRIGGER consent_decisions_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON consent_decisions
    FOR EACH STATEMENT EXECUTE FUNCTION reject_change();

-- PLACEHOLDERS. The client supplies the real wording: add it as version 2 in a new migration before launch.
INSERT INTO consent_texts (id, purpose, version, title_en, title_ar, body_en, body_ar, published_at) VALUES
(gen_random_uuid(), 'SERVICE', 1, 'Using your health data', 'استخدام بياناتك الصحية',
 'DRAFT: We collect, store and use your personal and health data to provide this service.',
 'مسودة: نجمع بياناتك الشخصية والصحية ونخزنها ونستخدمها لتقديم هذه الخدمة.', now()),
(gen_random_uuid(), 'MEDICAL_DISCLAIMER', 1, 'Medical disclaimer', 'إخلاء المسؤولية الطبية',
 'DRAFT: This app gives wellness and preventive insights only. It is not intended for medical purposes and does not diagnose or treat. Talk to a qualified clinician before making medical decisions.',
 'مسودة: يقدم هذا التطبيق معلومات للعافية والوقاية فقط. وهو غير مخصص للأغراض الطبية ولا يقدم تشخيصًا أو علاجًا. استشر طبيبًا مؤهلًا قبل اتخاذ أي قرار طبي.', now()),
(gen_random_uuid(), 'LONG_TERM_STORAGE', 1, 'Keeping your history', 'الاحتفاظ بسجلك',
 'DRAFT: We keep your results over time so you can see how they change.',
 'مسودة: نحتفظ بنتائجك مع مرور الوقت لتتمكن من متابعة تغيرها.', now()),
(gen_random_uuid(), 'AI_INTERPRETATION', 1, 'AI explanations', 'التفسير بالذكاء الاصطناعي',
 'DRAFT: We use artificial intelligence to explain your results.',
 'مسودة: نستخدم الذكاء الاصطناعي لشرح نتائجك.', now()),
(gen_random_uuid(), 'FAMILY_DATA', 1, 'Family members', 'أفراد العائلة',
 'DRAFT: You may add family members and we store their health data. You confirm that you have their permission, or that you are the legal guardian of a child you add.',
 'مسودة: يمكنك إضافة أفراد عائلتك ونقوم بتخزين بياناتهم الصحية. وتؤكد أنك حصلت على موافقتهم أو أنك الولي الشرعي للطفل الذي تضيفه.', now()),
(gen_random_uuid(), 'WEARABLES', 1, 'Wearable data', 'بيانات الأجهزة القابلة للارتداء',
 'DRAFT: We read data from the health apps and devices you connect.',
 'مسودة: نقرأ البيانات من التطبيقات والأجهزة الصحية التي تربطها.', now()),
(gen_random_uuid(), 'CROSS_BORDER_TRANSFER', 1, 'Data outside Saudi Arabia', 'نقل البيانات خارج السعودية',
 'DRAFT: Some features may process data outside Saudi Arabia, with safeguards.',
 'مسودة: قد تعالج بعض الميزات البيانات خارج المملكة العربية السعودية مع تطبيق الضمانات اللازمة.', now()),
(gen_random_uuid(), 'MARKETING', 1, 'Offers and news', 'العروض والأخبار',
 'DRAFT: We may send you offers and news.',
 'مسودة: قد نرسل إليك العروض والأخبار.', now());

-- Name, date of birth and gender are in members
CREATE TABLE health_profiles (
    member_id   UUID PRIMARY KEY REFERENCES members (id),
    height_cm   NUMERIC(4, 1) NOT NULL,
    weight_kg   NUMERIC(4, 1) NOT NULL,
    blood_group VARCHAR(20) CHECK (blood_group IN ('A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE',
        'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE')),
    updated_at  TIMESTAMPTZ   NOT NULL
);
