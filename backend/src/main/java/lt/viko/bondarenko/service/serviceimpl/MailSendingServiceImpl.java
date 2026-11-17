package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.enums.report.ReportType;
import lt.viko.bondarenko.exception.MailServiceException;
import lt.viko.bondarenko.service.MailSendingService;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;


@Slf4j
@Service
@RequiredArgsConstructor
public class MailSendingServiceImpl implements MailSendingService {

    @Value("${application.name}")
    private String company;

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    public void sendCode(String toEmail, String code){

        Context context = new Context();
        context.setVariable("approvalCode", code);
        context.setVariable("companyName", company);
        String html = templateEngine.process("templateHtml", context);

        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");

        try {
            log.info("sending verification code for email: {}", toEmail);

            helper.setText(html, true);
            helper.setTo(toEmail);
            helper.setSubject("Welcome to Our Service!");
            mailSender.send(mimeMessage);

            log.info("verification email was successfully sent to email {}:", toEmail);
        } catch (Exception e) {
            log.error("Exception occurred while sending verification email to {}. Exception details: {}", toEmail, e.getMessage());
            throw new MailServiceException("Exception occurred while sending verification email to " + toEmail);
        }
    }

    @Override
    public void sendProjectInvitation(String toEmail, String recipientName, String projectTitle, String inviterName,
            String invitationUrl) {
        Context context = new Context();
        context.setVariable("companyName", company);
        context.setVariable("recipientName", recipientName);
        context.setVariable("projectTitle", projectTitle);
        context.setVariable("inviterName", inviterName);
        context.setVariable("invitationUrl", invitationUrl);
        String html = templateEngine.process("projectInvitationHtml", context);

        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");

        try {
            log.info("sending project invitation to email: {}", toEmail);

            helper.setText(html, true);
            helper.setTo(toEmail);
            helper.setSubject("You are invited to join " + projectTitle + " on " + company);
            mailSender.send(mimeMessage);

            log.info("project invitation email was successfully sent to email {}", toEmail);
        } catch (Exception e) {
            log.error("Exception occurred while sending project invitation email to {}. Exception details: {}", toEmail, e.getMessage());
            throw new MailServiceException("Exception occurred while sending project invitation email to " + toEmail);
        }
    }

    public void sendBanNotification(String toEmail, ReportType reportType){
        Context context = new Context();
        if (reportType == ReportType.RULES_VIOLATION) {
            context.setVariable("reason", "rules violation");
        } else {
            context.setVariable("reason", reportType.toString().toLowerCase());
        }
        context.setVariable("companyName", company);
        String html = templateEngine.process("banTemplateHtml", context);

        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");

        try {
            log.info("sending ban notification for email: {}", toEmail);

            helper.setText(html, true);
            helper.setTo(toEmail);
            helper.setSubject("Ban Notification");
            mailSender.send(mimeMessage);

            log.info("ban notification email was successfully sent to email {}:", toEmail);
        } catch (Exception e) {
            log.error("Exception occurred while sending ban details email to {}. Exception details: {}", toEmail, e.getMessage());
            throw new MailServiceException("Exception occurred while sending ban details email to " + toEmail);
        }
    }
}
