# Project Notes – my own understanding log

This file records **every step taken to build the project, in order**, plus the reasoning behind each decision, so I can explain it in the viva.
GitHub repo: https://github.com/anshuu363/ESDProject

---

## Step 0 – Understanding the assignment (2026-12-07)

**Inputs I was given (now in `docs/reference/`):**
1. `CSE513B_ESD_Project_Deliverables.pdf` – the marking scheme:
   - Software, 40%: front-end + back-end + Google OAuth with RBAC (Admin and Normal User on separate e-mail accounts), and it must work beyond the happy path. Validation and exception handling must be in place, and no expected error may return a 500.
   - Database design, 20%: conceptual class diagram, OR mapping, and SQL scripts named `create_xxx.sql`, `alter_xxx.sql`, `insert_xxx.sql`.
   - Demo, 40%: normal flow, exception flow, OAuth with both roles, and knowing where to change the code.
2. `Academic ERP Project Usecases.pdf` – my use case is **8.2 Alumni Registration** only:
   > Allow alumni registration by searching for graduation year and name of the alumni. Also add further details such as contact information, further educational qualifications, and all organisations (drop-down select) worked/working for, along with positions.
3. `ESD_Project_UML.jpg` – the full Academic-ERP schema (about 25 tables).

**Decisions taken with my input:**
- Roles: **ADMIN = Outreach department employee**, **USER = the alumnus / graduate**.
- Google OAuth credentials are created by me later. Dummy e-mails are used until then: `outreach.admin.demo@gmail.com` (admin) and `alumni.user.demo@gmail.com` (normal user, the e-mail of student #1).
- Database = MySQL (local, user `root`). The password lives only in the git-ignored `backend/application-local.properties`.

## Step 1 – Picking only the relevant tables from the UML

The deliverable says "only the relevant classes". For 8.2 I need:

| UML class | Why it is needed |
|-----------|------------------|
| Students | We *search* graduates by `graduation_year` + name |
| Domains, Specialisation | Students has FK1 domain and FK2 specialisation, which are shown in the search results |
| Alumni | The registration itself (email, contact_number, FK student_id) |
| Alumni_Education | "further educational qualifications" |
| Alumni_Organisation | "organisations worked/working for along with positions" |
| Organisations | Source of the **drop-down** |

These tables were left out because they are not used by 8.2: Courses, Grades, Bills, Hostel, Placement, Organisation_HR, and the rest.
`students.placement_id` is kept as a plain column (it is in the UML), but **without** an FK, because the Placement table is out of scope.

## Step 2 – Database scripts (`database/`)

Run order: **create → alter → insert**.
- `create_alumni_tables.sql` creates the DB `academic_erp`, drops old tables in reverse dependency order (so it can be re-run), and creates the 7 tables with **primary keys only**.
- `alter_alumni_tables.sql` adds every **constraint** separately (the "best practice" from class):
  - UNIQUE: roll_number, student email, specialisation code, organisation name, `alumni.student_id` (one student, one alumni row), alumni email
  - CHECK: `joining_year <= passing_year`, `leaving_date >= joining_date`, cgpa between 0 and 4, capacity > 0
  - FOREIGN KEYS with chosen actions:
    - alumni → students, alumni_education → alumni, alumni_organisation → alumni: **ON DELETE CASCADE** (deleting an alumni deletes their details)
    - alumni_organisation → organisations: **ON DELETE RESTRICT** (an organisation still in use cannot be deleted)
    - students → domains / specialisation: **ON DELETE SET NULL**
  - An index on `students.graduation_year` speeds up the search.
- `insert_alumni_data.sql` holds master data: 5 domains, 4 specialisations, 12 students (graduated 2022–2025, plus 2 who graduate in 2027 for the exception flow), and 8 organisations. It also inserts **one pre-registered alumnus (Riya Verma)** to demo the "already registered" error.
- Verified: all three scripts ran without errors on my local MySQL 9.0.1.

## Step 3 – Backend (Spring Boot 3.4, Java 21) – `backend/`

Layered design, as covered in class:

```
Controller  →  Service  →  Repository  →  Entity (JPA)  →  MySQL
   ↑ DTO (records) ↓        Mapper converts Entity <-> DTO
GlobalExceptionHandler turns exceptions into JSON + correct HTTP status
```

| Package | Files | Responsibility |
|---------|-------|----------------|
| `entity` | Student, Domain, Specialisation, Organisation, Alumni, AlumniEducation, AlumniOrganisation | One class per table (`@Entity`, `@Table`, `@Column`, relationships) |
| `repository` | StudentRepository, AlumniRepository, OrganisationRepository | Spring Data JPA; custom JPQL `searchGraduates(year, name)` |
| `dto` | AlumniRegistrationRequest, AlumniEducationRequest, AlumniOrganisationRequest, AlumniResponse, StudentSearchResponse, ... | Request/response shapes + **Bean Validation** annotations |
| `mapper` | AlumniMapper | Entity ↔ DTO conversion |
| `service` | StudentService, AlumniService, OrganisationService | **Business rules** + `@Transactional` |
| `controller` | StudentController, AlumniController, AdminAlumniController, OrganisationController, AuthController | REST endpoints, `@PreAuthorize` |
| `security` | RoleMappingOidcUserService, CurrentUser, Roles | Google login → ADMIN/USER role |
| `config` | SecurityConfig, AppConfig | Security filter chain, CSRF, 401/403 JSON, Clock bean |
| `exception` | GlobalExceptionHandler + 4 custom exceptions | No expected error becomes a 500 |

**Important design points:**
- `spring.jpa.hibernate.ddl-auto=validate`: the SQL scripts own the schema, and Hibernate only *checks* that the entities match it. Verified: the app starts against MySQL, so the entities match the tables.
- `Alumni` is the **aggregate root**: its education and organisation rows use `cascade = ALL, orphanRemoval = true`, so one `save()` writes everything in **one transaction**. If any rule fails, nothing is saved.
- Secrets are not in git: `application.properties` imports the optional `application-local.properties`.
- A `Clock` bean is used for "current year", which keeps the logic testable.

### Business rules (in `AlumniService.register`)
1. The student must exist → **404**.
2. The student must have graduated (`graduation_year <= current year`) → **400**.
3. A USER can register only the student record whose e-mail equals their Google e-mail → **403**. ADMIN can register anyone.
4. The student is not already registered → **409**. The alumni e-mail is not used by another alumnus → **409**.
5. Education: joining year ≤ passing year, joining year not in the future, and no duplicate entries → **400**.
6. Organisation: it must exist in the drop-down table, leaving date ≥ joining date, dates not in the future, no duplicates, and at most 3 "currently working" → **400**.
7. Field validation (email format, phone 10–14 digits, required fields, max lengths) → **400** with `fieldErrors`.

The search (`StudentService.searchGraduates`) rejects a future year (**400**, "has not graduated yet") and names shorter than 2 characters. Matching is case-insensitive on first, last, or full name.

## Step 4 – Security: Google OAuth2 + RBAC

- The `spring-boot-starter-oauth2-client` dependency provides the Google OpenID Connect login.
- Flow: React button → `http://localhost:8080/oauth2/authorization/google` → Google login page → Google redirects to `/login/oauth2/code/google` → Spring exchanges the code for tokens → **`RoleMappingOidcUserService`** reads the e-mail → assigns `ROLE_ADMIN` if the e-mail is in `app.security.admin-emails`, otherwise `ROLE_USER` → creates the session (`JSESSIONID` cookie) → redirects to `http://localhost:5173/`.
- RBAC is enforced in **two places**:
  - URL rules in `SecurityConfig`: `/api/admin/**` requires ADMIN, and `/api/**` requires login.
  - `@PreAuthorize` on the controllers.
  - The service additionally checks *ownership* (a USER can only touch their own record).
- REST behaviour: a request without login gets **401 JSON** (not a redirect), and the wrong role gets **403 JSON**.
- **CSRF protection** is on: Spring puts the token in the `XSRF-TOKEN` cookie, and axios automatically sends it back in the `X-XSRF-TOKEN` header.

## Step 5 – Tests

`backend/src/test/.../AlumniRegistrationIntegrationTest.java`: **17 tests, all passing**. They use H2 in-memory with `@WithMockUser` and cover:
- normal flow (search, register own record, admin registers anyone, list)
- every exception flow (future batch, missing or invalid params, invalid body fields, malformed JSON, someone else's record, not graduated, unknown student, duplicate, wrong years/dates, unknown organisation, profile not found)
- RBAC (USER → admin endpoint gives 403; unauthenticated gives 401)
- a POST without a CSRF token is rejected

Run them with `cd backend && mvn test`.

## Step 6 – Frontend (React 18 + Vite) – `frontend/`

| File | Purpose |
|------|---------|
| `vite.config.js` | Dev server on 5173; **proxy `/api` → 8080**, so the browser sees one origin (no CORS, cookies work) |
| `src/api/client.js` | axios instance with CSRF settings; `toApiError()` turns backend errors into `{status, message, fieldErrors}` |
| `src/context/AuthContext.jsx` | Calls `/api/auth/me` and stores the user + role; provides `login()` / `logout()` |
| `src/components/ProtectedRoute.jsx` | Redirects to /login if not logged in; blocks non-admins from admin pages |
| `src/components/Layout.jsx` | Top bar: links, user photo/name, role badge, logout |
| `src/pages/LoginPage.jsx` | "Sign in with Google" button |
| `src/pages/SearchGraduatesPage.jsx` | **Step 1**: graduation year drop-down + name → results table → Register button |
| `src/pages/RegisterAlumniPage.jsx` | **Step 2**: contact info, dynamic education rows, dynamic organisation rows (drop-down + position + dates + "currently working"); client-side validation mirrors the backend; server errors are shown next to the fields |
| `src/pages/AlumniProfilePage.jsx` | Shows the saved profile (`/me` or `/alumni/:id`) |
| `src/pages/AdminAlumniListPage.jsx` | ADMIN: table of all alumni with filter, view, delete |

Validation happens on **both** sides: the frontend for a better user experience, and the backend because it is the real security boundary.

## Step 7 – Verification done

- `mvn test` → 17/17 pass
- `npm run build` → builds with no errors
- The backend started against the real MySQL `academic_erp` (schema validated)
- `GET /api/auth/me` returns `authenticated:false`; `GET /api/organisations` without login returns 401 JSON
- `/oauth2/authorization/google` redirects to accounts.google.com
- **Not yet done:** a real Google login, because it needs my own Google Cloud client ID/secret (see the README, section 2)

## Step 8 – Documents and Git

- `docs/Project_Report.pdf` is the full report, with the GitHub link.
- `docs/Database_Design.pdf` is Deliverable #2 as a single PDF.
- Both are generated from the HTML in `docs/report/` with headless Chrome.
- Pushed to https://github.com/anshuu363/ESDProject (branch `main`). The `.gitignore` excludes secrets, `node_modules`, `target`, and `dist`.

## Step 9 – Real Google OAuth configured (2026-12-07)

- Google Cloud OAuth client ID and secret added to `backend/application-local.properties`, which git ignores. Verified: `/oauth2/authorization/google` redirects to Google with my real client_id and redirect URI `http://localhost:8080/login/oauth2/code/google`.
- `app.security.admin-emails` set to my **admin** Gmail, so that account gets ROLE_ADMIN.
- In the local DB, ran `UPDATE students SET email='<normal-user gmail>' WHERE student_id=1;`, so my **normal-user** Gmail owns Aarav Sharma (MT2021001, graduated 2023) and can register itself.
- The real Gmail addresses are kept out of git on purpose. The committed `insert_alumni_data.sql` still has the dummy `alumni.user.demo@gmail.com`, so after re-running the insert script, the UPDATE above must be run again.

## Step 10 – End-to-end test with real Google login (2026-12-07)

- Logged in with the normal-user Gmail via Google OAuth, searched 2023 + "aar", and registered Aarav Sharma (MT2021001).
- Verified in MySQL:
  - a new `alumni` row (id 2, student_id 1)
  - a new `alumni_education` row (M.Tech, IIITB, 2021–2023) linked to alumni_id 2
- Result: the full stack works with real Google OAuth: browser → React → Spring Security (Google) → service → JPA → MySQL.
- Reset for a fresh demo: re-run create → alter → insert scripts, then run the `UPDATE students SET email=...` from Step 9 again.

## Step 11 – Viva preparation guide (2026-12-10)

- Added `docs/VIVA_GUIDE.md` (kept **local only**: git-ignored and not on GitHub). It traces one request end-to-end, explains every file and annotation and why it matters, and lists likely viva questions with answers plus a 60-second demo script.

---

## What I must do before the demo
1. Create the Google OAuth client (README, section 2) and put the id/secret in `backend/application-local.properties`.
2. Set `app.security.admin-emails=<my admin gmail>`.
3. `UPDATE students SET email='<my normal gmail>' WHERE student_id=1;` so the normal user owns a graduated record.
4. Add both Gmail accounts as **Test users** on the Google consent screen.

## Demo script (Deliverable #3)
1. **OAuth, ADMIN:** log in with the admin Gmail → "ADMIN" badge → "All Alumni" tab is visible.
2. **Normal flow:** search 2023 + "aar" → Aarav Sharma → Register → contact info + 1 education (MBA, IIM-B, 2023–2025) + 1 organisation (Google India, SDE, currently working) → success → profile page.
3. **Exception flows:**
   - Search 2027 + "vik" → "Batch of 2027 has not graduated yet".
   - Search 2023 + "riya" → shows "Registered"; registering again gives 409.
   - On the form, enter phone "123" → field error.
   - Leaving date before joining date → error.
   - Passing year before joining year → error.
   - As a USER, try another person's record → "Not your record" (and 403 from the API).
   - As a USER, open `/admin/alumni` → Access denied.
   - Stop MySQL or the backend → "Cannot reach the server" message, not a crash.
4. **OAuth, USER:** log out → log in with the normal Gmail → "USER" badge, no admin tab.

## Where to change things (viva question "d")

| If you want to… | Change these places |
|-----------------|---------------------|
| Add a new field to Alumni (e.g. LinkedIn URL) | ① `alter_alumni_tables.sql` (ADD COLUMN) ② `entity/Alumni.java` ③ `dto/AlumniRegistrationRequest.java` + validation ④ `dto/AlumniResponse.java` ⑤ `mapper/AlumniMapper.java` ⑥ `RegisterAlumniPage.jsx` (input + validate) ⑦ `AlumniProfilePage.jsx` (display) |
| Change a business rule (e.g. max "currently working") | `service/AlumniService.java` → `validateOrganisations()` (+ the mirror in `RegisterAlumniPage.jsx` `validate()`) |
| Change who is admin | `app.security.admin-emails` in `application-local.properties` (no code change) |
| Add a new role (e.g. FACULTY) | `security/Roles.java`, `RoleMappingOidcUserService.resolveRole()`, `SecurityConfig` URL rules / `@PreAuthorize`, frontend `AuthContext` + `ProtectedRoute` |
| Add a new endpoint | Controller method → Service method → (Repository query) → DTO → `api/client.js` → page |
| Change an error message / status code | Throw the right custom exception in the Service; mapping is in `exception/GlobalExceptionHandler.java` |
| Change the search (e.g. also by roll number) | `StudentRepository.searchGraduates` JPQL, `StudentController` param, `SearchGraduatesPage.jsx` |
| Add a new organisation to the drop-down | `INSERT INTO organisations ...` (use case 8.1 would add a UI for it) |
| Change DB connection | `application.properties` / `application-local.properties` |
