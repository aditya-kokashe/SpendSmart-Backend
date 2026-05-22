package com.spendsmart.admin.util;

import com.spendsmart.admin.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminValidationUtilTest {

    private final AdminValidationUtil adminValidationUtil = new AdminValidationUtil();

    @Test
    void givenAdminRole_whenValidateAdminAccess_thenSuccess() {
        assertThatCode(() -> adminValidationUtil.validateAdminAccess("admin@test.com", "ADMIN", "Bearer token"))
                .doesNotThrowAnyException();
    }

    @Test
    void givenUserRole_whenValidateAdminAccess_thenThrowsException() {
        assertThatThrownBy(() -> adminValidationUtil.validateAdminAccess("user@test.com", "USER", "Bearer token"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("ADMIN role required");
    }
}
