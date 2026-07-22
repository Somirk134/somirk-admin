package com.somirk.platform.shared.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ApiExceptionsTest {
    @Test
    void conflictWithCausePreservesErrorCode() {
        var cause = new IllegalStateException("root");
        var ex = ApiExceptions.conflict("操作失败", cause);
        assertEquals(ErrorCode.CONFLICT, ex.errorCode());
        assertEquals("操作失败", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    @Test
    void unauthorizedUses401() {
        var ex = ApiExceptions.unauthorized("会话已失效");
        assertEquals(ErrorCode.UNAUTHORIZED, ex.errorCode());
    }
}
