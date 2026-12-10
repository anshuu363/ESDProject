# Viva Guide – how the code works and why each part matters

Project: Academic ERP – **Use case 8.2 Alumni Registration** · Anshuman Joshi (MT2026009)
Repo: https://github.com/anshuu363/ESDProject

How to use this guide: read **Part 1** first, which follows one request through the whole system. Then go to the part for whichever layer the examiner asks about. **Part 9** lists likely viva questions with short answers.

---

## Part 0 – The big picture in 30 seconds

```
Browser (React, port 5173)
   │  /api/...  (Vite proxy forwards to 8080)
   ▼
Spring Boot (port 8080)
   SecurityFilterChain  → is the user logged in? which role? valid CSRF token?
   Controller           → receives HTTP, validates input (@Valid), checks role (@PreAuthorize)
   Service              → business rules, transaction (@Transactional)
   Repository           → talks to the DB using JPA / JPQL
   Entity               → Java class mapped to a table
   ▼
MySQL (academic_erp, 7 tables)

Google OAuth  ← login happens here; Spring gets the user's e-mail, decides ADMIN or USER
```

**Why layers?** Each layer has one job (*separation of concerns*):
- You can change the database without touching controllers.
- You can change the UI without touching business rules.
- Each layer can be tested separately.

This is the "design covered in class".

---

## Part 1 – Follow one request end-to-end: "Register Aarav as alumni"

This is the most important thing to be able to explain.

1. **React form** – [RegisterAlumniPage.jsx](../frontend/src/pages/RegisterAlumniPage.jsx)
   - The user fills in the form and clicks *Register as alumni*.
   - `validate(form)` runs first, in the browser. If, for example, the phone has only 3 digits, an error shows immediately and **no request is sent**.
   - If everything is valid, the page builds a JSON `payload` and calls `api.registerAlumni(payload)`.

2. **axios client** – [client.js](../frontend/src/api/client.js)
   - Sends `POST /api/alumni` with the JSON body.
   - The browser automatically attaches the `JSESSIONID` cookie, which proves you are logged in.
   - axios copies the `XSRF-TOKEN` cookie into the `X-XSRF-TOKEN` header, which is the CSRF protection.

3. **Vite proxy** – [vite.config.js](../frontend/vite.config.js)
   - Forwards `/api/...` from port 5173 to `localhost:8080`.
   - To the browser, everything appears to come from one origin, so cookies work and no CORS setup is needed.

4. **Spring Security filter chain** – [SecurityConfig.java](../backend/src/main/java/com/esd/erp/config/SecurityConfig.java). Before any controller runs, it checks:
   - Is there a valid session? If not → **401 JSON**.
   - Does `/api/**` require login? Yes, and the user is logged in.
   - Does the CSRF header match the cookie? If not → **403**.

5. **Controller** – [AlumniController.java](../backend/src/main/java/com/esd/erp/controller/AlumniController.java) `register(...)`
   - `@PreAuthorize("hasAnyRole('USER','ADMIN')")` checks the role.
   - `@Valid @RequestBody AlumniRegistrationRequest` makes Jackson convert the JSON into a Java record, then runs the Bean Validation annotations (`@Email`, `@Pattern`, `@NotBlank`, …). If any fail → `MethodArgumentNotValidException` → **400 with fieldErrors**.
   - It calls `alumniService.register(request, CurrentUser.from(authentication))`.

6. **Service** – [AlumniService.java](../backend/src/main/java/com/esd/erp/service/AlumniService.java) `register(...)`. It is marked `@Transactional`, so it is all-or-nothing:
   1. Load the student → if missing, `ResourceNotFoundException` (404).
   2. Check the student has graduated → if not, `BusinessValidationException` (400).
   3. If the caller is a USER, the student e-mail must equal their Google e-mail → if not, `ForbiddenOperationException` (403).
   4. Check the student is not already registered and the e-mail is not taken → if either fails, `DuplicateResourceException` (409).
   5. Validate the education rows and organisation rows (400 on failure).
   6. The mapper builds the `Alumni` entity with its children, then `alumniRepository.save(alumni)` runs once.

