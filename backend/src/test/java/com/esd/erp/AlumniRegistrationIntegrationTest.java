package com.esd.erp;

import com.esd.erp.entity.Domain;
import com.esd.erp.entity.Organisation;
import com.esd.erp.entity.Student;
import com.esd.erp.repository.AlumniRepository;
import com.esd.erp.repository.OrganisationRepository;
import com.esd.erp.repository.StudentRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end tests of use case 8.2 through the REST API (normal + exception flows + RBAC). */
@SpringBootTest
@AutoConfigureMockMvc
class AlumniRegistrationIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired StudentRepository studentRepository;
    @Autowired OrganisationRepository organisationRepository;
    @Autowired AlumniRepository alumniRepository;
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;

    Integer graduateId;
    Integer otherGraduateId;
    Integer currentStudentId;
    Integer orgId;

    @BeforeEach
    void seed() {
        tx.executeWithoutResult(s -> {
            alumniRepository.deleteAll();
            studentRepository.deleteAll();
            organisationRepository.deleteAll();
            em.flush();
            em.createQuery("DELETE FROM Domain").executeUpdate();

            Domain d = new Domain();
            d.setProgram("M.Tech CSE");
            d.setBatch("2021");
            d.setCapacity(100);
            em.persist(d);

            graduateId = studentRepository.save(student("MT001", "Aarav", "Sharma", "user@test.com", 2023, d)).getStudentId();
            otherGraduateId = studentRepository.save(student("MT002", "Riya", "Verma", "riya@test.com", 2023, d)).getStudentId();
            currentStudentId = studentRepository.save(student("MT003", "Vikram", "Singh", "vikram@test.com", 2099, d)).getStudentId();

            Organisation o = new Organisation();
            o.setName("Google India");
            o.setAddress("Bengaluru");
            orgId = organisationRepository.save(o).getId();
        });
    }

    private Student student(String roll, String first, String last, String email, int year, Domain d) {
        Student s = new Student();
        s.setRollNumber(roll);
        s.setFirstName(first);
        s.setLastName(last);
        s.setEmail(email);
        s.setGraduationYear(year);
        s.setCgpa(new BigDecimal("3.50"));
        s.setDomain(d);
        return s;
    }

    private String body(Integer studentId, String email, String educationJson, String organisationJson) {
        return """
                {"studentId": %d, "email": "%s", "contactNumber": "9876543210",
                 "educations": [%s], "organisations": [%s]}
                """.formatted(studentId, email, educationJson, organisationJson);
    }

    private static final String EDU = """
            {"degree":"MBA","collegeName":"IIM Bangalore","joiningYear":2023,"passingYear":2025,"address":"Bengaluru"}""";

    private String work(String joining, String leaving) {
        return """
                {"organisationId": %d, "position": "SDE", "joiningDate": "%s", "leavingDate": %s}"""
                .formatted(orgId, joining, leaving == null ? "null" : "\"" + leaving + "\"");
    }

    // ------------------------------------------------------------------ normal flow

    @Test
    void unauthenticatedRequestGets401Json() throws Exception {
        mvc.perform(get("/api/organisations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("not logged in")));
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void searchFindsGraduateByYearAndPartialName() throws Exception {
        mvc.perform(get("/api/students/graduates").param("year", "2023").param("name", "aar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].rollNumber").value("MT001"))
                .andExpect(jsonPath("$[0].alreadyRegistered").value(false));
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void userRegistersOwnRecordThenSeesProfile() throws Exception {
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(graduateId, "aarav.alum@test.com", EDU, work("2023-07-01", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.student.rollNumber").value("MT001"))
                .andExpect(jsonPath("$.educations", hasSize(1)))
                .andExpect(jsonPath("$.organisations[0].organisationName").value("Google India"))
                .andExpect(jsonPath("$.organisations[0].currentlyWorking").value(true));

        mvc.perform(get("/api/alumni/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("aarav.alum@test.com"));

        mvc.perform(get("/api/students/graduates").param("year", "2023").param("name", "Aarav"))
                .andExpect(jsonPath("$[0].alreadyRegistered").value(true));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void adminRegistersAnyGraduateAndListsAll() throws Exception {
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(otherGraduateId, "riya.alum@test.com", "", "")))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/admin/alumni"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Riya Verma"));
    }

    // ------------------------------------------------------------------ exception flows

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void searchForFutureBatchIs400() throws Exception {
        mvc.perform(get("/api/students/graduates").param("year", "2099").param("name", "Vik"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("has not graduated yet")));
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void searchWithMissingOrInvalidParamsIs400() throws Exception {
        mvc.perform(get("/api/students/graduates").param("year", "2023"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/students/graduates").param("year", "abc").param("name", "Aarav"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/students/graduates").param("year", "2023").param("name", "a"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void invalidBodyReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentId": null, "email": "not-an-email", "contactNumber": "12"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.studentId").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.contactNumber").exists());
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void malformedJsonIs400() throws Exception {
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void userCannotRegisterSomeoneElse() throws Exception {
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(otherGraduateId, "x@test.com", "", "")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("your own student record")));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void notGraduatedStudentIsRejected() throws Exception {
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(currentStudentId, "v@test.com", "", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("has not graduated yet")));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void unknownStudentIs404() throws Exception {
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(999999, "v@test.com", "", "")))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void duplicateRegistrationIs409() throws Exception {
        String request = body(graduateId, "a1@test.com", "", "");
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already registered")));
        // same alumni e-mail for another student
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(otherGraduateId, "A1@test.com", "", "")))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void invalidEducationAndOrganisationRulesAre400() throws Exception {
        String badEdu = """
                {"degree":"MBA","collegeName":"IIM","joiningYear":2025,"passingYear":2023}""";
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(graduateId, "a@test.com", badEdu, "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("cannot be after passing year")));

        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(graduateId, "a@test.com", "", work("2024-05-01", "2023-01-01"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("leaving date cannot be before joining date")));

        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(graduateId, "a@test.com", "",
                                work(LocalDate.now().plusYears(1).toString(), null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['organisations[0].joiningDate']").exists());

        String unknownOrg = """
                {"organisationId": 987654, "position": "SDE", "joiningDate": "2023-01-01"}""";
        mvc.perform(post("/api/alumni").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(graduateId, "a@test.com", "", unknownOrg)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("does not exist")));
    }

    // ------------------------------------------------------------------ RBAC

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void userCannotAccessAdminEndpoints() throws Exception {
        mvc.perform(get("/api/admin/alumni")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/alumni/1").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void profileNotRegisteredYetIs404() throws Exception {
        mvc.perform(get("/api/alumni/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Please register first")));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void adminDeleteUnknownIs404() throws Exception {
        mvc.perform(delete("/api/admin/alumni/424242").with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = "USER")
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/api/alumni").contentType(MediaType.APPLICATION_JSON)
                        .content(body(graduateId, "a@test.com", "", "")))
                .andExpect(status().isForbidden());
    }
}
