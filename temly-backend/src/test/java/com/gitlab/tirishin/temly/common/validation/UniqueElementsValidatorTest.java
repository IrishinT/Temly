package com.gitlab.tirishin.temly.common.validation;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UniqueElementsValidatorTest {

    private final UniqueElementsValidator validator = new UniqueElementsValidator();

    @Test
    void acceptsNullAndUniqueCollectionsButRejectsDuplicates() {
        assertThat(validator.isValid(null, null)).isTrue();
        assertThat(validator.isValid(List.of(), null)).isTrue();
        assertThat(validator.isValid(List.of("DATE", "USER", "PROJECT"), null)).isTrue();
        assertThat(validator.isValid(List.of("DATE", "USER", "DATE"), null)).isFalse();
        assertThat(validator.isValid(Arrays.asList("DATE", null, null), null)).isFalse();
    }
}