7. **Repository + JPA/Hibernate** – Hibernate generates `INSERT INTO alumni …`, then, because of `cascade = ALL`, inserts every `alumni_education` and `alumni_organisation` row. Everything runs in **one transaction**: if anything throws, everything is rolled back.

8. **Response** – The saved entity becomes an `AlumniResponse` DTO through the mapper. Jackson turns it into JSON with HTTP **201 Created**.

9. **React** gets the response and navigates to `/alumni/{id}`, which shows "Alumni registered successfully".

If anything fails at any step, the exception travels up to **GlobalExceptionHandler**. It turns the exception into JSON `{status, message, fieldErrors}`, and React's `ErrorAlert` displays it.

---

## Part 2 – Database layer (`database/*.sql`)

| File | What it does | Why it matters |
|------|--------------|----------------|
| `create_alumni_tables.sql` | Creates DB `academic_erp`, drops old tables (children first), creates the 7 tables with only primary keys | Re-runnable; matches deliverable 2(c) naming |
| `alter_alumni_tables.sql` | Adds UNIQUE, CHECK, FOREIGN KEY constraints and an index | Constraints are kept separate so tables can be created or loaded in any order (best practice from class) |
| `insert_alumni_data.sql` | Seed data: domains, specialisations, 12 students, 8 organisations, 1 pre-registered alumnus | Gives demo data for the normal flow **and** the exception flows (a 2027 batch, an already-registered Riya) |

Key constraint choices to explain:
- `alumni.student_id UNIQUE`: one student can become alumni **only once** (a 1 : 0..1 relationship).
- `ON DELETE CASCADE` on education and organisation rows → alumni: they are *parts* of the alumni (composition), so deleting the alumni deletes them.
- `ON DELETE RESTRICT` on alumni_organisation → organisations: you cannot delete an organisation that someone still worked at.
- `CHECK (joining_year <= passing_year)` and `CHECK (leaving_date IS NULL OR leaving_date >= joining_date)`: the database protects itself even if someone bypasses the app.
- Index on `students.graduation_year`: the search filters on it, so lookups are faster.
- `leaving_date NULL` means "currently working".
- `students.placement_id` is kept from the UML but has no FK, because the Placement table is out of scope.

**OR mapping summary:**
- Each class becomes a table.
- A many-to-one relationship becomes an FK on the "many" side.
- A 1:0..1 relationship becomes an FK plus UNIQUE.
- Composition becomes an FK with CASCADE.
- The M:N relationship between Alumni and Organisation, which has its own attributes (position, dates), becomes the associative table `alumni_organisation`.

---

## Part 3 – Backend configuration

### [pom.xml](../backend/pom.xml) – dependencies
| Dependency | Why |
|-----------|-----|
| `spring-boot-starter-web` | REST controllers, embedded Tomcat, Jackson (JSON) |
| `spring-boot-starter-data-jpa` | Hibernate ORM + Spring Data repositories |
| `spring-boot-starter-validation` | `@NotBlank`, `@Email`, `@Pattern` … (Bean Validation) |
| `spring-boot-starter-security` + `oauth2-client` | Login with Google, roles, CSRF |
| `mysql-connector-j` | JDBC driver for MySQL |
| `lombok` | Generates getters, setters and constructors (less boilerplate) |
| `spring-boot-starter-test`, `spring-security-test`, `h2` | Tests with an in-memory DB and fake logged-in users |

### [application.properties](../backend/src/main/resources/application.properties)
- `spring.config.import=optional:file:./application-local.properties` loads secrets (DB password, Google client secret, admin e-mails) from a **git-ignored** file. **Secrets never go to GitHub.**
- `spring.jpa.hibernate.ddl-auto=validate`: Hibernate does **not** create tables. It only checks that the entities match the tables made by the SQL scripts. If they don't match, the app refuses to start. This is why the SQL scripts are the single source of the schema.
- `spring.jpa.open-in-view=false`: the DB session closes when the service method ends. This forces us to load everything needed inside the service (using `JOIN FETCH`), which is cleaner and avoids hidden queries.
- `app.security.admin-emails`: the list of e-mails that get the ADMIN role. Changing admins needs **no code change**.

