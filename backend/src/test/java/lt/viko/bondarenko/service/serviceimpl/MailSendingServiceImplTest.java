package lt.viko.bondarenko.service.serviceimpl;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import lt.viko.bondarenko.exception.MailServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Renders the real Thymeleaf templates from src/main/resources/templates. The mail server is mocked:
 * this checks what would be sent, not that an SMTP server actually delivers it.
 */
class MailSendingServiceImplTest {

    private static final String LINK = "http://localhost:3000/interactions/invitations?invitation=55";

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private MailSendingServiceImpl service;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");
        TemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);

        service = new MailSendingServiceImpl(mailSender, templateEngine);
        ReflectionTestUtils.setField(service, "company", "Taskify");
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
    }

    private MimeMessage sentMessage() {
        ArgumentCaptor<MimeMessage> message = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(message.capture());
        return message.getValue();
    }

    /** The rendered HTML body (the subject is a plain-text header and is checked separately). */
    private static String html(MimeMessage message) throws Exception {
        return (String) message.getContent();
    }

    @Test
    void invitationEmail_isAddressedToTheInviteeAndContainsProjectInviterAndLink() throws Exception {
        service.sendProjectInvitation("ivan@x.lt", "Ivan", "Demo Project", "Olivia Owner", LINK);

        MimeMessage message = sentMessage();
        assertThat(message.getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo("ivan@x.lt");
        assertThat(message.getSubject()).isEqualTo("You are invited to join Demo Project on Taskify");

        String body = html(message);
        assertThat(body).contains("Hi <span>Ivan</span>");
        assertThat(body).contains("<span>Olivia Owner</span> has invited you to join the project");
        assertThat(body).contains("<span class=\"project-title\">Demo Project</span>");
        assertThat(body).contains("href=\"" + LINK.replace("&", "&amp;") + "\"");
        assertThat(body).contains("copy this address into your browser:<br>");
        assertThat(body).contains("<span>" + LINK + "</span>");
    }

    @Test
    void invitationEmail_withoutInviterName_usesTheNeutralWording() throws Exception {
        service.sendProjectInvitation("ivan@x.lt", "Ivan", "Demo Project", null, LINK);

        String body = html(sentMessage());
        assertThat(body).contains("You have been invited to join the project");
        assertThat(body).doesNotContain("has invited you");
    }

    @Test
    void invitationEmail_escapesUserControlledText() throws Exception {
        service.sendProjectInvitation("ivan@x.lt", "Ivan", "<script>alert(1)</script>", "Olivia", LINK);

        String body = html(sentMessage());
        assertThat(body).doesNotContain("<script>alert(1)</script>");
        assertThat(body).contains("&lt;script&gt;");
    }

    @Test
    void mailServerFailure_isReportedAsMailServiceException() {
        doThrow(new MailSendException("connection refused")).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> service.sendProjectInvitation("ivan@x.lt", "Ivan", "Demo", "Olivia", LINK))
                .isInstanceOf(MailServiceException.class);
    }

    @Test
    void verificationEmail_stillRendersTheCode() throws Exception {
        service.sendCode("ivan@x.lt", "123456");

        assertThat(html(sentMessage())).contains("123456");
    }
}
