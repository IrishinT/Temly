package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import com.gitlab.tirishin.temly.limits.dto.ConfigResponse;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.LongSupplier;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

/**
 * Проверка ограничений инстанса. Значения лимитов задаются в настройках application.limits.*.
 * Отрицательное значение лимита означает «без ограничений», 0 — «запрещено полностью».
 */
@Service
public class LimitsService {

    @Value("${application.limits.registration-enabled:true}")
    private boolean registrationEnabled;

    @Value("${application.limits.registration-allowed-domains:}")
    private String registrationAllowedDomains;

    @Value("${application.limits.max-users:-1}")
    private long maxUsers;

    @Value("${application.limits.max-team-workspaces-per-user:2}")
    private long maxTeamWorkspacesPerUser;

    @Value("${application.limits.max-team-workspaces:-1}")
    private long maxTeamWorkspaces;

    @Value("${application.limits.max-members-per-workspace:30}")
    private long maxMembersPerWorkspace;

    @Value("${application.limits.max-report-range-days:366}")
    private long maxReportRangeDays;

    @Value("${application.limits.max-report-rows:500000}")
    private long maxReportRows;

    @Value("${application.limits.max-export-rows:500000}")
    private long maxExportRows;

    @Value("${application.limits.max-batch-size:100}")
    private long maxBatchSize;

    @Value("${application.limits.max-tags-per-entry:4}")
    private long maxTagsPerEntry;

    @Value("${application.limits.max-entry-duration-hours:24}")
    private long maxEntryDurationHours;

    @Value("${application.limits.max-backdate-days:30}")
    private long maxBackdateDays;

