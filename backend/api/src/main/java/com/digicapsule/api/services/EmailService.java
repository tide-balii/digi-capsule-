package com.digicapsule.api.services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${MAIL_FROM:noreply@digicapsule.com}")
    private String fromEmail;

    @Value("${spring.mail.host}")
    private String mailHost;

    @Value("${spring.mail.port}")
    private int mailPort;

    @jakarta.annotation.PostConstruct
    public void logConfig() {
        System.out.println("INFO: Mail Service Configured.");
        if ("localhost".equals(mailHost) || "127.0.0.1".equals(mailHost) || "mailhog".equals(mailHost)) {
            System.out.println("INFO: Mail Mode: MAILHOG (Host: " + mailHost + ", Port: " + mailPort + ")");
        } else {
            System.out.println("INFO: Mail Mode: SMTP (Host: " + mailHost + ", Port: " + mailPort + ")");
        }
        System.out.println("INFO: Sending emails from: " + fromEmail);
    }

    @Async
    public void sendHtmlEmail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            mailSender.send(message);
            System.out.println("INFO: Email sent to " + to);
        } catch (MessagingException e) {
            System.err.println("ERROR: Failed to send email to " + to + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}
