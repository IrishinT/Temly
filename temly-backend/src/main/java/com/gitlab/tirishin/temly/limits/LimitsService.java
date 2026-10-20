package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import org.springframework.stereotype.Service;

import java.util.function.LongSupplier;

/**
 * Проверка ограничений инстанса. Значения лимитов задаются в настройках application.limits.*.
 * Отрицательное значение лимита означает «без ограничений», 0 — «запрещено полностью».
 */
@Service
public class LimitsService {

    /**
     * Проверяет, что в лимит ещё помещается один новый элемент.
     * Текущее количество запрашивается, только если лимит задан: при «без ограничений»
     * запрос в БД не выполняется, при нулевом лимите он не нужен.
     *
     * @param limit        лимит; отрицательное значение — без ограничений
     * @param currentCount поставщик текущего количества (обычно count-запрос репозитория)
     * @param errorCode    код ошибки из ErrorCode, если лимит исчерпан
     */
    public void requireBelow(long limit, LongSupplier currentCount, String errorCode) {
        if (limit < 0) {
            return;
        }

        if (limit == 0) {
            throw new LimitExceededException(errorCode, "Limit is zero: operation is disabled");
        }

        long current = currentCount.getAsLong();
        if (current >= limit) {
            throw new LimitExceededException(errorCode, "Limit reached: " + current + " of " + limit);
        }
    }
}
