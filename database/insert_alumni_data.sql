-- =====================================================================
-- insert_alumni_data.sql
-- Seed / master data needed to demo use case 8.2 (Alumni Registration).
-- NOTE: alumni.user.demo@gmail.com is the e-mail of the student record
-- that the NORMAL USER Google account is allowed to register. Replace it
-- with your real "normal user" Gmail before the demo (see README).
-- =====================================================================

USE academic_erp;

-- ----------------------------- domains -------------------------------
INSERT INTO domains (domain_id, program, batch, capacity, qualification) VALUES
 (1, 'M.Tech CSE',  '2021', 120, 'B.Tech / B.E. in CSE or IT'),
 (2, 'M.Tech ECE',  '2021',  60, 'B.Tech / B.E. in ECE or EEE'),
 (3, 'iM.Tech CSE', '2018', 150, '10+2 with Mathematics'),
 (4, 'iM.Tech ECE', '2018',  80, '10+2 with Mathematics'),
 (5, 'M.Sc Digital Society', '2022', 40, 'Any Bachelor degree');

-- -------------------------- specialisation ---------------------------
INSERT INTO specialisation (specialisation_id, code, name, description, year, credits_required) VALUES
 (1, 'TS', 'Theory & Systems', 'Algorithms, OS, compilers, distributed systems', 2021, 20),
 (2, 'DS', 'Data Science',     'Machine learning, statistics, data engineering',  2021, 20),
 (3, 'NC', 'Networking & Communication', 'Networks, wireless, signal processing', 2021, 20),
 (4, 'VLSI', 'VLSI Systems',   'Digital / analog VLSI design',                   2021, 20);

-- ----------------------------- students ------------------------------
-- graduation_year <= current year  => graduated (eligible to register)
-- graduation_year  > current year  => still studying (exception flow)
INSERT INTO students (student_id, roll_number, first_name, last_name, email, photograph_path,
                      cgpa, total_credits, graduation_year, domain, specialisation, placement_id) VALUES
 (1,  'MT2021001',  'Aarav',   'Sharma',  'alumni.user.demo@gmail.com',  'uploads/students/MT2021001.jpg', 3.45, 72, 2023, 1, 1, NULL),
 (2,  'MT2021002',  'Riya',    'Verma',   'riya.verma@iiitb.example',    'uploads/students/MT2021002.jpg', 3.70, 72, 2023, 1, 2, NULL),
 (3,  'MT2021003',  'Rahul',   'Nair',    'rahul.nair@iiitb.example',    'uploads/students/MT2021003.jpg', 3.10, 70, 2023, 2, 3, NULL),
 (4,  'IMT2018001', 'Priya',   'Iyer',    'priya.iyer@iiitb.example',    'uploads/students/IMT2018001.jpg', 3.82, 180, 2023, 3, 2, NULL),
 (5,  'IMT2018002', 'Karan',   'Mehta',   'karan.mehta@iiitb.example',   'uploads/students/IMT2018002.jpg', 2.95, 176, 2023, 4, 4, NULL),
 (6,  'MT2020011',  'Sneha',   'Kulkarni','sneha.kulkarni@iiitb.example','uploads/students/MT2020011.jpg', 3.55, 72, 2022, 1, 1, NULL),
 (7,  'MT2020012',  'Arjun',   'Reddy',   'arjun.reddy@iiitb.example',   'uploads/students/MT2020012.jpg', 3.25, 72, 2022, 2, 3, NULL),
 (8,  'MT2022021',  'Ananya',  'Das',     'ananya.das@iiitb.example',    'uploads/students/MT2022021.jpg', 3.60, 72, 2024, 1, 2, NULL),
 (9,  'MT2022022',  'Rahul',   'Gupta',   'rahul.gupta@iiitb.example',   'uploads/students/MT2022022.jpg', 3.05, 70, 2024, 1, 1, NULL),
 (10, 'MS2023031',  'Meera',   'Pillai',  'meera.pillai@iiitb.example',  'uploads/students/MS2023031.jpg', 3.40, 64, 2025, 5, NULL, NULL),
 (11, 'MT2025041',  'Vikram',  'Singh',   'vikram.singh@iiitb.example',  'uploads/students/MT2025041.jpg', 3.20, 36, 2027, 1, 1, NULL),
 (12, 'MT2025042',  'Isha',    'Kapoor',  'isha.kapoor@iiitb.example',   'uploads/students/MT2025042.jpg', 3.65, 36, 2027, 1, 2, NULL);

-- --------------------------- organisations ---------------------------
INSERT INTO organisations (id, name, address) VALUES
 (1, 'Google India',        'RMZ Infinity, Old Madras Road, Bengaluru'),
 (2, 'Microsoft India',     'Prestige Ferns Galaxy, Bellandur, Bengaluru'),
 (3, 'Amazon Development Centre', 'Bagmane Tech Park, Bengaluru'),
 (4, 'Infosys',             'Electronics City, Bengaluru'),
 (5, 'Flipkart',            'Embassy Tech Village, Bengaluru'),
 (6, 'Texas Instruments',   'Bagmane Tech Park, Bengaluru'),
 (7, 'Goldman Sachs',       'Crest, Helios Business Park, Bengaluru'),
 (8, 'IIIT Bangalore',      '26/C, Electronics City, Bengaluru');

-- --------------------- sample registered alumni ----------------------
-- Riya Verma (2023) is already registered => demonstrates the
-- "already registered" exception flow when searched again.
INSERT INTO alumni (id, email, contact_number, student_id) VALUES
 (1, 'riya.verma.alum@gmail.com', '9876543210', 2);

INSERT INTO alumni_education (id, alumni_id, degree, passing_year, joining_year, college_name, address) VALUES
 (1, 1, 'PhD Computer Science', 2028, 2023, 'Indian Institute of Science', 'Bengaluru');

INSERT INTO alumni_organisation (id, organisation, alumni_id, position, joining_date, leaving_date) VALUES
 (1, 3, 1, 'Applied Scientist Intern', '2023-07-01', '2023-12-31'),
 (2, 1, 1, 'Research Engineer',        '2024-01-15', NULL);
