package vn.edu.tlu.dms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import tools.jackson.core.JacksonException;

import vn.edu.tlu.dms.common.dto.SearchRequest;

import java.time.LocalDate;

import vn.edu.tlu.dms.account.api.AccountDtos;
import vn.edu.tlu.dms.account.config.SecurityConfig.KeycloakProperties;
import vn.edu.tlu.dms.account.service.StudentImportService;

import java.util.List;

class SensitiveValuesTest {

    @Test
    void bootJsonConfigurationPreservesDatesAndStrictRequestValidation() {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(ObjectMapper.class);
                    var mapper = context.getBean(ObjectMapper.class);
                    assertThat(mapper.writeValueAsString(LocalDate.of(2026, 1, 2)))
                            .isEqualTo("\"2026-01-02\"");
                    assertThatThrownBy(() -> mapper.readValue("{\"unknownField\":true}", SearchRequest.class))
                            .isInstanceOf(JacksonException.class);
                    assertThatThrownBy(() -> mapper.readValue("{\"page\":1.5}", SearchRequest.class))
                            .isInstanceOf(JacksonException.class);
                    assertThatThrownBy(() -> mapper.readValue("null", int.class))
                            .isInstanceOf(JacksonException.class);
                });
    }

    @Test
    void diagnosticStringsHidePasswordsAndClientSecretIncludingNestedImportResult() {
        String secret = "Synthetic-secret-123";
        var account = new StudentImportService.CreatedAccount(1L, "9900260001", secret);
        var result =
                new StudentImportService.Result(false, 1, 1, 1, 0, 0, List.of(), List.of(account));
        for (Object sensitive :
                List.of(
                        account,
                        result,
                        new AccountDtos.TemporaryPassword(1L, secret),
                        new AccountDtos.Password(secret, secret),
                        new KeycloakProperties(
                                "http://localhost:8180", "dms", "dms-api", "dms-admin", secret))) {
            assertThat(sensitive.toString()).doesNotContain(secret).contains("REDACTED");
        }
    }

    @Test
    void redactionKeepsAuthorizedOneTimeJsonResponseContract() throws Exception {
        var mapper = new ObjectMapper();
        var temporary = new AccountDtos.TemporaryPassword(1L, "Synthetic-123");
        var imported = new StudentImportService.CreatedAccount(1L, "9900260001", "Synthetic-456");
        assertThat(
                        mapper.readTree(mapper.writeValueAsBytes(temporary))
                                .path("temporaryPassword")
                                .asString())
                .isEqualTo("Synthetic-123");
        assertThat(
                        mapper.readTree(mapper.writeValueAsBytes(imported))
                                .path("temporaryPassword")
                                .asString())
                .isEqualTo("Synthetic-456");
    }
}
