"""
Builds docs/report/report.html and docs/report/database_design.html.
The SQL scripts are embedded straight from /database, so the report always
matches the code. PDFs are then printed with headless Chrome (see build.sh).
"""
import html
import pathlib
from datetime import date

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = pathlib.Path(__file__).resolve().parent
REPO = "https://github.com/anshuu363/ESDProject"
AUTHOR = "Anshuman Joshi"
ROLL_NO = "MT2026009"
TODAY = date.today().strftime("%d %B %Y")


def sql(name):
    return html.escape((ROOT / "database" / name).read_text())


# ----------------------------------------------------------------- class diagram (SVG)
CLASSES = {
    "Domain": (20, 20, 200, ["program : String", "batch : String", "capacity : int", "qualification : String"]),
    "Specialisation": (20, 330, 200, ["code : String {unique}", "name : String", "description : String",
                                      "year : int", "creditsRequired : int"]),
    "Student": (290, 110, 230, ["rollNumber : String {unique}", "firstName : String", "lastName : String",
                                "email : String {unique}", "photographPath : String", "cgpa : decimal",
                                "totalCredits : int", "graduationYear : int"]),
    "Alumni": (590, 150, 190, ["email : String {unique}", "contactNumber : String"]),
    "AlumniEducation": (840, 20, 210, ["degree : String", "collegeName : String", "joiningYear : int",
                                       "passingYear : int", "address : String"]),
    "AlumniOrganisation": (840, 330, 210, ["position : String", "joiningDate : Date",
                                           "leavingDate : Date [0..1]"]),
    "Organisation": (590, 450, 190, ["name : String {unique}", "address : String"]),
}
HEAD, LINE = 26, 17


def box_h(attrs):
    return HEAD + 8 + LINE * len(attrs) + 6


