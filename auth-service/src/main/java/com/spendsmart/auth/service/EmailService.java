package com.spendsmart.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    //Spring Boot abstraction for sending emails
    private final JavaMailSender mailSender;

    public void sendEmail(String to, String subject, String message) {
        log.info("Sending email to: {}", to);
        
        //email sending can fail thats why try-catch
        try {

            //CREATE EMAIL OBJECT
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setTo(to);                                   //Recipient
            mailMessage.setSubject(subject);
            mailMessage.setText(message);
            mailMessage.setFrom("spendsmart@noreply.com");      //Sender

            mailSender.send(mailMessage);
            log.info("Email sent successfully to: {}", to);
        } catch (Exception e) {
            log.error("Email sending failed", e);
        }
    }
}
