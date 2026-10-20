package com.gitlab.tirishin.temly.common.exception;

import com.gitlab.tirishin.temly.common.dto.ErrorResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class LimitExceededHandlerTest {

    @AfterEach
    void resetLocale() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void shouldReturn403WithCodeFromExceptionAndLocalizedMessage() {
        StaticMessageSource messages = new StaticMessageSource();
        messages.addMessage("MEMBER_LIMIT_REACHED", Locale.ENGLISH, "Member limit reached.");
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        GlobalExceptionHandler handler = new GlobalExceptionHandler(messages);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/members");

        ResponseEntity<ErrorResponse> response = handler.handleLimitExceeded(
                new LimitExceededException("MEMBER_LIMIT_REACHED", "details for log"), request);

        assertEquals(403, response.getStatusCode().value());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(403, body.status());
        assertEquals("MEMBER_LIMIT_REACHED", body.code());
        assertEquals("Member limit reached.", body.message());
        assertEquals("/api/v1/members", body.path());
    }
}
