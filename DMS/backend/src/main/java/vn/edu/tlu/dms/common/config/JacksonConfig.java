package vn.edu.tlu.dms.common.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.type.LogicalType;

/**
 * Cấu hình Jackson từ chối ép kiểu chuỗi/boolean sang số ở ranh giới DTO (ID, phân trang, số
 * lượng, đơn giá), trả về HTTP 400 VALIDATION_FAILED thay vì ép ngầm.
 */
@Configuration
public class JacksonConfig {

    /** Chặn ép ngầm chuỗi, chuỗi rỗng và boolean sang số nguyên hoặc số thực. */
    @Bean
    JsonMapperBuilderCustomizer strictNumericDeserializationCustomizer() {
        return builder -> {
            for (LogicalType type : new LogicalType[] {LogicalType.Integer, LogicalType.Float}) {
                builder.withCoercionConfig(
                        type,
                        config ->
                                config.setCoercion(CoercionInputShape.String, CoercionAction.Fail)
                                        .setCoercion(
                                                CoercionInputShape.EmptyString, CoercionAction.Fail)
                                        .setCoercion(
                                                CoercionInputShape.Boolean, CoercionAction.Fail));
            }
        };
    }
}
