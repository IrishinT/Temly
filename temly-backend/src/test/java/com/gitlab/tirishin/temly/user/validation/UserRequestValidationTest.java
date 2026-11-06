package com.gitlab.tirishin.temly.user.validation;

import com.gitlab.tirishin.temly.auth.dto.CreateUserRequest;
import com.gitlab.tirishin.temly.user.dto.UpdateProfileRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private Set<ConstraintViolation<CreateUserRequest>> validateRegistration(String email, String password) {
        return validator.validate(new CreateUserRequest("Иван", "Петров", email, password));
    }

    @Test
    void acceptsNamesWithLettersSpacesHyphensAndApostrophes() {
        assertTrue(validator.validate(new UpdateProfileRequest("Анна-Мария", "O'Neil")).isEmpty());
        assertTrue(validator.validate(new UpdateProfileRequest("Jean Luc", "Dr. Smith")).isEmpty());
    }

    @Test
    void rejectsNamesWithDigitsMarkupOrTooShortValues() {
        assertFalse(validator.validate(new UpdateProfileRequest("Ivan1", "Petrov")).isEmpty());
        assertFalse(validator.validate(new UpdateProfileRequest("<script>", "Petrov")).isEmpty());
        assertFalse(validator.validate(new UpdateProfileRequest("A", "Petrov")).isEmpty());
    }

    @Test
    void passwordLimitIsInCharsAndInUtf8Bytes() {
        // 35 кириллических букв (70 байт) + "1!" (2 байта) = 72 байта, 37 символов: допустимо
        assertTrue(validateRegistration("user@example.com", "Ж" + "а".repeat(34) + "1!").isEmpty());
        // 37 букв = 74 байта: слишком длинно для BCrypt
        assertFalse(validateRegistration("user@example.com", "Ж" + "а".repeat(36)).isEmpty());
        // 41 латинская буква: больше 40 символов
        assertFalse(validateRegistration("user@example.com", "a".repeat(41)).isEmpty());
        // Меньше 8 символов
        assertFalse(validateRegistration("user@example.com", "Short77").isEmpty());
    }

    @Test
    void strictEmailRequiresDotAndTld() {
        assertTrue(validateRegistration("user@example.com", "Password1").isEmpty());
        assertFalse(validateRegistration("user@localhost", "Password1").isEmpty());
        assertFalse(validateRegistration("a@b", "Password1").isEmpty());
    }
}
