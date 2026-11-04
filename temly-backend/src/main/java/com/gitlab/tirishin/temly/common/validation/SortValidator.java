package com.gitlab.tirishin.temly.common.validation;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ErrorCode;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class SortValidator {

    private SortValidator() {}

    /**
     * Проверяет, что все поля в запросе сортировки входят в белый список разрешённых полей.
     */
    public static void validateSort(Sort sort, Set<String> allowedProperties) {
        if (sort == null || sort.isUnsorted()) {
            return;
        }

        for (Sort.Order order : sort) {
            if (!allowedProperties.contains(order.getProperty())) {
                throw new BadRequestException(
                        ErrorCode.INVALID_SORT,
                        String.format("Sorting by property '%s' is not allowed", order.getProperty())
                );
            }
        }
    }
}