    /**
     * Публичные настройки инстанса для экранов входа и регистрации
     */
    public ConfigResponse getPublicConfig() {
        return new ConfigResponse(registrationEnabled, allowedDomains());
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
     * Домен почты входит в список разрешённых для регистрации.
     * Пустой список означает любой домен; домен сравнивается целиком, поддомены не подходят.
     *
     * @param email адрес, уже приведенный к нижнему регистру (допустим любой регистр, он нормализуется)
     */
    public void requireEmailDomainAllowed(String email) {
        List<String> allowed = allowedDomains();
        if (allowed.isEmpty()) {
            return;
        }

        String normalized = email.trim().toLowerCase(Locale.ROOT);
        int at = normalized.lastIndexOf('@');
        String domain = at >= 0 ? normalized.substring(at + 1) : "";

        if (!allowed.contains(domain)) {
            throw new LimitExceededException(REGISTRATION_DOMAIN_NOT_ALLOWED,
                    "Email domain is not allowed: " + domain);
        }
    }

    private List<String> allowedDomains() {
        if (registrationAllowedDomains == null || registrationAllowedDomains.isBlank()) {
            return List.of();
        }

        return Arrays.stream(registrationAllowedDomains.split(","))
                .map(domain -> domain.trim().toLowerCase(Locale.ROOT))
                .map(domain -> domain.startsWith("@") ? domain.substring(1) : domain)
                .filter(domain -> !domain.isEmpty())
                .toList();
    }

    /**
     * На инстансе ещё есть место для нового аккаунта (учитываются все аккаунты, в том числе неподтверждённые).
     * Проверка не атомарна: при одновременных регистрациях лимит может быть превышен на их число.
     *
     * @param currentUsers поставщик текущего числа пользователей; вызывается, только если лимит задан
     */
    public void requireUserLimitNotReached(LongSupplier currentUsers) {
        requireBelow(maxUsers, currentUsers, USER_LIMIT_REACHED);
    }

    /**
     * Пользователь может создать ещё один командный воркспейс. Личные воркспейсы не учитываются,
     * считаются только командные, где пользователь OWNER.
     *
     * @param currentWorkspaces поставщик числа командных воркспейсов пользователя; вызывается, только если лимит задан
     */
    public void requireTeamWorkspaceLimitNotReached(LongSupplier currentWorkspaces) {
        requireBelow(maxTeamWorkspacesPerUser, currentWorkspaces, WORKSPACE_LIMIT_REACHED);
    }

    /**
     * На сервере ещё есть место для нового рабочего пространства. Личные воркспейсы не учитываются.
     *
     * @param currentWorkspaces поставщик числа рабочих пространств на сервере; вызывается, только если лимит задан
     */
    public void requireTeamWorkspacesLimitNotReached(LongSupplier currentWorkspaces) {
        requireBelow(maxTeamWorkspaces, currentWorkspaces, TEAM_WORKSPACE_LIMIT_REACHED);
    }

    /**
     * В рабочем пространстве ещё есть место для нового участника. Владелец тоже считается участником.
     *
     * @param currentMembers поставщик числа участников пространства; вызывается, только если лимит задан
     */
    public void requireMemberLimitNotReached(LongSupplier currentMembers) {
        requireBelow(maxMembersPerWorkspace, currentMembers, MEMBER_LIMIT_REACHED);
    }

    /**
     * Проверяет, что период отчёта или выборки не длиннее лимита. Вызывается после проверки корректности дат,
     * поэтому from всегда раньше to. Ноль означает, что любой период запрещён.
     *
     * @param from начало периода
     * @param to   конец периода
     * @throws BadRequestException если период длиннее лимита (HTTP 400)
     */
    public void requireReportRangeWithinLimit(Instant from, Instant to) {
        if (maxReportRangeDays < 0) {
            return;
        }

        Duration range = Duration.between(from, to);
        if (range.compareTo(Duration.ofDays(maxReportRangeDays)) > 0) {
            throw new BadRequestException(REPORT_RANGE_TOO_LARGE,
                    "Requested range " + range + " exceeds limit of " + maxReportRangeDays + " days");
        }
    }

    /**
     * Страница выборки записей для отчёта, дашборда и периода. Берётся на одну строку больше лимита,
     * чтобы по её наличию понять, что лимит превышен. Без лимита выборка не ограничивается.
     */
    public Pageable reportRowsPage() {
        return rowsPage(maxReportRows);
    }

    /**
     * Страница выборки записей для Excel-выгрузки: см. {@link #reportRowsPage()}.
     */
    public Pageable exportRowsPage() {
        return rowsPage(maxExportRows);
    }

    /**
     * Проверяет, что отчёт, дашборд или выборка за период не превышает лимит строк.
     * Вызывается после загрузки страницы из {@link #reportRowsPage()}.
     *
     * @param rows загруженные записи
     * @throws BadRequestException если записей больше лимита (HTTP 400)
     */
    public void requireReportRowsWithinLimit(List<?> rows) {
        requireRowsWithinLimit(rows, maxReportRows, REPORT_TOO_LARGE);
    }

    /**
     * Проверяет, что Excel-выгрузка не превышает лимит строк.
     * Вызывается после загрузки страницы из {@link #exportRowsPage()}.
     *
     * @param rows загруженные записи
     * @throws BadRequestException если записей больше лимита (HTTP 400)
     */
    public void requireExportRowsWithinLimit(List<?> rows) {
        requireRowsWithinLimit(rows, maxExportRows, EXPORT_TOO_LARGE);
    }

    /**
     * Проверяет, что батч-операция не затрагивает больше записей, чем допускает лимит.
     *
     * @param ids идентификаторы записей из запроса
     * @throws BadRequestException если записей больше лимита (HTTP 400)
     */
    public void requireBatchSizeWithinLimit(Collection<Long> ids) {
        requireRowsWithinLimit(ids, maxBatchSize, BATCH_TOO_LARGE);
    }

    /**
     * Проверяет, что количество тегов соответсвует лимиту по тегам.
     *
     * @param tagIds идентификаторы тегов из запроса
     * @throws BadRequestException если записей тегов лимита (HTTP 400)
     */
    public void requireTagsCountWithinLimit(Collection<Long> tagIds) {
        requireRowsWithinLimit(tagIds, maxTagsPerEntry, TOO_MANY_TAGS);
    }

    /**
     * Проверяет, что начало записи не старше допустимого срока задним числом.
     * Отрицательный лимит означает без ограничений.
     *
     * @param startTime начало записи
     * @throws BadRequestException если запись начинается раньше допустимого срока (HTTP 400)
     */
    public void requireStartWithinBackdateLimit(Instant startTime) {
        if (maxBackdateDays < 0) {
            return;
        }

        Instant earliest = Instant.now().minus(Duration.ofDays(maxBackdateDays));
        if (startTime.isBefore(earliest)) {
            throw new BadRequestException(ENTRY_TOO_OLD,
                    "Start " + startTime + " is earlier than " + earliest);
        }
    }

    private static Pageable rowsPage(long limit) {
        if (limit < 0) {
            return Pageable.unpaged();
        }
        return PageRequest.of(0, (int) (Math.min(limit, Integer.MAX_VALUE - 1) + 1));
    }

    private static void requireRowsWithinLimit(Collection<?> rows, long limit, String errorCode) {
        if (limit >= 0 && rows.size() > limit) {
            throw new BadRequestException(errorCode, "Selection exceeds limit of " + limit + " rows");
        }
    }

    /**
     * Проверяет, что длительность записи не превышает лимит.
     *
     * @param durationInSeconds длительность записи в секундах
     */
    public void requireDurationWithinLimit(long durationInSeconds) {
        long maxSeconds = getMaxEntryDurationSeconds();
        if (maxSeconds < 0) {
            return;
        }

        if (durationInSeconds > maxSeconds) {
            throw new BadRequestException(TOO_LONG_DURATION,
                    "Duration " + durationInSeconds + "s exceeds limit of " + maxSeconds + "s");
        }
    }

    /**
     * Максимальная длительность записи в секундах. Значение 0 или меньше означает без ограничений.
     *
     * @return лимит в секундах или -1, если ограничения нет
     */
    public long getMaxEntryDurationSeconds() {
        return maxEntryDurationHours <= 0 ? -1 : maxEntryDurationHours * 3600;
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