### [AppConfig.java](../backend/src/main/java/com/esd/erp/config/AppConfig.java)
- Provides a `Clock` bean in the Asia/Kolkata time zone.
- Services ask the clock for the "current year" instead of calling `Year.now()` directly, so tests could fix the date. This is *dependency injection* used for testability.

---

## Part 4 – Entities (`entity/`) – the ORM mapping

Each class equals one table. Annotations you must know:

| Annotation | Meaning |
|-----------|---------|
| `@Entity` | This class is managed by JPA |
| `@Table(name="students")` | Table name |
| `@Id` + `@GeneratedValue(strategy = IDENTITY)` | Primary key, generated by MySQL `AUTO_INCREMENT` |
| `@Column(name="first_name", nullable=false, length=50)` | Column mapping (Java camelCase ↔ SQL snake_case) |
| `@ManyToOne(fetch = LAZY)` + `@JoinColumn(name="domain")` | FK column; *LAZY* = the related object is loaded only when needed |
| `@OneToOne` + `@JoinColumn(unique = true)` | Alumni → Student (1 : 0..1) |
| `@OneToMany(mappedBy="alumni", cascade=ALL, orphanRemoval=true)` | Alumni owns its education and organisation rows |
| `@OrderBy("joiningDate ASC")` | Children come back sorted |

Files:
- **Student, Domain, Specialisation** – read-only data for the search. `Student.getFullName()` is a small helper.
- **Organisation** – the dropdown values.
- **Alumni** – the *aggregate root*. Its helper methods `addEducation()` and `addOrganisation()` set **both sides** of the relationship (`child.setAlumni(this)` and adding the child to the list). Without that, Hibernate would save the child with a null FK.
- **AlumniEducation, AlumniOrganisation** – the child rows (`@ManyToOne` back to Alumni). AlumniOrganisation also has `@ManyToOne Organisation`.

**Why `@Getter @Setter` and not Lombok `@Data`?** `@Data` generates `equals`, `hashCode` and `toString` from every field. With two-way relationships (Alumni ↔ AlumniEducation), `toString` would call itself forever, and `hashCode` would load lazy collections. That is a known JPA pitfall.

---

## Part 5 – Repositories (`repository/`)

These extend `JpaRepository<Entity, IdType>`, which gives `save`, `findById`, `findAll`, `delete`, … for free, with **no implementation needed**. Spring generates it at runtime.

| Method | Kind | Purpose |
|-------|------|---------|
| `StudentRepository.searchGraduates(year, name)` | `@Query` JPQL | **The core of 8.2's search.** `WHERE graduationYear = :year AND (first name LIKE %name% OR last name LIKE … OR full name LIKE …)`, case-insensitive. `LEFT JOIN FETCH` loads domain and specialisation in the same query. |
| `StudentRepository.findWithDetailsById` | JPQL + fetch | Student + domain + specialisation in one query |
| `AlumniRepository.existsByStudentStudentId` | *Derived query*: Spring reads the method name | Is this student already registered? |
| `AlumniRepository.existsByEmailIgnoreCase` | Derived query | Is this alumni e-mail already taken? |
| `AlumniRepository.findRegisteredStudentIds(ids)` | JPQL `IN` | For the search results: **one** query tells which students are already registered. This avoids the *N+1 problem*, where each result would need its own query. |
| `AlumniRepository.findByLoginEmail(email)` | JPQL | Finds the profile for the logged-in Google user ("My Alumni Profile") |
| `OrganisationRepository.findAllByOrderByNameAsc` | Derived query | Dropdown values, sorted A–Z |

**JPQL vs SQL:** JPQL queries *entities and fields* (`Student s`, `s.graduationYear`), not tables and columns, and Hibernate translates it into MySQL SQL. **Parameters (`:year`) prevent SQL injection.**

---

## Part 6 – DTOs, Mapper, Services

### DTOs (`dto/`) – Java `record`s
**Why not return entities directly?** There are four reasons:
1. The API shape stays independent of the DB shape.
2. We control exactly what is exposed.
3. Lazy-loading and infinite-recursion JSON problems are avoided.
4. Validation rules live on the input objects.

