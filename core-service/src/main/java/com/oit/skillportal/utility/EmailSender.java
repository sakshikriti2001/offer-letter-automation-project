package com.oit.skillportal.utility;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.mail.*;
import javax.mail.internet.*;
import java.util.Properties;

@Component
public class EmailSender {
//    @Value("${mail.smtp.host}")
//    private String host;
//
//    @Value("${mail.smtp.port}")
//    private int port;
//
//    @Value("${mail.smtp.auth}")
//    private boolean auth;
//
//    @Value("${mail.smtp.starttls.enable}")
//    private boolean starttlsEnable;
//
//    @Value("${mail.smtp.username}")
//    private String username;
//
//    @Value("${mail.smtp.password}")
//    private String password;
//
//    private Session session;
//
//    @PostConstruct
//    public void init() {
//        Properties props = new Properties();
//        props.put("mail.smtp.host", host);
//        props.put("mail.smtp.port", port);
//        props.put("mail.smtp.auth", auth);
//        props.put("mail.smtp.starttls.enable", starttlsEnable);
//
//        session = Session.getInstance(props, new Authenticator() {
//            @Override
//            protected PasswordAuthentication getPasswordAuthentication() {
//                return new PasswordAuthentication(username, password);
//            }
//        });
//    }
//
//    public void send(String from, String to, String subject, String body) throws MessagingException {
//        Message message = new MimeMessage(session);
//        message.setFrom(new InternetAddress(from));
//        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
//        message.setSubject(subject);
//        message.setText(body);
//        Transport.send(message);
//    }
//
//    // Alternative fluent API option
//    public EmailBuilder compose() {
//        return new EmailBuilder(this);
//    }
//
//    public static class EmailBuilder {
//        private final EmailSender sender;
//        private String from;
//        private String to;
//        private String subject;
//        private String body;
//
//        public EmailBuilder(EmailSender sender) {
//            this.sender = sender;
//        }
//
//        public EmailBuilder from(String from) {
//            this.from = from;
//            return this;
//        }
//
//        public EmailBuilder to(String to) {
//            this.to = to;
//            return this;
//        }
//
//        public EmailBuilder subject(String subject) {
//            this.subject = subject;
//            return this;
//        }
//
//        public EmailBuilder body(String body) {
//            this.body = body;
//            return this;
//        }
//
//        public void send() throws MessagingException {
//            if (from == null || to == null || subject == null || body == null) {
//                throw new IllegalStateException("All fields must be set");
//            }
//            sender.send(from, to, subject, body);
//        }
//    }
}
