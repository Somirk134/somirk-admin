package com.somirk.platform.core.security;

import com.somirk.platform.shared.api.ApiExceptions;
import com.somirk.platform.shared.api.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ApiExceptionHandlerTest {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void businessNotFoundUses404() {
        var detail = handler.businessFailed(ApiExceptions.notFound("用户不存在"));
        assertEquals(HttpStatus.NOT_FOUND.value(), detail.getStatus());
        assertEquals(ErrorCode.NOT_FOUND.code(), detail.getProperties().get("code"));
    }

    @Test
    void dataAccessDoesNotLeakSqlMessage() {
        var detail = handler.dataAccessFailed(new DataAccessException("Table 'somirk.sys_user' doesn't exist") {
        });
        assertEquals(ErrorCode.DATA_ACCESS.title(), detail.getDetail());
        assertNull(detail.getProperties().get("rootCause"));
    }

    @Test
    void businessConflictUses409() {
        var detail = handler.businessFailed(ApiExceptions.conflict("状态冲突"));
        assertEquals(HttpStatus.CONFLICT.value(), detail.getStatus());
        assertEquals("状态冲突", detail.getDetail());
    }

    @Test
    void internalErrorIsGeneric() {
        var detail = handler.internalError(new RuntimeException("secret"), new MockHttpServletRequest());
        assertEquals(ErrorCode.INTERNAL.title(), detail.getDetail());
    }
}
