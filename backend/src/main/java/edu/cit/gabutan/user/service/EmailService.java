
package edu.cit.gabutan.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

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
            "Hello,\n\n" +
            "We received a request to reset your password.\n\n" +
            "Click the link below to create a new password:\n" +
            resetLink + "\n\n" +
            "This link expires in 15 minutes and can only be used once.\n\n" +
            "If you did not request this reset, you can ignore this email.\n\n" +
            "Community Issue Reporting System"
        );

        mailSender.send(message);
    }
}