def class_svg():
    parts = []
    for name, (x, y, w, attrs) in CLASSES.items():
        h = box_h(attrs)
        parts.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" class="cls"/>')
        parts.append(f'<rect x="{x}" y="{y}" width="{w}" height="{HEAD}" class="cls-head"/>')
        parts.append(f'<text x="{x + w / 2}" y="{y + 18}" class="cls-name">{name}</text>')
        for i, a in enumerate(attrs):
            parts.append(f'<text x="{x + 10}" y="{y + HEAD + 20 + i * LINE}" class="cls-attr">{html.escape(a)}</text>')

    def line(x1, y1, x2, y2, m1, m2, label=None, diamond=False):
        s = [f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" class="assoc"/>']
        if diamond:  # filled composition diamond at (x1,y1) pointing towards (x2,y2)
            import math
            ang = math.atan2(y2 - y1, x2 - x1)
            pts = []
            for d, off in ((0, 0), (9, 0.5), (18, 0), (9, -0.5)):
                px = x1 + d * math.cos(ang) - off * 10 * math.sin(ang)
                py = y1 + d * math.sin(ang) + off * 10 * math.cos(ang)
                pts.append(f"{px:.1f},{py:.1f}")
            s.append(f'<polygon points="{" ".join(pts)}" class="diamond"/>')
        s.append(f'<text x="{m1[0]}" y="{m1[1]}" class="mult">{m1[2]}</text>')
        s.append(f'<text x="{m2[0]}" y="{m2[1]}" class="mult">{m2[2]}</text>')
        if label:
            s.append(f'<text x="{label[0]}" y="{label[1]}" class="role">{label[2]}</text>')
        return "".join(s)

    parts.append(line(290, 160, 220, 80, (282, 178, "*"), (242, 74, "0..1"), (246, 146, "belongs to")))
    parts.append(line(290, 300, 220, 390, (284, 290, "*"), (242, 400, "0..1"), (226, 424, "specialises in")))
    parts.append(line(520, 200, 590, 200, (526, 193, "1"), (562, 193, "0..1"), (528, 218, "registers as")))
    parts.append(line(780, 175, 840, 85, (784, 160, "1"), (812, 98, "0..*"), None, diamond=True))
    parts.append(line(780, 215, 840, 380, (786, 236, "1"), (812, 368, "0..*"), None, diamond=True))
    parts.append(line(840, 410, 780, 490, (818, 428, "*"), (786, 484, "1"), (800, 462, "at")))
    return f'<svg viewBox="0 0 1070 560" class="diagram" xmlns="http://www.w3.org/2000/svg">{"".join(parts)}</svg>'


def arch_svg():
    return """
<svg viewBox="0 0 1000 300" class="diagram" xmlns="http://www.w3.org/2000/svg">
  <rect x="10" y="90" width="190" height="120" class="tier"/>
  <text x="105" y="118" class="tier-t">Browser</text>
  <text x="105" y="140" class="tier-s">React 18 + Vite (5173)</text>
  <text x="105" y="160" class="tier-s">React Router, axios</text>
  <text x="105" y="180" class="tier-s">AuthContext / pages</text>

  <rect x="260" y="20" width="500" height="260" class="tier"/>
  <text x="510" y="44" class="tier-t">Spring Boot 3.4 (8080)</text>
  <rect x="280" y="58" width="460" height="34" class="layer"/><text x="510" y="80" class="tier-s">Spring Security filter chain: OAuth2 login · RBAC · CSRF · 401/403 JSON</text>
  <rect x="280" y="100" width="460" height="34" class="layer"/><text x="510" y="122" class="tier-s">Controllers (REST, @Valid, @PreAuthorize) ⇄ DTOs</text>
  <rect x="280" y="142" width="460" height="34" class="layer"/><text x="510" y="164" class="tier-s">Services (business rules, @Transactional) + Mapper</text>
  <rect x="280" y="184" width="460" height="34" class="layer"/><text x="510" y="206" class="tier-s">Repositories (Spring Data JPA) → Entities (Hibernate ORM)</text>
  <rect x="280" y="226" width="460" height="34" class="layer layer-err"/><text x="510" y="248" class="tier-s">GlobalExceptionHandler (@RestControllerAdvice)</text>

  <rect x="820" y="150" width="170" height="100" class="tier"/>
  <text x="905" y="180" class="tier-t">MySQL</text>
  <text x="905" y="202" class="tier-s">academic_erp</text>
  <text x="905" y="222" class="tier-s">7 tables</text>

  <rect x="820" y="20" width="170" height="80" class="tier tier-g"/>
  <text x="905" y="52" class="tier-t">Google</text>
  <text x="905" y="74" class="tier-s">OAuth 2.0 / OIDC</text>

  <line x1="200" y1="150" x2="260" y2="150" class="flow"/>
  <text x="230" y="142" class="mult">/api (proxy)</text>
  <line x1="760" y1="200" x2="820" y2="200" class="flow"/>
  <text x="790" y="192" class="mult">JDBC</text>
  <line x1="760" y1="60" x2="820" y2="60" class="flow"/>
  <text x="790" y="52" class="mult">OIDC</text>
</svg>"""


CSS = """
@page { size: A4; margin: 16mm 15mm 18mm 15mm; }
* { box-sizing: border-box; }
body { font-family: 'Helvetica Neue', Arial, sans-serif; color: #1d2433; font-size: 10.5pt; line-height: 1.45; margin: 0; }
h1 { font-size: 22pt; margin: 0 0 6px; }
h2 { font-size: 15pt; border-bottom: 2px solid #2f5bea; padding-bottom: 4px; margin: 26px 0 10px; page-break-after: avoid; }
h3 { font-size: 12pt; margin: 18px 0 6px; color: #2448bf; page-break-after: avoid; }
p { margin: 6px 0; }
a { color: #2448bf; }
table { width: 100%; border-collapse: collapse; margin: 8px 0 12px; font-size: 9pt; page-break-inside: auto; }
tr { page-break-inside: avoid; }
th, td { border: 1px solid #d0d5dd; padding: 4px 6px; text-align: left; vertical-align: top; }
th { background: #eef2ff; }
code { font-family: Menlo, Consolas, monospace; font-size: 8.6pt; background: #f2f4f7; padding: 0 3px; border-radius: 3px; }
pre { font-family: Menlo, Consolas, monospace; font-size: 7.6pt; background: #f8f9fb; border: 1px solid #e3e7ee; padding: 8px 10px; white-space: pre-wrap; line-height: 1.35; border-radius: 4px; }
.cover { height: 250mm; display: flex; flex-direction: column; justify-content: center; page-break-after: always; }
.cover .sub { font-size: 13pt; color: #475467; margin: 4px 0 30px; }
.cover table { width: auto; font-size: 11pt; } .cover td { border: none; padding: 4px 16px 4px 0; }
.cover td:first-child { color: #667085; }
.box { border-left: 4px solid #2f5bea; background: #f5f7ff; padding: 8px 12px; margin: 10px 0; }
.page-break { page-break-before: always; }
.diagram { width: 100%; height: auto; margin: 6px 0 4px; }
.cls { fill: #fff; stroke: #344054; stroke-width: 1.2; }
.cls-head { fill: #e0e7ff; stroke: #344054; stroke-width: 1.2; }
.cls-name { font: bold 13px Arial; text-anchor: middle; fill: #1d2433; }
.cls-attr { font: 11.5px Menlo, monospace; fill: #1d2433; }
.assoc { stroke: #344054; stroke-width: 1.3; }
.diamond { fill: #344054; }
.mult { font: 11px Arial; fill: #b42318; font-weight: bold; text-anchor: middle; }
.role { font: italic 10.5px Arial; fill: #475467; }
.tier { fill: #f8f9fb; stroke: #344054; stroke-width: 1.3; rx: 8; }
.tier-g { fill: #fff8e6; }
.layer { fill: #eef2ff; stroke: #98a2b3; } .layer-err { fill: #fef3f2; }
.tier-t { font: bold 14px Arial; text-anchor: middle; }
.tier-s { font: 11.5px Arial; text-anchor: middle; fill: #344054; }
.flow { stroke: #2f5bea; stroke-width: 2; }
.caption { text-align: center; font-size: 9pt; color: #667085; margin-bottom: 10px; }
ol li, ul li { margin: 2px 0; }
.small { font-size: 9pt; color: #475467; }
"""

# ----------------------------------------------------------------- OR mapping tables
OR_MAPPING = [
    ("domains", "Domain", [
        ("domain_id", "INT AUTO_INCREMENT", "PK", "surrogate key"),
        ("program", "VARCHAR(100)", "", "NOT NULL; UNIQUE(program, batch)"),
        ("batch", "VARCHAR(20)", "", "NOT NULL"),
        ("capacity", "INT", "", "NOT NULL, CHECK capacity &gt; 0"),
        ("qualification", "VARCHAR(255)", "", "")]),
    ("specialisation", "Specialisation", [
        ("specialisation_id", "INT AUTO_INCREMENT", "PK", ""),
        ("code", "VARCHAR(20)", "", "NOT NULL, UNIQUE"),
        ("name", "VARCHAR(100)", "", "NOT NULL"),
        ("description", "VARCHAR(255)", "", ""),
        ("year", "INT", "", ""),
        ("credits_required", "INT", "", "")]),
    ("students", "Student", [
        ("student_id", "INT AUTO_INCREMENT", "PK", ""),
        ("roll_number", "VARCHAR(20)", "", "NOT NULL, UNIQUE"),
        ("first_name / last_name", "VARCHAR(50)", "", "first_name NOT NULL"),
        ("email", "VARCHAR(100)", "", "NOT NULL, UNIQUE"),
        ("photograph_path", "VARCHAR(255)", "", "file path (not BLOB)"),
        ("cgpa", "DECIMAL(4,2)", "", "CHECK 0 ≤ cgpa ≤ 4"),
        ("total_credits, graduation_year", "INT", "", "INDEX on graduation_year"),
        ("domain", "INT", "FK1", "→ domains(domain_id) ON DELETE SET NULL"),
        ("specialisation", "INT", "FK2", "→ specialisation ON DELETE SET NULL"),
        ("placement_id", "INT", "(FK3)", "kept from UML; Placement is out of scope, so no FK constraint")]),
    ("organisations", "Organisation", [
        ("id", "INT AUTO_INCREMENT", "PK", ""),
        ("name", "VARCHAR(150)", "", "NOT NULL, UNIQUE"),
        ("address", "VARCHAR(255)", "", "")]),
    ("alumni", "Alumni", [
        ("id", "INT AUTO_INCREMENT", "PK", ""),
        ("email", "VARCHAR(100)", "", "NOT NULL, UNIQUE"),
        ("contact_number", "VARCHAR(15)", "", "NOT NULL"),
        ("student_id", "INT", "FK1", "NOT NULL, UNIQUE (1:0..1) → students ON DELETE CASCADE")]),
    ("alumni_education", "AlumniEducation", [
        ("id", "INT AUTO_INCREMENT", "PK", ""),
        ("alumni_id", "INT", "FK1", "NOT NULL → alumni(id) ON DELETE CASCADE"),
        ("degree", "VARCHAR(100)", "", "NOT NULL"),
        ("joining_year, passing_year", "INT", "", "NOT NULL, CHECK joining_year ≤ passing_year"),
        ("college_name", "VARCHAR(150)", "", "NOT NULL"),
        ("address", "VARCHAR(255)", "", "")]),
    ("alumni_organisation", "AlumniOrganisation", [
        ("id", "INT AUTO_INCREMENT", "PK", ""),
        ("organisation", "INT", "FK1", "NOT NULL → organisations(id) ON DELETE RESTRICT"),
        ("alumni_id", "INT", "FK2", "NOT NULL → alumni(id) ON DELETE CASCADE"),
        ("position", "VARCHAR(100)", "", "NOT NULL"),
        ("joining_date", "DATE", "", "NOT NULL"),
        ("leaving_date", "DATE", "", "NULL = currently working; CHECK ≥ joining_date")]),
]


def or_mapping_html():
    out = []
    for table, cls, cols in OR_MAPPING:
        rows = "".join(f"<tr><td><code>{c}</code></td><td>{t}</td><td>{k}</td><td>{n}</td></tr>"
                       for c, t, k, n in cols)
        out.append(f"<h3>{cls} → <code>{table}</code></h3>"
                   f"<table><tr><th style='width:26%'>Column</th><th style='width:20%'>Type</th>"
                   f"<th style='width:8%'>Key</th><th>Constraints / notes</th></tr>{rows}</table>")
    return "".join(out)


def db_design_sections(n):
    return f"""
<h2>{n}.1 Conceptual design (class diagram)</h2>
<p>Only the classes needed for use case 8.2 are taken from the Academic-ERP UML. Attributes are shown without
surrogate ids and foreign keys, since those belong to the logical design.</p>
{class_svg()}
<div class="caption">Figure: conceptual class diagram for Alumni Registration (filled diamond = composition)</div>
<ul>
 <li><b>Student – Domain / Specialisation</b>: many students belong to at most one domain and one specialisation.</li>
 <li><b>Student – Alumni (1 : 0..1)</b>: a graduated student may be registered as alumni <i>at most once</i>.</li>
 <li><b>Alumni ◆ AlumniEducation / AlumniOrganisation (composition)</b>: the details have no meaning without their
     alumni and are created and deleted together with it.</li>
 <li><b>AlumniOrganisation</b> is the <i>association class</i> of the many-to-many relationship between Alumni and
     Organisation. It carries <code>position</code>, <code>joiningDate</code> and <code>leavingDate</code>.</li>
</ul>

<h2 class="page-break">{n}.2 Logical design (OR mapping)</h2>
<div class="box"><b>Mapping rules applied</b>
<ol>
 <li>Each class becomes a table, and each simple attribute becomes a column (camelCase → snake_case).</li>
 <li>Every table gets a surrogate primary key (<code>INT AUTO_INCREMENT</code>), as in the UML.</li>
 <li>A many-to-one association becomes a foreign key on the "many" side (e.g. <code>students.domain</code>).</li>
 <li>A one-to-zero-or-one association becomes a foreign key plus a <b>UNIQUE</b> constraint (<code>alumni.student_id</code>).</li>
 <li>Composition becomes an FK with <b>ON DELETE CASCADE</b> from the part to the whole.</li>
 <li>The M:N association with attributes becomes an associative table, <code>alumni_organisation</code>, with two FKs.</li>
 <li>Object-level invariants (e.g. joining ≤ passing) become CHECK constraints.</li>
 <li>In JPA the same mapping is expressed with <code>@Entity/@Table/@Column</code>, <code>@ManyToOne</code>,
     <code>@OneToOne(unique)</code> and <code>@OneToMany(cascade = ALL, orphanRemoval = true)</code>.</li>
</ol></div>
{or_mapping_html()}

<h2 class="page-break">{n}.3 Implementation design (SQL scripts)</h2>
<p>Scripts are in <code>/database</code> and run in this order. Tables are created first and all constraints are
added afterwards. This lets data be loaded in any order, keeps each script focused on a single concern, and lets
<code>create</code> be re-run safely (it drops tables in reverse dependency order). Hibernate runs with
<code>ddl-auto=validate</code>: the scripts own the schema, and the application only verifies it at start-up.</p>
<h3>create_alumni_tables.sql</h3><pre>{sql('create_alumni_tables.sql')}</pre>
<h3>alter_alumni_tables.sql</h3><pre>{sql('alter_alumni_tables.sql')}</pre>
<h3>insert_alumni_data.sql</h3><pre>{sql('insert_alumni_data.sql')}</pre>
"""


def page(title, body):
    return f"""<!doctype html><html><head><meta charset="utf-8"><title>{title}</title>
<style>{CSS}</style></head><body>{body}</body></html>"""


def cover(title, subtitle):
    return f"""
<div class="cover">
  <div class="small">CSE513B · Enterprise Software Development · Mini Project</div>
  <h1>{title}</h1>
  <div class="sub">{subtitle}</div>
  <table>
    <tr><td>Use case</td><td><b>8.2 Alumni Registration</b> (Academic ERP – Alumni &amp; Placement)</td></tr>
    <tr><td>Student</td><td>{AUTHOR}</td></tr>
    <tr><td>Roll number</td><td>{ROLL_NO}</td></tr>
    <tr><td>Stack</td><td>Spring Boot 3.4 (Java 21) · React 18 + Vite · MySQL · Google OAuth 2.0</td></tr>
    <tr><td>GitHub repository</td><td><a href="{REPO}">{REPO}</a></td></tr>
    <tr><td>Date</td><td>{TODAY}</td></tr>
  </table>
</div>"""


REPORT_BODY = f"""
{cover("Alumni Registration – Project Report", "Academic ERP · Use Case 8.2")}

<h2>1. Problem statement and scope</h2>
<div class="box"><b>Use case 8.2 – Alumni Registration.</b> Allow alumni registration by searching for graduation year
and name of the alumni. Also add further details such as contact information, further educational qualifications,
and all organisations (drop-down select) worked/working for, along with positions.</div>
<p><b>Interpretation used in this project:</b></p>
<ol>
 <li><b>Search</b>: the user selects a graduation year and types part of a name. Only <i>graduated</i> students
     (graduation year ≤ current year) are returned, and each result shows whether the student is already registered.</li>
 <li><b>Register</b>: the user picks a result and enters contact information (e-mail, phone), any number of further
     education entries, and any number of organisations chosen from a <b>drop-down</b>, with position, joining date
     and leaving date (or "currently working").</li>
 <li>Everything is saved atomically in one transaction.</li>
</ol>
<p><b>Roles (RBAC)</b>, as required by Deliverable 1(c)–(d), use separate Google accounts:</p>
<table>
<tr><th>Role</th><th>Actor</th><th>Permissions</th></tr>
<tr><td><b>ADMIN</b></td><td>Outreach department employee (e-mail listed in <code>app.security.admin-emails</code>)</td>
<td>Search, register <i>any</i> graduate, view all alumni, view any profile, delete a wrong registration</td></tr>
<tr><td><b>USER</b></td><td>Alumnus / graduate (any other Google account)</td>
<td>Search, register <i>only their own</i> student record (student e-mail = Google e-mail), view own profile</td></tr>
</table>

<h2>2. Technology stack</h2>
<table>
<tr><th>Layer</th><th>Technology</th></tr>
<tr><td>Frontend</td><td>React 18, React Router 6, axios, Vite 6 (dev server with <code>/api</code> proxy)</td></tr>
<tr><td>Backend</td><td>Spring Boot 3.4.1, Java 21, Spring Web, Spring Data JPA (Hibernate 6), Bean Validation, Lombok</td></tr>
<tr><td>Security</td><td>Spring Security 6, OAuth2 Client (Google OpenID Connect), method security, CSRF cookie</td></tr>
<tr><td>Database</td><td>MySQL 8/9 (InnoDB); H2 in-memory for automated tests</td></tr>
<tr><td>Build / test</td><td>Maven, JUnit 5, MockMvc, spring-security-test; npm</td></tr>
</table>

<h2>3. System architecture</h2>
{arch_svg()}
<div class="caption">Figure: three-tier architecture and the backend layers</div>
<p>The React app calls <code>/api/**</code> through the Vite proxy, so the browser sees a single origin. The
session cookie and CSRF cookie therefore work without CORS. The backend follows the layered design covered in class:
<b>Controller → Service → Repository → Entity</b>. DTOs (Java records) are used at the REST boundary, and a
<b>Mapper</b> converts between DTOs and entities, so JPA entities never leak into the API.</p>

<h2 class="page-break">4. Database design (Deliverable #2)</h2>
<p>The same content is also delivered as the standalone <code>docs/Database_Design.pdf</code>.</p>
{db_design_sections(4)}

<h2 class="page-break">5. Backend design</h2>
<h3>5.1 Packages (<code>backend/src/main/java/com/esd/erp</code>)</h3>
<table>
<tr><th>Package</th><th>Classes</th><th>Responsibility</th></tr>
<tr><td>entity</td><td>Student, Domain, Specialisation, Organisation, Alumni, AlumniEducation, AlumniOrganisation</td><td>JPA mapping of the 7 tables</td></tr>
<tr><td>repository</td><td>StudentRepository, AlumniRepository, OrganisationRepository</td><td>Spring Data JPA; JPQL <code>searchGraduates(year, name)</code> with fetch joins</td></tr>
<tr><td>dto</td><td>AlumniRegistrationRequest, AlumniEducationRequest, AlumniOrganisationRequest, AlumniResponse, AlumniSummaryResponse, StudentSearchResponse, OrganisationResponse, CurrentUserResponse, ErrorResponse</td><td>API contracts + validation annotations</td></tr>
<tr><td>mapper</td><td>AlumniMapper</td><td>Entity ↔ DTO conversion</td></tr>
<tr><td>service</td><td>StudentService, AlumniService, OrganisationService</td><td>Business rules, <code>@Transactional</code></td></tr>
<tr><td>controller</td><td>StudentController, AlumniController, AdminAlumniController, OrganisationController, AuthController</td><td>REST endpoints, <code>@Valid</code>, <code>@PreAuthorize</code></td></tr>
<tr><td>security</td><td>RoleMappingOidcUserService, CurrentUser, Roles</td><td>Maps the Google e-mail to ROLE_ADMIN / ROLE_USER</td></tr>
<tr><td>config</td><td>SecurityConfig, AppConfig</td><td>Filter chain, CSRF, JSON 401/403, Clock bean</td></tr>
<tr><td>exception</td><td>GlobalExceptionHandler, ResourceNotFound, DuplicateResource, BusinessValidation, ForbiddenOperation</td><td>Uniform JSON errors, no 500 for expected errors</td></tr>
</table>

<h3>5.2 REST API</h3>
<table>
<tr><th>Method</th><th>Endpoint</th><th>Role</th><th>Description</th></tr>
<tr><td>GET</td><td><code>/api/auth/me</code></td><td>public</td><td>Current user, name, picture, role</td></tr>
<tr><td>POST</td><td><code>/api/auth/logout</code></td><td>any</td><td>Invalidate session</td></tr>
<tr><td>GET</td><td><code>/api/students/graduates?year=&amp;name=</code></td><td>USER, ADMIN</td><td>Search graduates by year + name (with <code>alreadyRegistered</code> flag)</td></tr>
<tr><td>GET</td><td><code>/api/students/{{id}}</code></td><td>USER, ADMIN</td><td>Student summary shown on the form</td></tr>
<tr><td>GET</td><td><code>/api/organisations</code></td><td>USER, ADMIN</td><td>Organisation drop-down</td></tr>
<tr><td>POST</td><td><code>/api/alumni</code></td><td>USER (own), ADMIN</td><td>Register alumni with educations and organisations → 201</td></tr>
<tr><td>GET</td><td><code>/api/alumni/me</code></td><td>USER, ADMIN</td><td>Own alumni profile</td></tr>
<tr><td>GET</td><td><code>/api/alumni/{{id}}</code></td><td>ADMIN or owner</td><td>Profile by id</td></tr>
<tr><td>GET</td><td><code>/api/admin/alumni</code></td><td>ADMIN</td><td>List all alumni</td></tr>
<tr><td>DELETE</td><td><code>/api/admin/alumni/{{id}}</code></td><td>ADMIN</td><td>Delete a registration (cascades details) → 204</td></tr>
</table>
<p class="small">Example request: <code>POST /api/alumni</code> with body
<code>{{"studentId":1,"email":"aarav@gmail.com","contactNumber":"9876543210","educations":[{{"degree":"MBA","collegeName":"IIM Bangalore","joiningYear":2023,"passingYear":2025}}],"organisations":[{{"organisationId":1,"position":"SDE","joiningDate":"2023-07-01","leavingDate":null}}]}}</code></p>

<h3>5.3 Registration algorithm (<code>AlumniService.register</code>)</h3>
<ol>
 <li>Load the student with its domain and specialisation, or throw <b>404</b>.</li>
 <li>Check that the student has graduated (<code>graduation_year ≤ current year</code>), or throw <b>400</b>.</li>
 <li>Ownership check: a USER may only register the record whose e-mail equals their Google e-mail, or the call
     throws <b>403</b>.</li>
 <li>Reject a duplicate student registration or an alumni e-mail already in use with <b>409</b>.</li>
 <li>Validate the education rows: joining ≤ passing, joining year not in the future, passing year at most 7 years
     ahead, no duplicates. Any failure throws <b>400</b>.</li>
 <li>Load all selected organisations in one query; an unknown id throws <b>400</b>. Then validate the dates and
     duplicates, and allow at most 3 "currently working" entries.</li>
 <li>Build the <code>Alumni</code> aggregate and save it once. Cascade writes all child rows in the same transaction.</li>
</ol>

<h2 class="page-break">6. Security: Google OAuth 2.0 with RBAC</h2>
<h3>6.1 Login flow</h3>
<ol>
 <li>The user clicks <b>Sign in with Google</b>, and the browser goes to <code>http://localhost:8080/oauth2/authorization/google</code>.</li>
 <li>Spring Security redirects to Google's consent page (scopes <code>openid email profile</code>).</li>
 <li>Google redirects back to <code>/login/oauth2/code/google?code=…</code>; Spring exchanges the code for an ID token.</li>
 <li><code>RoleMappingOidcUserService</code> checks that the e-mail is verified, then assigns <b>ROLE_ADMIN</b> if
     the e-mail is in <code>app.security.admin-emails</code>, otherwise <b>ROLE_USER</b>. The e-mail becomes the
     principal name.</li>
 <li>A server-side session is created (<code>JSESSIONID</code> cookie), and the user is redirected to the React app,
     which calls <code>/api/auth/me</code> to read the name and role.</li>
</ol>
<h3>6.2 Authorization is enforced at three levels</h3>
<table>
<tr><th>Level</th><th>Where</th><th>Rule</th></tr>
<tr><td>URL</td><td><code>SecurityConfig</code></td><td><code>/api/admin/**</code> needs ADMIN; <code>/api/**</code> needs login; <code>/api/auth/me</code> is public</td></tr>
<tr><td>Method</td><td><code>@PreAuthorize</code> on controllers</td><td><code>hasRole('ADMIN')</code> on AdminAlumniController; <code>hasAnyRole('USER','ADMIN')</code> on register</td></tr>
<tr><td>Data</td><td><code>AlumniService</code></td><td>A USER can register or view only their own record (ownership by e-mail)</td></tr>
</table>
<p>For the REST API, unauthenticated requests receive <b>401 JSON</b> instead of an HTML redirect, and a wrong role
receives <b>403 JSON</b>. <b>CSRF</b> protection stays enabled: the token is sent in the <code>XSRF-TOKEN</code>
cookie and echoed back by axios in the <code>X-XSRF-TOKEN</code> header. Secrets (DB password, Google client
secret) are kept in the git-ignored <code>application-local.properties</code>.</p>

<h2>7. Validation and exception handling</h2>
<p>Validation runs on <b>both</b> sides: in React for immediate feedback, and in Spring, which is the real security
boundary. All errors share one JSON shape:
<code>{{timestamp, status, error, message, path, fieldErrors}}</code>.</p>
<table>
<tr><th>Situation</th><th>Exception</th><th>HTTP</th></tr>
<tr><td>Invalid field (bad e-mail, phone not 10–14 digits, blank degree, future joining date, …)</td><td>MethodArgumentNotValidException</td><td>400 + fieldErrors</td></tr>
<tr><td>Missing or invalid query parameter (no name, year = "abc")</td><td>MissingServletRequestParameter / TypeMismatch / HandlerMethodValidation</td><td>400</td></tr>
<tr><td>Malformed JSON or bad date format</td><td>HttpMessageNotReadableException</td><td>400</td></tr>
<tr><td>Searching a batch that has not graduated; student not graduated; joining &gt; passing; leaving &lt; joining; unknown organisation; duplicate rows</td><td>BusinessValidationException</td><td>400</td></tr>
<tr><td>Not logged in</td><td>Security entry point</td><td>401</td></tr>
<tr><td>USER registering someone else's record; USER calling an admin endpoint; missing CSRF token</td><td>ForbiddenOperation / AccessDenied</td><td>403</td></tr>
<tr><td>Student, alumni or profile not found; unknown endpoint</td><td>ResourceNotFound / NoResourceFound</td><td>404</td></tr>
<tr><td>Student already registered; alumni e-mail already used; DB unique-key race</td><td>DuplicateResource / DataIntegrityViolation</td><td>409</td></tr>
<tr><td>Truly unexpected error (logged with stack trace, generic message to client)</td><td>Exception</td><td>500</td></tr>
</table>

<h2 class="page-break">8. Frontend design</h2>
<table>
<tr><th>Route</th><th>Page</th><th>Access</th><th>Purpose</th></tr>
<tr><td><code>/login</code></td><td>LoginPage</td><td>public</td><td>Google sign-in; shows an error if login failed</td></tr>
<tr><td><code>/</code></td><td>SearchGraduatesPage</td><td>USER, ADMIN</td><td>Step 1: year drop-down + name → results with Registered / Register / "Not your record"</td></tr>
<tr><td><code>/register/:studentId</code></td><td>RegisterAlumniPage</td><td>USER, ADMIN</td><td>Step 2: contact info + dynamic education rows + dynamic organisation rows (drop-down)</td></tr>
<tr><td><code>/me</code>, <code>/alumni/:id</code></td><td>AlumniProfilePage</td><td>owner / ADMIN</td><td>View the saved profile</td></tr>
<tr><td><code>/admin/alumni</code></td><td>AdminAlumniListPage</td><td>ADMIN</td><td>All alumni, filter, view, delete</td></tr>
</table>
<p><code>AuthContext</code> keeps the logged-in user and role, <code>ProtectedRoute</code> guards pages,
<code>api/client.js</code> centralises the HTTP calls and error conversion, and <code>ErrorAlert</code> shows the
server message together with field errors.</p>

<h2>9. Use-case flows (Deliverable #3)</h2>
<h3>9.1 Normal flow</h3>
<ol>
 <li>The alumnus signs in with Google and gets role USER.</li>
 <li>They select graduation year <b>2023</b>, type <b>"aar"</b>, and click Search; <i>Aarav Sharma (MT2021001)</i> is listed.</li>
 <li>They click <b>Register</b>, enter contact details, add the education <i>MBA, IIM Bangalore, 2023–2025</i>, and
     add <i>Google India – Software Engineer – 2023-07-01 – currently working</i>.</li>
 <li>On submit, the server returns 201, and the profile page shows "Alumni registered successfully".</li>
 <li>Searching again shows the student as <b>Registered</b>, and the ADMIN sees the new row under <b>All Alumni</b>.</li>
</ol>
<h3>9.2 Exception flows</h3>
<table>
<tr><th>#</th><th>Action</th><th>Result</th></tr>
<tr><td>E1</td><td>Search year 2027, name "vik"</td><td>400 "Batch of 2027 has not graduated yet…"</td></tr>
<tr><td>E2</td><td>Search with a 1-character name or no year</td><td>Client message / 400</td></tr>
<tr><td>E3</td><td>Search 2023 "xyz"</td><td>"0 graduate(s) found" (not an error)</td></tr>
<tr><td>E4</td><td>Register Riya Verma (already registered)</td><td>Register button hidden; API returns 409 "already registered"</td></tr>
<tr><td>E5</td><td>Phone "123", e-mail "abc"</td><td>Field errors under the inputs; API returns 400 with fieldErrors</td></tr>
<tr><td>E6</td><td>Education joining 2025, passing 2023</td><td>"Passing year must be on/after joining year"</td></tr>
<tr><td>E7</td><td>Organisation leaving date before joining date, or a future date</td><td>Field error / 400</td></tr>
<tr><td>E8</td><td>USER tries to register another student's record</td><td>"Not your record" in UI; API returns 403</td></tr>
<tr><td>E9</td><td>USER opens <code>/admin/alumni</code> or calls <code>/api/admin/alumni</code></td><td>Access denied / 403 JSON</td></tr>
<tr><td>E10</td><td>Not logged in, calling <code>/api/**</code></td><td>401 JSON; UI redirects to /login</td></tr>
<tr><td>E11</td><td>USER opens <i>My Alumni Profile</i> before registering</td><td>404 "No alumni registration found … Please register first."</td></tr>
<tr><td>E12</td><td>Backend stopped</td><td>"Cannot reach the server…" message, no crash</td></tr>
</table>

<h2>10. Testing</h2>
<p><code>AlumniRegistrationIntegrationTest</code> contains <b>17 Spring Boot integration tests</b>, all passing. They
use MockMvc, H2 and <code>@WithMockUser</code>, and cover the normal flow (search; register own record and view
profile; admin registers anyone and lists all), every exception flow above (400 / 403 / 404 / 409), RBAC, the
unauthenticated 401, and rejection of a POST without a CSRF token. The schema was also validated against MySQL by
starting the application with <code>ddl-auto=validate</code>.</p>

<h2>11. How to run</h2>
<pre>
# 1. Database
mysql -u root -p &lt; database/create_alumni_tables.sql
mysql -u root -p &lt; database/alter_alumni_tables.sql
mysql -u root -p &lt; database/insert_alumni_data.sql

# 2. Google Cloud Console → OAuth client (Web application)
#    Redirect URI: http://localhost:8080/login/oauth2/code/google
#    Add both Gmail accounts as Test users on the consent screen.
# 3. backend/application-local.properties (git-ignored): DB password, client id/secret, app.security.admin-emails

# 4. Run
cd backend  &amp;&amp; mvn spring-boot:run          # http://localhost:8080
cd frontend &amp;&amp; npm install &amp;&amp; npm run dev    # http://localhost:5173

# 5. Tests
cd backend &amp;&amp; mvn test
</pre>

<h2>12. Where to change the software (extensibility)</h2>
<table>
<tr><th>Change</th><th>Places to modify</th></tr>
<tr><td>New alumni attribute (e.g. LinkedIn URL)</td><td>alter SQL (ADD COLUMN) → <code>Alumni</code> entity → request/response DTO (+ validation) → <code>AlumniMapper</code> → <code>RegisterAlumniPage</code> (input + validate) → <code>AlumniProfilePage</code></td></tr>
<tr><td>New or changed business rule</td><td><code>AlumniService</code> (validateEducations / validateOrganisations) + mirror in <code>RegisterAlumniPage.validate()</code></td></tr>
<tr><td>Change admin accounts</td><td><code>app.security.admin-emails</code> property (no code change)</td></tr>
<tr><td>New role</td><td><code>Roles</code>, <code>RoleMappingOidcUserService.resolveRole</code>, <code>SecurityConfig</code> / <code>@PreAuthorize</code>, frontend <code>AuthContext</code> + <code>ProtectedRoute</code></td></tr>
<tr><td>New endpoint / feature</td><td>Controller → Service → Repository (query) → DTO / Mapper → <code>api/client.js</code> → page + route in <code>App.jsx</code></td></tr>
<tr><td>Error message or status</td><td>Throw the matching custom exception in the service; mapping in <code>GlobalExceptionHandler</code></td></tr>
<tr><td>Search criteria</td><td><code>StudentRepository.searchGraduates</code> JPQL, <code>StudentController</code> params, <code>SearchGraduatesPage</code></td></tr>
<tr><td>Database / connection</td><td><code>database/*.sql</code>, <code>application.properties</code> (<code>DB_URL</code>, credentials)</td></tr>
</table>

<h2>13. Source code</h2>
<div class="box">GitHub repository: <a href="{REPO}"><b>{REPO}</b></a><br>
<span class="small">backend/ (Spring Boot) · frontend/ (React) · database/ (SQL scripts) · docs/ (this report, database design PDF, notes)</span></div>
"""

DB_BODY = f"""
{cover("Database Design", "Deliverable #2 · Use Case 8.2 Alumni Registration")}
<h2>1. Database design</h2>
<p>Scope: the 7 tables of the Academic-ERP UML that are needed for alumni registration: Students, Domains,
Specialisation, Organisations, Alumni, Alumni_Education and Alumni_Organisation. Source code:
<a href="{REPO}">{REPO}</a>.</p>
{db_design_sections(1)}
"""

if __name__ == "__main__":
    (OUT / "report.html").write_text(page("Alumni Registration – Project Report", REPORT_BODY))
    (OUT / "database_design.html").write_text(page("Database Design – Alumni Registration", DB_BODY))
    print("HTML written to", OUT)
