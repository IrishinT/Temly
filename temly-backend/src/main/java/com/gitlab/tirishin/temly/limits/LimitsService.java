package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import com.gitlab.tirishin.temly.limits.dto.ConfigResponse;
import com.gitlab.tirishin.temly.limits.dto.LimitsResponse;
import com.gitlab.tirishin.temly.limits.dto.WorkspaceUsageResponse;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.tag.TagRepository;
import com.gitlab.tirishin.temly.workspace.entity.InvitationStatus;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceInvitationRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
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
 * Проверка ограничений инстанса. Значения лимитов берутся из {@link LimitsProperties}.
 * Простые лимиты на количество проверяются общими методами {@link #requireBelow} и {@link #requireListWithin},
 * отдельные методы остались только для правил с собственной логикой.
 */
@Service
@RequiredArgsConstructor
public class LimitsService {

    private static final Duration MAX_START_SHIFT = Duration.ofHours(24);

    private final LimitsProperties limits;
    private final ClientRepository clientRepository;
    private final ProjectRepository projectRepository;
    private final TagRepository tagRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceInvitationRepository workspaceInvitationRepository;

    /**
     * Публичные настройки инстанса для экранов входа и регистрации
     */
    public ConfigResponse getPublicConfig() {
        return new ConfigResponse(limits.registrationEnabled(), allowedDomains());
    }

    /**
     * Ограничения для пользователя
     */
    public LimitsResponse getUserLimits() {
        return new LimitsResponse(
                limits.maxTagsPerEntry(),
                limits.maxBackdateDays(),
                limits.maxBatchSize(),
                limits.maxReportRangeDays()
        );
    }

    /**
     * Занятость ресурсов текущего пространства.
     */
    public WorkspaceUsageResponse getWorkspaceUsage() {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        return new WorkspaceUsageResponse(
                usageItem(limits.maxClientsPerWorkspace(), () -> clientRepository.countByWorkspaceId(workspaceId)),
                usageItem(limits.maxProjectsPerWorkspace(), () -> projectRepository.countByWorkspaceId(workspaceId)),
                usageItem(limits.maxTagsPerWorkspace(), () -> tagRepository.countByWorkspaceId(workspaceId)),
                usageItem(limits.maxMembersPerWorkspace(), () ->
                        workspaceMemberRepository.countByWorkspaceId(workspaceId)
                                + workspaceInvitationRepository.countByWorkspaceIdAndStatus(workspaceId, InvitationStatus.PENDING)
                )
        );
    }

    private WorkspaceUsageResponse.UsageItem usageItem(long limit, LongSupplier count) {
        if (limit < 0) {
            return new WorkspaceUsageResponse.UsageItem(null, limit);
        }
        return new WorkspaceUsageResponse.UsageItem(count.getAsLong(), limit);
    }

    /**
     * Регистрация новых пользователей разрешена настройками инстанса
     */
    public void requireRegistrationEnabled() {
        if (!limits.registrationEnabled()) {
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
        String domains = limits.registrationAllowedDomains();
        if (domains == null || domains.isBlank()) {
            return List.of();
        }

        return Arrays.stream(domains.split(","))
                .map(domain -> domain.trim().toLowerCase(Locale.ROOT))
                .map(domain -> domain.startsWith("@") ? domain.substring(1) : domain)
                .filter(domain -> !domain.isEmpty())
                .toList();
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
        long maxDays = limits.maxReportRangeDays();
        if (maxDays < 0) {
            return;
        }

        Duration range = Duration.between(from, to);
        if (range.compareTo(Duration.ofDays(maxDays)) > 0) {
            throw new BadRequestException(REPORT_RANGE_TOO_LARGE,
                    "Requested range " + range + " exceeds limit of " + maxDays + " days");
        }
    }

    public void requireManualStartWithinLimit(Instant startTime, Instant now) {
        if (startTime.isBefore(now.minus(MAX_START_SHIFT))) {
            throw new BadRequestException(ENTRY_TOO_OLD, "Manual entry started more than 24 hours ago");
        }
        requireStartWithinBackdateLimit(startTime);
    }

    public void requireStartShiftWithinLimit(Instant originalStartTime, Instant newStartTime) {
        if (Duration.between(originalStartTime, newStartTime).abs().compareTo(MAX_START_SHIFT) > 0) {
            throw new BadRequestException(ENTRY_START_SHIFT_TOO_LARGE,
                    "Start time differs from the original start by more than 24 hours");
        }
        requireStartWithinBackdateLimit(newStartTime);
    }

    /**
     * Проверяет, что начало записи не старше допустимого срока задним числом.
     * Отрицательный лимит означает без ограничений.
     *
     * @param startTime начало записи
     * @throws BadRequestException если запись начинается раньше допустимого срока (HTTP 400)
     */
    public void requireStartWithinBackdateLimit(Instant startTime) {
        long maxDays = limits.maxBackdateDays();
        if (maxDays < 0) {
            return;
        }

        Instant earliest = Instant.now().minus(Duration.ofDays(maxDays));
        if (startTime.isBefore(earliest)) {
            throw new BadRequestException(ENTRY_TOO_OLD,
                    "Start " + startTime + " is earlier than " + earliest);
        }
    }

    /**
     * Проверяет, что время и проект записи ещё можно менять. Правки разрешены только в пределах срока задним числом
     * (считается от начала записи), иначе часы старых записей можно переписать или перенести на другого клиента.
     * Отрицательный лимит означает без ограничений.
     *
     * @param originalStartTime исходное начало записи
     * @throws BadRequestException если запись старше срока (HTTP 400)
     */
    public void requireEntryUnlocked(Instant originalStartTime) {
        long maxDays = limits.maxBackdateDays();
        if (maxDays < 0) {
            return;
        }

        Instant earliest = Instant.now().minus(Duration.ofDays(maxDays));
        if (originalStartTime.isBefore(earliest)) {
            throw new BadRequestException(ENTRY_LOCKED,
                    "Entry started before " + earliest + " and is locked");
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
        long hours = limits.maxEntryDurationHours();
        return hours <= 0 ? -1 : hours * 3600;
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

    /**
     * Проверяет, что в списке не больше элементов, чем допускает лимит (HTTP 400).
     *
     * @param limit     лимит; отрицательное значение — без ограничений
     * @param items     проверяемые элементы (идентификаторы из запроса или загруженные записи)
     * @param errorCode код ошибки из ErrorCode, если элементов больше лимита
     * @throws BadRequestException если элементов больше лимита
     */
    public void requireListWithin(long limit, Collection<?> items, String errorCode) {
        if (limit >= 0 && items.size() > limit) {
            throw new BadRequestException(errorCode, "Selection exceeds limit of " + limit + " rows");
        }
    }

    /**
     * Страница выборки для запроса с лимитом строк. Берётся на одну строку больше лимита,
     * чтобы по её наличию понять, что лимит превышен (проверяется затем через {@link #requireListWithin}).
     * Без лимита выборка не ограничивается.
     *
     * @param limit лимит строк; отрицательное значение — без ограничений
     */
    public Pageable rowsPage(long limit) {
        if (limit < 0) {
            return Pageable.unpaged();
        }
        return PageRequest.of(0, (int) (Math.min(limit, Integer.MAX_VALUE - 1) + 1));
    }
}
