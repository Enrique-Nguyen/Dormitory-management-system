package vn.edu.tlu.dms;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.tlu.dms.account.service.IdentityAccountService;
import vn.edu.tlu.dms.common.constants.DmsConstants.DebtReport;
import vn.edu.tlu.dms.common.constants.DmsConstants.ErrorCode;
import vn.edu.tlu.dms.common.constants.DmsConstants.Role;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Nối dây HTTP của điều chỉnh hóa đơn và công nợ: quyền, kiểm tra body và định dạng file xuất. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class BillingAdjustmentDebtApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean IdentityAccountService identities;

    private Long staffId;
    private Long studentId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Long unit =
                jdbc.queryForObject(
                        "INSERT INTO management_unit(code, name) VALUES(?, ?) RETURNING id",
                        Long.class,
                        "U" + suffix,
                        "Unit " + suffix);
        staffId = insertUser("staff" + suffix, Role.STAFF, unit);
        studentId = insertUser("student" + suffix, Role.STUDENT, null);
    }

    @Test
    void staffListsAndExportsDebtsAsXlsx() throws Exception {
        mvc.perform(
                        post("/api/debts/rooms/search-by-page")
                                .with(as(staffId, Role.STAFF))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").isNumber());
        mvc.perform(
                        post("/api/debts/students/search-by-page")
                                .with(as(staffId, Role.STAFF))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"size\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(5));
        mvc.perform(
                        post("/api/debts/export")
                                .param("kind", DebtReport.KIND_ROOM)
                                .with(as(staffId, Role.STAFF))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(DebtReport.CONTENT_TYPE))
                .andExpect(header().string("Content-Disposition", containsString(DebtReport.ROOM_FILE_PREFIX)));
    }

    @Test
    void debtEndpointsRejectBadInputAndStudents() throws Exception {
        mvc.perform(
                        post("/api/debts/export")
                                .param("kind", "OTHER")
                                .with(as(staffId, Role.STAFF))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.VALIDATION_FAILED));
        mvc.perform(
                        post("/api/debts/students/search-by-page")
                                .with(as(staffId, Role.STAFF))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"sort\":[\"passwordHash,asc\"]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(
                        post("/api/debts/students/search-by-page")
                                .with(as(studentId, Role.STUDENT))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post("/api/debts/export")
                                .param("kind", DebtReport.KIND_STUDENT)
                                .with(as(studentId, Role.STUDENT))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adjustmentBodyIsValidatedBeforeAnyBusinessLogic() throws Exception {
        for (String body :
                List.of(
                        "{\"adjustsInvoiceId\":1,\"amount\":-5}",
                        "{\"adjustsInvoiceId\":1,\"amount\":-5,\"reason\":\"\"}",
                        "{\"amount\":-5,\"reason\":\"Điều chỉnh\"}",
                        "{\"adjustsInvoiceId\":1,\"amount\":-5,\"reason\":\"Điều chỉnh\",\"totalAmount\":1}")) {
            mvc.perform(
                            post("/api/invoices/1/adjustments")
                                    .with(as(staffId, Role.STAFF))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(
                        post("/api/invoices/1/adjustments")
                                .with(as(studentId, Role.STUDENT))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"adjustsInvoiceId\":2,\"amount\":-5,\"reason\":\"Sinh viên\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post("/api/invoices/999999999/adjustments")
                                .with(as(staffId, Role.STAFF))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"adjustsInvoiceId\":999999998,\"amount\":-5,\"reason\":\"Không có\"}"))
                .andExpect(status().isNotFound());
    }

    private Long insertUser(String username, String role, Long unit) {
        return jdbc.queryForObject(
                "INSERT INTO app_user(username, role, management_unit_id, full_name, keycloak_user_id)"
                        + " VALUES(?, ?, ?, ?, ?) RETURNING id",
                Long.class,
                username,
                role,
                unit,
                username,
                UUID.randomUUID().toString());
    }

    private RequestPostProcessor as(Long id, String role) {
        String identity =
                jdbc.queryForObject("SELECT keycloak_user_id FROM app_user WHERE id=?", String.class, id);
        Long version =
                jdbc.queryForObject("SELECT security_version FROM app_user WHERE id=?", Long.class, id);
        return jwt().jwt(
                        builder ->
                                builder.subject(identity)
                                        .claim("realm_access", Map.of("roles", List.of(role)))
                                        .claim("dms_security_version", version));
    }
}
