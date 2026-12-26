package com.atharva.electricityservicemanagement.common.util;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender javaMailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    //false only in the local profile, where emails are printed instead of sent
    @Value("${app.mail.enabled}")
    private boolean mailEnabled;

    public void sendEmail(String to,String subject,String text){
        if(!mailEnabled){
            logger.info("Email sending is disabled. To: {}, Subject: {}\n{}",to,subject,text);
            return;
        }
        SimpleMailMessage message=new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        javaMailSender.send(message);
    }
}
