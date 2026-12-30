package com.gitlab.tirishin.temly.mail;

import com.gitlab.tirishin.temly.common.utils.DataMaskingUtils;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class SMTPService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final MessageSource messageSource;
    private final AccountClosureMailFormatter closureMailFormatter;

    @Value("${application.mail.from:no-reply@temly.local}")
    private String fromEmail;

    @Value("${application.frontend.url:http://localhost}")
    private String frontendUrl;

    @Value("${application.mail.logo-url}")
    private String logoUrl;

    @Value("${application.frontend.verification-path:/verify-email}")
    private String verificationPath;

    @Value("${application.frontend.password-reset-path:/reset-password}")
    private String passwordResetPath;

    @Value("${application.frontend.invitation-path:/invite}")
    private String invitationPath;

    @Value("${application.frontend.closure-cancellation-path:/cancel-account-closure}")
    private String closureCancellationPath;

    // The closure request is registered after the email is sent successfully.
    public void sendClosureCancellation(
            UserEntity user,
            String token,
            Instant deletionDeadline,
            List<ClosureWorkspaceDecision> workspaceDecisions,
            Locale locale
    ) {
        String url = UriComponentsBuilder.fromUriString(frontendUrl)
                .path(closureCancellationPath)
                .queryParam("token", token).toUriString();
        Context context = createMailContext(locale);
        context.setVariable("actionUrl", url);
        context.setVariable("deletionDeadline", closureMailFormatter.formatDeadline(deletionDeadline, locale));
        context.setVariable("workspaceDecisions", workspaceDecisions);
        String htmlContent = templateEngine.process("mail/account-closure", context);
        String subject = messageSource.getMessage("CLOSURE_MAIL_SUBJECT", null, locale);
        try {
            dispatchHtmlEmail(user.getId(), user.getEmail(), subject, htmlContent);
        } catch (MessagingException e) {
            throw new MailPreparationException("Failed to prepare account closure cancellation email", e);
        }
    }

    @Async("smtpTaskExecutor")
    public void sendVerificationEmail(UserEntity user, String rawToken, Locale locale) {
        String verificationUrl = UriComponentsBuilder.fromUriString(frontendUrl)
                .path(verificationPath)
                .queryParam("token", rawToken)
                .toUriString();

        Context context = createMailContext(locale);
        context.setVariable("firstName", user.getFirstName());
        context.setVariable("actionUrl", verificationUrl);

        String htmlContent = templateEngine.process("mail/verify-email", context);
        String subject = messageSource.getMessage("MAIL_VERIFICATION_SUBJECT", null, locale);

        sendHtmlEmail(user.getId(), user.getEmail(), subject, htmlContent);
    }

    @Async("smtpTaskExecutor")
    public void sendPasswordResetEmail(UserEntity user, String rawToken, Locale locale) {
        String resetUrl = UriComponentsBuilder.fromUriString(frontendUrl)
                .path(passwordResetPath)
                .queryParam("token", rawToken)
                .toUriString();

        Context context = createMailContext(locale);
        context.setVariable("firstName", user.getFirstName());
        context.setVariable("actionUrl", resetUrl);

        String htmlContent = templateEngine.process("mail/reset-password", context);
        String subject = messageSource.getMessage("MAIL_PASSWORD_RESET_SUBJECT", null, locale);

        sendHtmlEmail(user.getId(), user.getEmail(), subject, htmlContent);
    }

    @Async("smtpTaskExecutor")
    public void sendWorkspaceInviteEmail(
            UserEntity recipient,
            WorkspaceEntity workspace,
            UserEntity inviter,
            String rawToken,
            Locale locale
    ) {
        String inviteUrl = UriComponentsBuilder.fromUriString(frontendUrl)
                .path(invitationPath)
                .queryParam("token", rawToken)
                .toUriString();

        Context context = createMailContext(locale);
        context.setVariable("recipientName", recipient.getFirstName());
        context.setVariable("inviterName", inviter.getFullName());
        context.setVariable("workspaceName", workspace.getName());
        context.setVariable("actionUrl", inviteUrl);

        String htmlContent = templateEngine.process("mail/workspace-invite", context);
        String subject = messageSource.getMessage(
                "MAIL_INVITATION_SUBJECT",
                new Object[]{workspace.getName()},
                locale
        );

        sendHtmlEmail(recipient.getId(), recipient.getEmail(), subject, htmlContent);
    }

    private void sendHtmlEmail(long id, String to, String subject, String htmlContent) {
        try {
            dispatchHtmlEmail(id, to, subject, htmlContent);
        } catch (MessagingException e) {
            log.error("Failed to send email to user(id={}, email={})", id, DataMaskingUtils.maskEmail(to), e);
        }
    }

    public void sendClosureAborted(long userId, String email) {
        Locale locale = Locale.getDefault();
        Context context = createMailContext(locale);
        context.setVariable("message", messageSource.getMessage("CLOSURE_ABORTED_TEXT", null, locale));
        String htmlContent = templateEngine.process("mail/account-closure-aborted", context);
        String subject = messageSource.getMessage("CLOSURE_ABORTED_SUBJECT", null, locale);
        sendHtmlEmail(userId, email, subject, htmlContent);
    }

    public void sendClosureCancelled(long userId, String email, Locale locale) {
        Context context = createMailContext(locale);
        String htmlContent = templateEngine.process("mail/account-closure-cancelled", context);
        String subject = messageSource.getMessage("CLOSURE_CANCELLED_SUBJECT", null, locale);
        sendHtmlEmail(userId, email, subject, htmlContent);
    }

    private Context createMailContext(Locale locale) {
        Context context = new Context(locale);
        context.setVariable("logoUrl", logoUrl);
        return context;
    }

    private void dispatchHtmlEmail(long id, String to, String subject, String htmlContent) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(
                message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name()
        );
        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);
        mailSender.send(message);
        log.info("Email successfully dispatched to user(id={}, email={})", id, DataMaskingUtils.maskEmail(to));
    }
}
