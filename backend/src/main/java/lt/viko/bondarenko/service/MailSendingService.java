package lt.viko.bondarenko.service;

public interface MailSendingService {
    /**
     * Emails a project invitation with a link to the page where it can be accepted or declined.
     *
     * @param inviterName may be {@code null} when the inviter has no name on their account
     */
    void sendProjectInvitation(String toEmail, String recipientName, String projectTitle, String inviterName,
            String invitationUrl);
}
