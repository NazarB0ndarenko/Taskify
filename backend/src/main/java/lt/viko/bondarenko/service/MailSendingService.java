package lt.viko.bondarenko.service;

import lt.viko.bondarenko.enums.report.ReportType;

public interface MailSendingService {
    void sendCode(String toEmail, String code);

    void sendBanNotification(String toEmail, ReportType reportType);

    /**
     * Emails a project invitation with a link to the page where it can be accepted or declined.
     *
     * @param inviterName may be {@code null} when the inviter has no name on their account
     */
    void sendProjectInvitation(String toEmail, String recipientName, String projectTitle, String inviterName,
            String invitationUrl);
}