- `AlumniRegistrationRequest` – the input. Its annotations:
  - `@NotNull @Positive studentId`
  - `@Email email`
  - `@Pattern("^\+?[0-9]{10,14}$") contactNumber`
  - `@Size(max=10) List<@Valid AlumniEducationRequest>` – `@Valid` on the list items means each item is validated too.
- `AlumniEducationRequest` – `@Min(1950) @Max(2100)` on the years.
- `AlumniOrganisationRequest` – `@PastOrPresent` on both dates; a null `leavingDate` means currently working.
- `AlumniResponse` – nested records for StudentInfo, Education and Work, and a computed `currentlyWorking` flag.
- `StudentSearchResponse` – one search row, including the `alreadyRegistered` flag.
- `ErrorResponse` – the single error format for the whole API.

### Mapper – [AlumniMapper.java](../backend/src/main/java/com/esd/erp/mapper/AlumniMapper.java)
- Converts DTO → Entity and Entity → DTO, and trims or lower-cases input.
- Keeping this in one place means controllers and services stay clean, and if a field is added, the conversion changes in one file.

### Services (`service/`) – **where the business rules live**
- **StudentService.searchGraduates**:
  - rejects a future year with 400 "Batch of 2027 has not graduated yet";
  - rejects a name shorter than 2 characters;
  - otherwise runs the search, then the batch "already registered" lookup.
- **AlumniService.register**: the 6 steps from Part 1. Points worth naming:
  - Organisations are loaded with **one** `findAllById(ids)` call, and any unknown id gives a clear 400.
  - Duplicate rows in the same request are rejected.
  - At most 3 "currently working" entries are allowed.
  - Passing year may be at most 7 years ahead (for an ongoing PhD, for example).
- **AlumniService.getById**: ADMIN sees anything; a USER sees only their own profile (**data-level authorisation**).
- **getMyProfile, getAll, delete**: simple; a missing record → 404.
- `@Transactional(readOnly = true)` on read methods is a hint to Hibernate and the DB that no writes will happen, which is faster and safer.

**Why put rules in the service and not the controller?** The service is the reusable core. Another controller, a batch job or a test can call it and the same rules always apply.

---

## Part 7 – Controllers, exceptions, security

### Controllers (`controller/`)
| Controller | Endpoints | Notes |
|-----------|-----------|-------|
| AuthController | `GET /api/auth/me` | Public. Returns `authenticated:false`, or the e-mail, name, picture and role. React calls it on start-up. |
| StudentController | `GET /api/students/graduates?year&name`, `GET /api/students/{id}` | `@Validated` on the class enables validation of `@RequestParam` and `@PathVariable` |
| OrganisationController | `GET /api/organisations` | Dropdown |
| AlumniController | `POST /api/alumni` (201), `GET /api/alumni/me`, `GET /api/alumni/{id}` | `@PreAuthorize`, `@Valid` |
| AdminAlumniController | `GET /api/admin/alumni`, `DELETE /api/admin/alumni/{id}` (204) | Class-level `@PreAuthorize("hasRole('ADMIN')")` |

Controllers are **thin**: they take the HTTP input, validate it, call the service, and return the result.

### Exceptions (`exception/`)
Four custom exceptions, each meaning one HTTP status:

| Exception | Status |
|-----------|--------|
| `ResourceNotFoundException` | 404 |
| `DuplicateResourceException` | 409 |
| `BusinessValidationException` | 400 |
| `ForbiddenOperationException` | 403 |

**[GlobalExceptionHandler](../backend/src/main/java/com/esd/erp/exception/GlobalExceptionHandler.java)** (`@RestControllerAdvice`) catches exceptions thrown from **any** controller and turns them into `ErrorResponse` JSON. It also handles Spring's built-in exceptions:

| Exception | Cause | Status |
|-----------|-------|--------|
| `MethodArgumentNotValidException` | Invalid body | 400 + fieldErrors |
| `HandlerMethodValidationException` | Invalid params | 400 |
| `MissingServletRequestParameterException` | Missing parameter | 400 |
| `MethodArgumentTypeMismatchException` | `year=abc` | 400 |
| `HttpMessageNotReadableException` | Broken JSON | 400 |
| `AccessDeniedException` | Wrong role | 403 |
| `DataIntegrityViolationException` | DB unique race | 409 |

