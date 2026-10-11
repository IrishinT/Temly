package com.gitlab.tirishin.temly.services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class SMTPService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final MessageSource messageSource;

    @Value("${application.mail.from:no-reply@temly.local}")
    private String fromEmail;

    @Value("${application.frontend.url:http://localhost}")
    private String frontendUrl;

    @Value("${application.frontend.verification-path:/verify-email}")
    private String verificationPath;

    @Value("${application.frontend.password-reset-path:/reset-password}")
    private String passwordResetPath;

    @Async("smtpTaskExecutor")
    public void sendVerificationEmail(String toEmail, String firstName, String rawToken) {
        String verificationUrl = UriComponentsBuilder.fromUriString(frontendUrl)
                .path(verificationPath)
                .queryParam("token", rawToken)
                .toUriString();

        Locale locale = LocaleContextHolder.getLocale();
        Context context = new Context(locale);
        context.setVariable("firstName", firstName);
        context.setVariable("actionUrl", verificationUrl);

        String htmlContent = templateEngine.process("mail/verify-email", context);
        String subject = messageSource.getMessage("MAIL_VERIFICATION_SUBJECT", null, locale);

        sendHtmlEmail(toEmail, subject, htmlContent);
    }

    @Async("smtpTaskExecutor")
    public void sendPasswordResetEmail(String toEmail, String firstName, String rawToken) {
        String resetUrl = UriComponentsBuilder.fromUriString(frontendUrl)
                .path(passwordResetPath)
                .queryParam("token", rawToken)
                .toUriString();

        Locale locale = LocaleContextHolder.getLocale();
        Context context = new Context(locale);
        context.setVariable("firstName", firstName);
        context.setVariable("actionUrl", resetUrl);

        String htmlContent = templateEngine.process("mail/reset-password", context);
        String subject = messageSource.getMessage("MAIL_PASSWORD_RESET_SUBJECT", null, locale);

        sendHtmlEmail(toEmail, subject, htmlContent);
    }

    private void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("Email successfully dispatched to {}", to);
        } catch (MessagingException e) {
            log.error("Failed to send email to {}", to, e);
        }
    }
}