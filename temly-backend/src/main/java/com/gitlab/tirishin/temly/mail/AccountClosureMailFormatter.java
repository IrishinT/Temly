package com.gitlab.tirishin.temly.mail;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
public class AccountClosureMailFormatter {

    public String formatDeadline(Instant deadline, Locale locale) {
        ZoneId zone = ZoneId.systemDefault();
        String pattern = locale.getLanguage().equals("ru")
                ? "d MMMM yyyy 'года', HH:mm"
                : "MMMM d, yyyy 'at' HH:mm";
        String formatted = DateTimeFormatter.ofPattern(pattern, locale).format(deadline.atZone(zone));
        return formatted + " (" + zone.getId() + ")";
    }
}
