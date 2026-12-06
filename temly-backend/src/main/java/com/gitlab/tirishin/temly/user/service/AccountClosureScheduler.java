package com.gitlab.tirishin.temly.user.service;

import com.gitlab.tirishin.temly.mail.SMTPService;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class AccountClosureScheduler {
    private final UserRepository users;
    private final AccountClosureFinalizer finalizer;
    private final SMTPService mail;

    @Scheduled(fixedDelayString = "${application.account-closure.check-interval}",
            initialDelayString = "${application.account-closure.check-interval}")
    public void processExpired() {
        long afterId = 0;
        List<Long> batch;
        do {
            batch = users.findNextExpiredAccountClosureIds(afterId);
            for (Long id : batch) {
                afterId = id;
                try {
                    finalizer.finish(id).ifPresent(email -> mail.sendClosureAborted(id, email));
                } catch (RuntimeException error) {
                    log.error("Failed to process account closure for user id={}", id, error);
                }
            }
        } while (batch.size() == 100);
    }
}
