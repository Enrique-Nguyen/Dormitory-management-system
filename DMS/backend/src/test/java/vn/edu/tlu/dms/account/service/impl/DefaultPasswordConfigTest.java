package vn.edu.tlu.dms.account.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import vn.edu.tlu.dms.common.constants.DmsConstants.AccountPolicy;

/** DMS_DEFAULT_PASSWORD sai chính sách phải dừng lúc khởi tạo và không lộ giá trị. */
class DefaultPasswordConfigTest {

    private static AuthServiceImpl service(String configured) {
        return new AuthServiceImpl(
                null, null, null, null, null, null, null, null, null, configured);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "Ab1defg", "abcdefghij", "1234567890"})
    void invalidValueStopsStartupWithoutEchoingIt(String configured) {
        assertThatThrownBy(() -> service(configured))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(AccountPolicy.DEFAULT_PASSWORD_INVALID)
                .hasMessageNotContaining(configured);
    }

    @Test
    void tooLongValueIsRejected() {
        assertThatThrownBy(() -> service("A1" + "b".repeat(63)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void validValueIsUsedAndBlankGeneratesRandomPasswords() {
        String configured = "Abcdefg1";
        assertThat(service(configured).newTemporaryPassword()).isEqualTo(configured);
        var random = service("");
        assertThat(random.newTemporaryPassword())
                .matches(AccountPolicy.PASSWORD_PATTERN)
                .isNotEqualTo(random.newTemporaryPassword());
    }
}