The last handler, `Exception.class` → 500, is only for *truly unexpected* bugs; it logs the stack trace and sends the client a generic message. **This is how we meet deliverable 1(f): "expected errors should not result in a 500".**

### Security (`config/SecurityConfig.java`, `security/`)

**SecurityFilterChain**, rule by rule:
- `/api/auth/me`, `/oauth2/**`, `/login/**` → public (needed to log in).
- `/api/admin/**` → `hasRole("ADMIN")`.
- `/api/**` → must be logged in.
- `oauth2Login(...)`:
  - uses our `RoleMappingOidcUserService`;
  - after login, redirects to the React app;
  - on failure, redirects to `/login?error=oauth`.
- `logout` at `POST /api/auth/logout` invalidates the session and deletes the cookie.
- `csrf`:
  - `CookieCsrfTokenRepository.withHttpOnlyFalse()` puts the token in an `XSRF-TOKEN` cookie that JavaScript **can read**, so axios can send it back in a header.
  - `CsrfCookieFilter` makes sure the cookie is always issued.
- `exceptionHandling`: for `/api/**`, return **401 JSON** instead of redirecting to Google, and return **403 JSON** for a wrong role. A REST API should answer with status codes, not HTML redirects.

**[RoleMappingOidcUserService](../backend/src/main/java/com/esd/erp/security/RoleMappingOidcUserService.java)** is the **RBAC heart**:
- Google returns the user's ID token and profile.
- We check that the e-mail is verified.
- If the e-mail is in `app.security.admin-emails`, the user gets `ROLE_ADMIN`; otherwise `ROLE_USER`.
- We build a `DefaultOidcUser` with `"email"` as the principal name, so `authentication.getName()` returns the e-mail everywhere.

**CurrentUser** is a small record `(email, admin)` made from the `Authentication`, so services don't depend on Spring Security classes.
**Roles** holds the role-name constants.

**RBAC works at 3 levels:**
1. URL rules.
2. `@PreAuthorize` on methods.
3. Ownership checks in the service.

The React route guards are only for user experience; **the backend is the real gatekeeper**.

**OAuth flow (say this in the demo):**
1. Click → `/oauth2/authorization/google` → Google login page.
2. Google redirects to `/login/oauth2/code/google?code=…`.
3. Spring exchanges the *code* for tokens, server-to-server, using the client secret.
4. Our service assigns the role.
5. A session is created and the `JSESSIONID` cookie is set.
6. Redirect to `localhost:5173`.

This is the **Authorization Code flow**, the secure one: the client secret never reaches the browser.

---

## Part 8 – Frontend (`frontend/src`)

| File | What / why |
|------|-----------|
| `main.jsx` | Mounts React; wraps the app in `BrowserRouter` (URLs) and `AuthProvider` (logged-in user) |
| `App.jsx` | **All routes in one place**: `/login`, `/`, `/register/:studentId`, `/me`, `/alumni/:id`, `/admin/alumni`, `*` → 404 |
| `api/client.js` | One axios instance (base `/api`, cookies, CSRF names) and **every** API call as a function. `toApiError()` turns any failure, including "server down", into `{status, message, fieldErrors}`. |
| `context/AuthContext.jsx` | React Context: calls `/api/auth/me` once and shares `user`, `isAdmin`, `login()` (full-page redirect to Google via the backend) and `logout()` with every component |
| `components/ProtectedRoute.jsx` | Not logged in → go to `/login`; admin-only page and not admin → "Access denied" |
| `components/Layout.jsx` | Top bar: nav links (the *All Alumni* link is shown only to admins), Google photo and name, role badge, logout |
| `components/ErrorAlert.jsx` | Shows the server message and the list of field errors |
| `pages/LoginPage.jsx` | Google button; shows an error if `?error` is in the URL |
| `pages/SearchGraduatesPage.jsx` | **Step 1 of 8.2**: year dropdown (2000 → current year) + name → table. The Register button appears only if the student is not registered **and** (you are admin **or** the record is yours); otherwise it shows "Not your record". |
| `pages/RegisterAlumniPage.jsx` | **Step 2 of 8.2**: loads the student and the organisation dropdown in parallel (`Promise.all`); contact fields; **dynamic rows** (add/remove) for education and organisations; "Currently working" checkbox hides the leaving date; client `validate()` mirrors the backend; server `fieldErrors` are shown under the matching inputs |
| `pages/AlumniProfilePage.jsx` | Shows a profile (`/me` or by id), with a success banner after registration |
| `pages/AdminAlumniListPage.jsx` | Admin table with a text filter, View, and Delete (with a confirm dialog) |
| `styles.css` | Plain CSS, with no UI library to explain |

