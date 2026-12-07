-- =====================================================================
-- alter_alumni_tables.sql
-- Adds integrity constraints (UNIQUE, CHECK, FOREIGN KEY) to the tables
-- created by create_alumni_tables.sql. Keeping constraints in a separate
-- script lets tables be created/loaded independently of their order.
-- =====================================================================

USE academic_erp;

-- --------------------------- domains ---------------------------------
ALTER TABLE domains
    ADD CONSTRAINT uk_domains_program_batch UNIQUE (program, batch),
    ADD CONSTRAINT chk_domains_capacity CHECK (capacity > 0);

-- ------------------------- specialisation ----------------------------
ALTER TABLE specialisation
    ADD CONSTRAINT uk_specialisation_code UNIQUE (code);

-- --------------------------- students --------------------------------
ALTER TABLE students
    ADD CONSTRAINT uk_students_roll_number UNIQUE (roll_number),
    ADD CONSTRAINT uk_students_email UNIQUE (email),
    ADD CONSTRAINT chk_students_cgpa CHECK (cgpa IS NULL OR (cgpa >= 0 AND cgpa <= 4)),
    ADD CONSTRAINT fk_students_domain
        FOREIGN KEY (domain) REFERENCES domains (domain_id)
        ON UPDATE CASCADE ON DELETE SET NULL,
    ADD CONSTRAINT fk_students_specialisation
        FOREIGN KEY (specialisation) REFERENCES specialisation (specialisation_id)
        ON UPDATE CASCADE ON DELETE SET NULL;

-- Index used by the "search by graduation year + name" query
CREATE INDEX idx_students_graduation_year ON students (graduation_year);

-- ------------------------- organisations -----------------------------
ALTER TABLE organisations
    ADD CONSTRAINT uk_organisations_name UNIQUE (name);

-- ---------------------------- alumni ---------------------------------
-- A student can be registered as alumni only once (1 : 0..1)
ALTER TABLE alumni
    ADD CONSTRAINT uk_alumni_student UNIQUE (student_id),
    ADD CONSTRAINT uk_alumni_email UNIQUE (email),
    ADD CONSTRAINT fk_alumni_student
        FOREIGN KEY (student_id) REFERENCES students (student_id)
        ON UPDATE CASCADE ON DELETE CASCADE;

-- ------------------------ alumni_education ---------------------------
ALTER TABLE alumni_education
    ADD CONSTRAINT chk_alumni_education_years CHECK (joining_year <= passing_year),
    ADD CONSTRAINT fk_alumni_education_alumni
        FOREIGN KEY (alumni_id) REFERENCES alumni (id)
        ON UPDATE CASCADE ON DELETE CASCADE;

-- ----------------------- alumni_organisation -------------------------
ALTER TABLE alumni_organisation
    ADD CONSTRAINT chk_alumni_organisation_dates
        CHECK (leaving_date IS NULL OR leaving_date >= joining_date),
    ADD CONSTRAINT fk_alumni_organisation_organisation
        FOREIGN KEY (organisation) REFERENCES organisations (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    ADD CONSTRAINT fk_alumni_organisation_alumni
        FOREIGN KEY (alumni_id) REFERENCES alumni (id)
        ON UPDATE CASCADE ON DELETE CASCADE;
