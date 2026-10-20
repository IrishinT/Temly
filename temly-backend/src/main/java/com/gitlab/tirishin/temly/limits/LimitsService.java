package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import com.gitlab.tirishin.temly.limits.dto.ConfigResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.function.LongSupplier;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.REGISTRATION_DISABLED;

/**
 * Проверка ограничений инстанса. Значения лимитов задаются в настройках application.limits.*.
 * Отрицательное значение лимита означает «без ограничений», 0 — «запрещено полностью».
 */
@Service
public class LimitsService {

    @Value("${application.limits.registration-enabled:true}")
    private boolean registrationEnabled;

    /**
     * Публичные настройки инстанса для экранов входа и регистрации
     */
    public ConfigResponse getPublicConfig() {
        return new ConfigResponse(registrationEnabled);
    }

    /**
     * Регистрация новых пользователей разрешена настройками инстанса
     */
    public void requireRegistrationEnabled() {
        if (!registrationEnabled) {
            throw new LimitExceededException(REGISTRATION_DISABLED,
                    "Registration is disabled by application.limits.registration-enabled");
        }
    }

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