**React concepts to know:**
- `useState` holds component data, such as form fields, results and errors.
- `useEffect` runs code after render, used here to load data when the page opens.
- Context avoids passing `user` through every component.
- `useParams` reads `:studentId` from the URL; `useNavigate` changes page from code.
- *Controlled inputs*: `value={form.email}` plus `onChange` means React state is the single source of truth.

**Why validate on both sides?**
- The frontend checks give instant feedback, so the user gets a better experience.
- Anyone can bypass the browser, for example with curl or Postman, so the backend must check again.

---

## Part 9 – Tests

[AlumniRegistrationIntegrationTest.java](../backend/src/test/java/com/esd/erp/AlumniRegistrationIntegrationTest.java) has **17 tests**. Run them with `mvn test`.

How the tests are set up:
- `@SpringBootTest` + `@AutoConfigureMockMvc` start the whole app in memory and send fake HTTP requests.
- They use **H2** instead of MySQL: test properties use `ddl-auto=create-drop` and `NON_KEYWORDS=YEAR`, because `year` is a reserved word in H2.
- `@WithMockUser(username="user@test.com", roles="USER")` pretends someone is logged in, so tests don't need Google.
- `.with(csrf())` adds a valid CSRF token; one test leaves it out to prove the request is rejected.

What they cover:
- **Normal flows**: search, a user registering their own record, an admin registering anyone.
- **Every exception flow**: 400, 403, 404, 409.
- **RBAC**: 401 when not logged in.

---

## Part 10 – Likely viva questions (short answers)

**Q: What is your use case?**
8.2 Alumni Registration. Search a graduate by graduation year + name, then register them with contact info, further education, and organisations (from a dropdown) with positions.

**Q: Which tables and why only these?**
Students, Domains and Specialisation are used for the search. Alumni, Alumni_Education, Alumni_Organisation and Organisations store the registration. Deliverable 2(a) says to include only the classes relevant to the functionality.

**Q: Where is the Admin vs User decision made?**
`RoleMappingOidcUserService.loadUser`, based on `app.security.admin-emails`.

**Q: What can each role do?**
- ADMIN registers anyone, lists all alumni, and deletes registrations.
- USER registers only their own record (student e-mail = Google e-mail) and sees only their own profile.

**Q: How do you prevent a USER from registering someone else?**
Three layers:
- The UI hides the button.
- The service checks e-mail ownership and returns 403.
- Admin endpoints are protected by both URL rules and `@PreAuthorize`.

**Q: What happens if the same student is registered twice?**
- The service checks `existsByStudentStudentId` → 409.
- If two requests race, the DB `UNIQUE(student_id)` constraint catches it, and the handler maps it to 409.

**Q: How do you avoid a 500 for expected errors?**
Custom exceptions plus `@RestControllerAdvice GlobalExceptionHandler`, which maps every expected case to 400/401/403/404/409 with a clear message.

**Q: What is `@Transactional` and why is it on register?**
All DB writes in the method commit together, or are all rolled back together. We never end up with an alumni row without its education rows.

**Q: What does `cascade = CascadeType.ALL, orphanRemoval = true` do?**
- Saving or deleting Alumni also saves or deletes its education and organisation rows.
- Removing a child from the list deletes it from the DB.

**Q: LAZY vs EAGER?**
- LAZY loads the related entity only when accessed.
- We use LAZY everywhere, plus `JOIN FETCH` in queries where we know we need the data. That gives fewer unnecessary queries and no surprises.

