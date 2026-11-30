package vn.edu.tlu.dms.common.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

import vn.edu.tlu.dms.common.dto.SearchRequest;
import vn.edu.tlu.dms.registration.api.ApplicationDtos;
import vn.edu.tlu.dms.room.api.BuildingRequest;

import java.time.LocalDate;

/**
 * Kiểm tra {@link JacksonConfig} từ chối chuỗi số, chuỗi rỗng và boolean ép kiểu sang trường số ở
 * ranh giới DTO, nhưng vẫn giữ nguyên parse ngày giờ và số đúng kiểu.
 */
class DtoTypeCoercionTest {

    private final ObjectMapper mapper = configuredMapper();

    private static ObjectMapper configuredMapper() {
        var builder = JsonMapper.builder();
        new JacksonConfig().strictNumericDeserializationCustomizer().customize(builder);
        return builder.build();
    }

    @Test
    void bootAutoConfigurationAppliesStrictCoercion() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
                .withUserConfiguration(JacksonConfig.class)
                .run(
                        context ->
                                assertThatThrownBy(
                                                () ->
                                                        context.getBean(ObjectMapper.class)
                                                                .readValue(
                                                                        "{\"page\":\"1\"}",
                                                                        SearchRequest.class))
                                        .isInstanceOf(MismatchedInputException.class));
    }

    @Test
    void rejectsNumericStringsAndEmptyStringsForIntegerFields() {
        assertThatThrownBy(() -> mapper.readValue("{\"page\":\"1\"}", SearchRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("{\"size\":\"2\"}", SearchRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("{\"id\":\"\"}", SearchRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("{\"page\":true}", SearchRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(
                        () -> mapper.readValue("{\"id\":\"123\"}", ApplicationDtos.Input.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void rejectsNumericStringForDecimalField() {
        assertThatThrownBy(
                        () -> mapper.readValue("{\"floorAreaM2\":\"120.5\"}", BuildingRequest.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void acceptsValidNumericAndIsoDateFields() throws Exception {
        SearchRequest req =
                mapper.readValue(
                        "{\"page\":1,\"size\":10,\"billingMonth\":\"2026-11-01\"}",
                        SearchRequest.class);

        assertThat(req.page()).isEqualTo(1);
        assertThat(req.size()).isEqualTo(10);
        assertThat(req.billingMonth()).isEqualTo(LocalDate.of(2026, 11, 1));
    }
}
