-- =====================================================================
-- create_alumni_tables.sql
-- Use case 8.2 : Alumni Registration (Academic ERP)
-- Creates ONLY the tables needed for this use case (subset of the
-- Academic-ERP UML). Constraints between tables (foreign keys, unique
-- and check constraints) are added separately in alter_alumni_tables.sql
-- Run order: create_alumni_tables.sql -> alter_alumni_tables.sql -> insert_alumni_data.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS academic_erp
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE academic_erp;

-- Drop in reverse dependency order so the script can be re-run safely
DROP TABLE IF EXISTS alumni_organisation;
DROP TABLE IF EXISTS alumni_education;
DROP TABLE IF EXISTS alumni;
DROP TABLE IF EXISTS organisations;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS specialisation;
DROP TABLE IF EXISTS domains;

-- ---------------------------------------------------------------------
-- Domains (program a student is admitted to, e.g. M.Tech CSE)
-- ---------------------------------------------------------------------
CREATE TABLE domains (
    domain_id      INT          NOT NULL AUTO_INCREMENT,
    program        VARCHAR(100) NOT NULL,
    batch          VARCHAR(20)  NOT NULL,
    capacity       INT          NOT NULL,
    qualification  VARCHAR(255),
    PRIMARY KEY (domain_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Specialisation (e.g. Theory & Systems, Data Science)
-- ---------------------------------------------------------------------
CREATE TABLE specialisation (
    specialisation_id INT          NOT NULL AUTO_INCREMENT,
    code              VARCHAR(20)  NOT NULL,
    name              VARCHAR(100) NOT NULL,
    description       VARCHAR(255),
    year              INT,
    credits_required  INT,
    PRIMARY KEY (specialisation_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Students (graduated students are searched during alumni registration)
-- placement_id is kept as in the UML; its FK is not created because the
-- Placement table is outside the scope of use case 8.2.
-- ---------------------------------------------------------------------
CREATE TABLE students (
    student_id       INT           NOT NULL AUTO_INCREMENT,
    roll_number      VARCHAR(20)   NOT NULL,
    first_name       VARCHAR(50)   NOT NULL,
    last_name        VARCHAR(50),
    email            VARCHAR(100)  NOT NULL,
    photograph_path  VARCHAR(255),
    cgpa             DECIMAL(4, 2),
    total_credits    INT,
    graduation_year  INT,
    domain           INT,
    specialisation   INT,
    placement_id     INT,
    PRIMARY KEY (student_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Organisations (source of the drop-down list)
-- ---------------------------------------------------------------------
CREATE TABLE organisations (
    id       INT          NOT NULL AUTO_INCREMENT,
    name     VARCHAR(150) NOT NULL,
    address  VARCHAR(255),
    PRIMARY KEY (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Alumni (one row per registered graduate)
-- ---------------------------------------------------------------------
CREATE TABLE alumni (
    id              INT          NOT NULL AUTO_INCREMENT,
    email           VARCHAR(100) NOT NULL,
    contact_number  VARCHAR(15)  NOT NULL,
    student_id      INT          NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Alumni_Education (further educational qualifications)
-- ---------------------------------------------------------------------
CREATE TABLE alumni_education (
    id            INT          NOT NULL AUTO_INCREMENT,
    alumni_id     INT          NOT NULL,
    degree        VARCHAR(100) NOT NULL,
    passing_year  INT          NOT NULL,
    joining_year  INT          NOT NULL,
    college_name  VARCHAR(150) NOT NULL,
    address       VARCHAR(255),
    PRIMARY KEY (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Alumni_Organisation (organisations worked / working for + position)
-- leaving_date NULL  => currently working there
-- ---------------------------------------------------------------------
CREATE TABLE alumni_organisation (
    id            INT          NOT NULL AUTO_INCREMENT,
    organisation  INT          NOT NULL,
    alumni_id     INT          NOT NULL,
    position      VARCHAR(100) NOT NULL,
    joining_date  DATE         NOT NULL,
    leaving_date  DATE,
    PRIMARY KEY (id)
) ENGINE = InnoDB;