**Q: What is the N+1 problem and where did you avoid it?**
- It means 1 query for a list, then 1 extra query per row.
- We avoided it with `JOIN FETCH` in the search query.
- `findRegisteredStudentIds(ids)` checks all results in one query.
- `findAllById(ids)` loads all organisations in one query.

**Q: Why DTOs?**
They decouple the API from the DB, control what is exposed, carry validation, and avoid JSON recursion and lazy-loading errors.

**Q: Why `ddl-auto=validate`?**
The schema is owned by the versioned SQL scripts (deliverable 2c). Hibernate only verifies that the entities match, and the app won't start on a mismatch.

**Q: Why are constraints in a separate alter script?**
Best practice from class:
- Tables can be created and data loaded without worrying about FK order.
- Constraints can be changed independently.
- Each script stays focused on a single concern.

**Q: Explain the OAuth flow.**
It is the Authorization Code flow: browser → Google login → code returned to the backend → backend exchanges the code for tokens using the client secret → role assigned → session cookie → redirect to React.

**Q: Why is the client secret safe?**
- It sits only in the git-ignored `application-local.properties`.
- It is used only server-to-server, so it never reaches the browser.

**Q: What is CSRF and how did you handle it?**
- CSRF is when another website tricks your logged-in browser into sending a request.
- Spring issues a random token in a cookie. Our JavaScript must copy it into a header.
- Another website cannot read our cookie, so it cannot forge the header.

**Q: Why the Vite proxy?**
- React (5173) and Spring (8080) are different origins.
- The proxy makes API calls same-origin, so session and CSRF cookies work without CORS configuration.

**Q: How is the photograph stored?**
As a file path in `photograph_path`, not as a BLOB, following the use-case rule.

**Q: Why is `placement_id` there without an FK?**
It is in the UML, but the Placement table is outside 8.2's scope, so the column is kept without a constraint.

**Q: How do you know your code works?**
- 17 automated integration tests.
- The app starts against MySQL with schema validation.
- A manual end-to-end test with real Google login inserted rows in MySQL.

**Q: How would you add feature X?** (deliverable 3d)
See the "Where to change things" table in [PROJECT_NOTES.md](PROJECT_NOTES.md). The pattern is: SQL (alter) → Entity → DTO + validation → Mapper → Service rule → Controller endpoint → `api/client.js` → page/route.

Example – add a LinkedIn URL to Alumni:
1. `ALTER TABLE alumni ADD COLUMN linkedin_url VARCHAR(255);`
2. `private String linkedinUrl;` with `@Column` in `Alumni.java`.
3. `@Pattern`/`@Size String linkedinUrl` in `AlumniRegistrationRequest`, and add it to `AlumniResponse`.
4. Set and read it in `AlumniMapper`.
5. Add an input and validation in `RegisterAlumniPage.jsx`, and display it in `AlumniProfilePage.jsx`.
6. Add a test.

**Q: What would you improve?**
- Use case 8.3 (alumni update their own details).
- Pagination on the admin list.
- Store admins in a DB table instead of a property.
- Run the tests against MySQL with Testcontainers.
- Deploy with HTTPS.

---

## Part 11 – 60-second demo script

1. Show the GitHub repo, the folders, and the SQL scripts in order (create → alter → insert).
2. Log in as the **USER** Gmail → USER badge → search **2023 + "aar"** → Register → add 1 education + 1 organisation → profile page. Show the new rows in MySQL (`SELECT * FROM alumni;`).
3. Exception flows:
   - **2027 + "vik"** → not graduated.
   - **2023 + "riya"** → already registered.
   - Bad phone or e-mail → field errors.
   - Leaving date before joining date → error.
   - `/admin/alumni` as USER → Access denied.
4. Log out and log in as the **ADMIN** Gmail → ADMIN badge → All Alumni → view and delete.
5. Open a file and explain, using Part 1 above.

> Before the demo, reset the data: re-run create → alter → insert, then
> `UPDATE students SET email='<normal-user gmail>' WHERE student_id=1;`
