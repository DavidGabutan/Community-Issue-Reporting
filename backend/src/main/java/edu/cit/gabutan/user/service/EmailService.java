package edu.cit.gabutan.user.service;

import edu.cit.gabutan.common.error.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendPasswordResetEmail(String recipient, String resetLink) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipient);
        message.setSubject("Community Issue Reporting - Password Reset");
        message.setText(
                "Hello,\n\n"
                + "We received a request to reset your password.\n\n"
                + "Click the link below to create a new password:\n"
                + resetLink + "\n\n"
                + "This link expires in 15 minutes and can only be used once.\n\n"
                + "If you did not request this reset, you can ignore this email.\n\n"
                + "Community Issue Reporting System");
        deliver(message, "password reset");
    }

    public void sendReportStatusUpdateEmail(
            String recipient,
            String referenceNumber,
            String reportTitle,
            String newStatus,
            String remarks) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipient);
        message.setSubject("Community Issue Reporting - Report Status Update");
        message.setText(
                "Hello,\n\n"
                + "There is an update to your submitted community report.\n\n"
                + "Report Reference: " + referenceNumber + "\n"
                + "Report Title: " + reportTitle + "\n"
                + "New Status: " + newStatus + "\n\n"
                + "Progress Remarks:\n"
                + (remarks == null || remarks.isBlank()
                        ? "No additional remarks provided."
                        : remarks)
                + "\n\n"
                + "You can log in to the Community Issue Reporting System "
                + "to track your report.\n\n"
                + "Community Issue Reporting System");
        deliver(message, "report status notification");
    }

    public void sendReportAssignmentEmail(
            String recipient,
            String referenceNumber,
            String reportTitle,
            String assignedBy) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipient);
        message.setSubject("Community Issue Reporting - New Report Assignment");
        message.setText(
                "Hello,\n\n"
                + "A community issue report has been assigned to you.\n\n"
                + "Report Reference: " + referenceNumber + "\n"
                + "Report Title: " + reportTitle + "\n"
                + "Assigned By: " + assignedBy + "\n\n"
                + "Please log in to the Community Issue Reporting System "
                + "to review the report details and update its progress.\n\n"
                + "Community Issue Reporting System");
        deliver(message, "report assignment notification");
    }

    private void deliver(SimpleMailMessage message, String purpose) {
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            // Do not log recipient addresses, message contents, or SMTP credentials.
            log.error("Email provider failed while sending {}.", purpose, exception);
            throw new ExternalServiceException(
                    "Email delivery is temporarily unavailable.", exception);
        }
    }
}
