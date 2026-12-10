# Academic ERP – Alumni Registration (Use Case 8.2)

ESD (CSE513B) mini project: **Spring Boot 3 + React (Vite) + MySQL**, with **Google OAuth2 login** and **RBAC** (Admin / Normal User).

GitHub: https://github.com/anshuu363/ESDProject

> **Use case 8.2 – Alumni Registration:** Allow alumni registration by searching for graduation year and name of the alumni. Also add further details such as contact information, further educational qualifications, and all organisations (drop-down select) worked/working for, along with positions.

## Folder structure

```
ESDProject/
├── backend/            Spring Boot REST API (Java 21, Maven)
├── frontend/           React + Vite single-page app
├── database/           create_alumni_tables.sql, alter_alumni_tables.sql, insert_alumni_data.sql
└── docs/
    ├── Project_Report.pdf      final project report (includes database design)
    ├── Database_Design.pdf     Deliverable #2 as a single PDF
    ├── PROJECT_NOTES.md        step-by-step log of everything that was built
    ├── VIVA_GUIDE.md           code walkthrough + likely viva questions
    ├── report/                 HTML sources used to generate the PDFs
    └── reference/              assignment PDFs + UML given by the course
```

## Roles

| Role | Who | What they can do |
|------|-----|------------------|
| **ADMIN** | Outreach department employee (e-mail listed in `app.security.admin-emails`) | Search any graduate, register **any** graduate as alumni, view all alumni, view any profile, delete a wrong registration |
| **USER**  | Any other Google account (the alumnus) | Search graduates, register **only their own** student record (student e-mail must equal the Google e-mail), view own profile |

## 1. Database setup (MySQL 8+)

```bash
mysql -u root -p < database/create_alumni_tables.sql
mysql -u root -p < database/alter_alumni_tables.sql
mysql -u root -p < database/insert_alumni_data.sql
```

## 2. Google OAuth setup (one-time)

1. Open https://console.cloud.google.com and create a project (for example, *ESD Alumni*).
2. **APIs & Services → OAuth consent screen** → *External* → fill in the app name and support e-mail → scopes `openid`, `email`, `profile`.
   Under **Test users**, add **both** Gmail accounts (the admin one and the normal-user one).
3. **APIs & Services → Credentials → Create credentials → OAuth client ID → Web application**
   - Authorized JavaScript origins: `http://localhost:5173`, `http://localhost:8080`
   - Authorized redirect URI: `http://localhost:8080/login/oauth2/code/google`
4. Copy `backend/application-local.properties.example` to `backend/application-local.properties` (git-ignored) and fill in:
   - the MySQL user and password
   - the Google client id and secret
   - `app.security.admin-emails=<your admin gmail>`
5. Make the normal-user Gmail the owner of a graduated student record:
   ```sql
   UPDATE academic_erp.students SET email = '<your normal-user gmail>' WHERE student_id = 1;
   ```

## 3. Run

```bash
# terminal 1 – backend on http://localhost:8080
cd backend && mvn spring-boot:run

# terminal 2 – frontend on http://localhost:5173
cd frontend && npm install && npm run dev
```

Open http://localhost:5173 and click **Sign in with Google**.

## 4. Tests

```bash
cd backend && mvn test     # 17 integration tests (H2 in-memory): normal flow, exception flows, RBAC, CSRF
```

## REST API

| Method | URL | Role | Purpose |
|--------|-----|------|---------|
| GET | `/api/auth/me` | public | Logged-in user + role |
| POST | `/api/auth/logout` | any | Logout |
| GET | `/api/students/graduates?year=&name=` | USER, ADMIN | Search graduates by year + name |
| GET | `/api/students/{id}` | USER, ADMIN | Student summary for the form |
| GET | `/api/organisations` | USER, ADMIN | Organisation drop-down |
| POST | `/api/alumni` | USER (own record), ADMIN | Register alumni |
| GET | `/api/alumni/me` | USER, ADMIN | Own alumni profile |
| GET | `/api/alumni/{id}` | ADMIN, or the owner | View a profile |
| GET | `/api/admin/alumni` | ADMIN | List all alumni |
| DELETE | `/api/admin/alumni/{id}` | ADMIN | Delete a registration |
