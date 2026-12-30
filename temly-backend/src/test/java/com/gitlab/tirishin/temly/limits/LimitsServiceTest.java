package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Правила лимитов без Spring и без БД. Репозитории здесь не нужны: проверяемые методы их не используют.
 */
class LimitsServiceTest {

    private static final String CODE = "SOME_LIMIT_REACHED";

    @Test
    void requireBelow_unlimitedDoesNotCount() {
        LimitsService service = service(limits(true, "", 366, 30, 24));

        assertDoesNotThrow(() -> service.requireBelow(-1, () -> {
            throw new AssertionError("count must not be called");
        }, CODE));
    }

    @Test
    void requireBelow_zeroForbidsWithoutCounting() {
        LimitsService service = service(limits(true, "", 366, 30, 24));

        LimitExceededException ex = assertThrows(LimitExceededException.class, () ->
                service.requireBelow(0, () -> {
                    throw new AssertionError("count must not be called");
                }, CODE));

        assertEquals(CODE, ex.getErrorCode());
    }

    @Test
    void requireBelow_allowsLastItemAndRejectsTheOneAfter() {
        LimitsService service = service(limits(true, "", 366, 30, 24));

        assertDoesNotThrow(() -> service.requireBelow(5, () -> 4, CODE));
        assertThrows(LimitExceededException.class, () -> service.requireBelow(5, () -> 5, CODE));
    }

    @Test
    void requireListWithin_checksBoundaryAndPagesOneExtraRow() {
        LimitsService service = service(limits(true, "", 366, 30, 24));

        assertDoesNotThrow(() -> service.requireListWithin(2, List.of(1, 2), REPORT_TOO_LARGE));
        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                service.requireListWithin(2, List.of(1, 2, 3), REPORT_TOO_LARGE));
        assertEquals(REPORT_TOO_LARGE, ex.getErrorCode());

        Pageable page = service.rowsPage(2);
        assertEquals(3, page.getPageSize());
        assertTrue(service.rowsPage(-1).isUnpaged());
    }

    @Test
    void registrationDisabled_isRejected() {
        LimitsService service = service(limits(false, "", 366, 30, 24));

        LimitExceededException ex = assertThrows(LimitExceededException.class, service::requireRegistrationEnabled);

        assertEquals(REGISTRATION_DISABLED, ex.getErrorCode());
    }

    @Test
    void emailDomain_isCaseInsensitiveAndMatchesWholeDomainOnly() {
        LimitsService service = service(limits(true, " Company.RU , @partner.com ,, ", 366, 30, 24));

        assertDoesNotThrow(() -> service.requireEmailDomainAllowed("User@COMPANY.ru"));
        assertDoesNotThrow(() -> service.requireEmailDomainAllowed("a@partner.com"));

        LimitExceededException sub = assertThrows(LimitExceededException.class, () ->
                service.requireEmailDomainAllowed("a@mail.company.ru"));
        assertEquals(REGISTRATION_DOMAIN_NOT_ALLOWED, sub.getErrorCode());
    }

    @Test
    void emailDomain_emptyListAllowsAnyDomain() {
        LimitsService service = service(limits(true, "", 366, 30, 24));

        assertDoesNotThrow(() -> service.requireEmailDomainAllowed("someone@anywhere.org"));
    }

    @Test
    void reportRange_boundaryIsInclusive() {
        LimitsService service = service(limits(true, "", 366, 30, 24));
        Instant from = Instant.parse("2026-01-01T00:00:00Z");

        assertDoesNotThrow(() -> service.requireReportRangeWithinLimit(from, from.plus(Duration.ofDays(366))));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                service.requireReportRangeWithinLimit(from, from.plus(Duration.ofDays(366)).plusSeconds(1)));
        assertEquals(REPORT_RANGE_TOO_LARGE, ex.getErrorCode());
    }

    @Test
    void backdate_andLockedEntries_useTheSameWindow() {
        LimitsService service = service(limits(true, "", 366, 30, 24));
        Instant now = Instant.now();

        assertDoesNotThrow(() -> service.requireStartWithinBackdateLimit(now.minus(Duration.ofDays(29))));
        assertDoesNotThrow(() -> service.requireEntryUnlocked(now.minus(Duration.ofDays(29))));

        BadRequestException tooOld = assertThrows(BadRequestException.class, () ->
                service.requireStartWithinBackdateLimit(now.minus(Duration.ofDays(31))));
        assertEquals(ENTRY_TOO_OLD, tooOld.getErrorCode());

        BadRequestException locked = assertThrows(BadRequestException.class, () ->
                service.requireEntryUnlocked(now.minus(Duration.ofDays(31))));
        assertEquals(ENTRY_LOCKED, locked.getErrorCode());
    }

    @Test
    void manualStart_allowsExactly24HoursAndRejectsOneSecondEarlier() {
        LimitsService service = service(limits(true, "", 366, 30, 24));
        Instant now = Instant.now();
        Instant boundary = now.minus(Duration.ofHours(24));

        assertDoesNotThrow(() -> service.requireManualStartWithinLimit(boundary, now));
        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                service.requireManualStartWithinLimit(boundary.minusSeconds(1), now));
        assertEquals(ENTRY_TOO_OLD, ex.getErrorCode());
    }

    @Test
    void duration_boundaryAndZeroHoursMeansUnlimited() {
        LimitsService service = service(limits(true, "", 366, 30, 24));

        assertEquals(24 * 3600L, service.getMaxEntryDurationSeconds());
        assertDoesNotThrow(() -> service.requireDurationWithinLimit(24 * 3600L));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                service.requireDurationWithinLimit(24 * 3600L + 1));
        assertEquals(TOO_LONG_DURATION, ex.getErrorCode());

        LimitsService unlimited = service(limits(true, "", 366, 30, 0));
        assertEquals(-1L, unlimited.getMaxEntryDurationSeconds());
        assertDoesNotThrow(() -> unlimited.requireDurationWithinLimit(Long.MAX_VALUE / 2));
    }

    private static LimitsService service(LimitsProperties props) {
        return new LimitsService(props, null, null, null, null, null);
    }

    /**
     * Лимиты для проверок, которым нужны только эти значения; остальные взяты по умолчанию из application.properties
     */
    private static LimitsProperties limits(boolean registrationEnabled, String domains,
                                           long reportRangeDays, long backdateDays, long durationHours) {
        return new LimitsProperties(registrationEnabled, domains, -1, 2, -1, 30,
                reportRangeDays, 500_000, 500_000, 100, 4, durationHours, backdateDays, 30,
                -1, -1, -1, 500, -1, 31, 2, 500, 20, 7);
    }
}
