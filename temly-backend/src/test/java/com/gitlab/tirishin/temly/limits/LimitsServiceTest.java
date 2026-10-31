package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class LimitsServiceTest {

    private static final String CODE = "SOME_LIMIT_REACHED";

    private final LimitsService limitsService = new LimitsService();

    @Test
    void shouldExposeRegistrationFlagInPublicConfig() {
        ReflectionTestUtils.setField(limitsService, "registrationEnabled", false);

        assertFalse(limitsService.getPublicConfig().registrationEnabled());

        ReflectionTestUtils.setField(limitsService, "registrationEnabled", true);

        assertTrue(limitsService.getPublicConfig().registrationEnabled());
    }

    @Test
    void shouldAllowRegistrationWhenEnabled() {
        ReflectionTestUtils.setField(limitsService, "registrationEnabled", true);

        assertDoesNotThrow(limitsService::requireRegistrationEnabled);
    }

    @Test
    void shouldRejectRegistrationWhenDisabled() {
        ReflectionTestUtils.setField(limitsService, "registrationEnabled", false);

        LimitExceededException ex = assertThrows(LimitExceededException.class,
                limitsService::requireRegistrationEnabled);

        assertEquals("REGISTRATION_DISABLED", ex.getErrorCode());
    }

    @Test
    void shouldExposeNormalizedAllowedDomainsInPublicConfig() {
        ReflectionTestUtils.setField(limitsService, "registrationAllowedDomains", " Company.RU , @partner.com ,, ");

        assertEquals(List.of("company.ru", "partner.com"),
                limitsService.getPublicConfig().registrationAllowedDomains());
    }

    @Test
    void shouldExposeEmptyDomainListWhenNotConfigured() {
        ReflectionTestUtils.setField(limitsService, "registrationAllowedDomains", null);

        assertTrue(limitsService.getPublicConfig().registrationAllowedDomains().isEmpty());
    }

    @Test
    void shouldNotCountUsersWhenUserLimitIsUnlimited() {
        ReflectionTestUtils.setField(limitsService, "maxUsers", -1L);

        assertDoesNotThrow(() -> limitsService.requireUserLimitNotReached(() -> {
            throw new AssertionError("count must not be called");
        }));
    }

    @Test
    void shouldAllowRegistrationWhileBelowUserLimit() {
        ReflectionTestUtils.setField(limitsService, "maxUsers", 10L);

        assertDoesNotThrow(() -> limitsService.requireUserLimitNotReached(() -> 9));
    }

    @Test
    void shouldRejectRegistrationWhenUserLimitIsReached() {
        ReflectionTestUtils.setField(limitsService, "maxUsers", 10L);

        LimitExceededException ex = assertThrows(LimitExceededException.class,
                () -> limitsService.requireUserLimitNotReached(() -> 10));

        assertEquals("USER_LIMIT_REACHED", ex.getErrorCode());
    }

    @Test
    void shouldNotCheckReportRangeWhenUnlimited() {
        ReflectionTestUtils.setField(limitsService, "maxReportRangeDays", -1L);

        Instant from = Instant.parse("2020-01-01T00:00:00Z");
        assertDoesNotThrow(() -> limitsService.requireReportRangeWithinLimit(from, from.plus(Duration.ofDays(3650))));
    }

    @Test
    void shouldAllowRangeUpToLimitAndRejectLongerRange() {
        ReflectionTestUtils.setField(limitsService, "maxReportRangeDays", 31L);

        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        assertDoesNotThrow(() -> limitsService.requireReportRangeWithinLimit(from, from.plus(Duration.ofDays(31))));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                limitsService.requireReportRangeWithinLimit(from, from.plus(Duration.ofDays(31)).plusSeconds(1)));

        assertEquals("REPORT_RANGE_TOO_LARGE", ex.getErrorCode());
    }

    @Test
    void shouldRejectAnyRangeWhenReportRangeLimitIsZero() {
        ReflectionTestUtils.setField(limitsService, "maxReportRangeDays", 0L);

        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        assertThrows(BadRequestException.class, () ->
                limitsService.requireReportRangeWithinLimit(from, from.plusSeconds(1)));
    }

    @Test
    void shouldAllowAnyDomainWhenListIsEmpty() {
        ReflectionTestUtils.setField(limitsService, "registrationAllowedDomains", "");

        assertDoesNotThrow(() -> limitsService.requireEmailDomainAllowed("user@anything.org"));
    }

    @Test
    void shouldAllowDomainFromListIgnoringCaseAndSpaces() {
        ReflectionTestUtils.setField(limitsService, "registrationAllowedDomains", " Company.RU , @partner.com ");

        assertDoesNotThrow(() -> limitsService.requireEmailDomainAllowed("ivan@company.ru"));
        assertDoesNotThrow(() -> limitsService.requireEmailDomainAllowed("Anna@PARTNER.com"));
    }

    @Test
    void shouldRejectDomainOutsideList() {
        ReflectionTestUtils.setField(limitsService, "registrationAllowedDomains", "company.ru");

        LimitExceededException ex = assertThrows(LimitExceededException.class,
                () -> limitsService.requireEmailDomainAllowed("user@example.com"));

        assertEquals("REGISTRATION_DOMAIN_NOT_ALLOWED", ex.getErrorCode());
    }

    @Test
    void shouldMatchWholeDomainOnly() {
        ReflectionTestUtils.setField(limitsService, "registrationAllowedDomains", "company.ru");

        assertThrows(LimitExceededException.class,
                () -> limitsService.requireEmailDomainAllowed("user@mail.company.ru"));
        assertThrows(LimitExceededException.class,
                () -> limitsService.requireEmailDomainAllowed("user@evilcompany.ru"));
        assertThrows(LimitExceededException.class,
                () -> limitsService.requireEmailDomainAllowed("user@company.ru.evil.com"));
    }

    @Test
    void shouldNotCountWhenLimitIsUnlimited() {
        AtomicInteger calls = new AtomicInteger();

        assertDoesNotThrow(() -> limitsService.requireBelow(-1, () -> {
            calls.incrementAndGet();
            return 1_000_000;
        }, CODE));

        assertEquals(0, calls.get());
    }

    @Test
    void shouldPassWhenCurrentIsBelowLimit() {
        assertDoesNotThrow(() -> limitsService.requireBelow(3, () -> 2, CODE));
    }

    @Test
    void shouldThrowWhenCurrentEqualsLimit() {
        LimitExceededException ex = assertThrows(LimitExceededException.class,
                () -> limitsService.requireBelow(3, () -> 3, CODE));

        assertEquals(CODE, ex.getErrorCode());
    }

    @Test
    void shouldThrowWhenCurrentExceedsLimit() {
        assertThrows(LimitExceededException.class,
                () -> limitsService.requireBelow(3, () -> 5, CODE));
    }

    @Test
    void shouldForbidWithoutCountingWhenLimitIsZero() {
        AtomicInteger calls = new AtomicInteger();

        LimitExceededException ex = assertThrows(LimitExceededException.class,
                () -> limitsService.requireBelow(0, () -> {
                    calls.incrementAndGet();
                    return 0;
                }, CODE));

        assertEquals(CODE, ex.getErrorCode());
        assertEquals(0, calls.get());
    }

    @Test
    void shouldNotCountTeamWorkspacesWhenUnlimited() {
        ReflectionTestUtils.setField(limitsService, "maxTeamWorkspacesPerUser", -1L);

        assertDoesNotThrow(() -> limitsService.requireTeamWorkspaceLimitNotReached(() -> {
            throw new AssertionError("count must not be called");
        }));
    }

    @Test
    void shouldAllowTeamWorkspaceWhileBelowLimit() {
        ReflectionTestUtils.setField(limitsService, "maxTeamWorkspacesPerUser", 2L);

        assertDoesNotThrow(() -> limitsService.requireTeamWorkspaceLimitNotReached(() -> 1));
    }

    @Test
    void shouldRejectTeamWorkspaceWhenLimitIsReached() {
        ReflectionTestUtils.setField(limitsService, "maxTeamWorkspacesPerUser", 2L);

        LimitExceededException ex = assertThrows(LimitExceededException.class,
                () -> limitsService.requireTeamWorkspaceLimitNotReached(() -> 2));

        assertEquals("WORKSPACE_LIMIT_REACHED", ex.getErrorCode());
    }

    @Test
    void shouldNotCountServerTeamWorkspacesWhenUnlimited() {
        ReflectionTestUtils.setField(limitsService, "maxTeamWorkspaces", -1L);

        assertDoesNotThrow(() -> limitsService.requireTeamWorkspacesLimitNotReached(() -> {
            throw new AssertionError("count must not be called");
        }));
    }

    @Test
    void shouldAllowServerTeamWorkspaceWhileBelowLimit() {
        ReflectionTestUtils.setField(limitsService, "maxTeamWorkspaces", 5L);

        assertDoesNotThrow(() -> limitsService.requireTeamWorkspacesLimitNotReached(() -> 4));
    }

    @Test
    void shouldRejectServerTeamWorkspaceWhenLimitIsReached() {
        ReflectionTestUtils.setField(limitsService, "maxTeamWorkspaces", 5L);

        LimitExceededException ex = assertThrows(LimitExceededException.class,
                () -> limitsService.requireTeamWorkspacesLimitNotReached(() -> 5));

        assertEquals("TEAM_WORKSPACE_LIMIT_REACHED", ex.getErrorCode());
    }

    @Test
    void shouldNotCountMembersWhenUnlimited() {
        ReflectionTestUtils.setField(limitsService, "maxMembersPerWorkspace", -1L);

        assertDoesNotThrow(() -> limitsService.requireMemberLimitNotReached(() -> {
            throw new AssertionError("count must not be called");
        }));
    }

    @Test
    void shouldAllowMemberWhileBelowLimit() {
        ReflectionTestUtils.setField(limitsService, "maxMembersPerWorkspace", 5L);

        assertDoesNotThrow(() -> limitsService.requireMemberLimitNotReached(() -> 4));
    }

    @Test
    void shouldRejectMemberWhenLimitIsReached() {
        ReflectionTestUtils.setField(limitsService, "maxMembersPerWorkspace", 5L);

        LimitExceededException ex = assertThrows(LimitExceededException.class,
                () -> limitsService.requireMemberLimitNotReached(() -> 5));

        assertEquals("MEMBER_LIMIT_REACHED", ex.getErrorCode());
    }

    @Test
    void shouldNotLimitReportRowsWhenUnlimited() {
        ReflectionTestUtils.setField(limitsService, "maxReportRows", -1L);

        assertTrue(limitsService.reportRowsPage().isUnpaged());
        assertDoesNotThrow(() -> limitsService.requireReportRowsWithinLimit(rows(1000)));
    }

    @Test
    void shouldFetchOneRowMoreThanReportLimit() {
        ReflectionTestUtils.setField(limitsService, "maxReportRows", 10L);

        assertEquals(11, limitsService.reportRowsPage().getPageSize());
    }

    @Test
    void shouldAcceptReportRowsUpToLimitAndRejectOneMore() {
        ReflectionTestUtils.setField(limitsService, "maxReportRows", 10L);

        assertDoesNotThrow(() -> limitsService.requireReportRowsWithinLimit(rows(10)));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> limitsService.requireReportRowsWithinLimit(rows(11)));

        assertEquals("REPORT_TOO_LARGE", ex.getErrorCode());
    }

    @Test
    void shouldRejectAnyReportRowsWhenLimitIsZero() {
        ReflectionTestUtils.setField(limitsService, "maxReportRows", 0L);

        assertEquals(1, limitsService.reportRowsPage().getPageSize());
        assertDoesNotThrow(() -> limitsService.requireReportRowsWithinLimit(rows(0)));
        assertThrows(BadRequestException.class, () -> limitsService.requireReportRowsWithinLimit(rows(1)));
    }

    @Test
    void shouldRejectExportWithMoreRowsThanLimit() {
        ReflectionTestUtils.setField(limitsService, "maxExportRows", 2L);

        assertDoesNotThrow(() -> limitsService.requireExportRowsWithinLimit(rows(2)));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> limitsService.requireExportRowsWithinLimit(rows(3)));

        assertEquals("EXPORT_TOO_LARGE", ex.getErrorCode());
    }

    @Test
    void shouldRejectBatchOnlyWhenLargerThanLimit() {
        ReflectionTestUtils.setField(limitsService, "maxBatchSize", 2L);

        assertDoesNotThrow(() -> limitsService.requireBatchSizeWithinLimit(List.of(1L, 2L)));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> limitsService.requireBatchSizeWithinLimit(List.of(1L, 2L, 3L)));

        assertEquals("BATCH_TOO_LARGE", ex.getErrorCode());
    }

    private static List<String> rows(int count) {
        return Collections.nCopies(count, "row");
    }
}
