package com.oit.skillportal.service;

import com.oit.skillportal.constants.EmailType;
import com.oit.skillportal.dto.MailRequestDto;
import com.oit.skillportal.dto.MailResponseDto;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.PropertySource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.ui.freemarker.FreeMarkerTemplateUtils;

import javax.mail.MessagingException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@NoArgsConstructor
@Slf4j
@Service
@Setter
public class SendEmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private Configuration config;

    @Async
    public MailResponseDto sendEmail(MailRequestDto mailRequestDto) {
        MailResponseDto mailResponse = new MailResponseDto();
        MimeMessage message = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            // add attachment  if needed
            helper.setFrom(mailRequestDto.getFromEmail());

            String toEmail = mailRequestDto.getToEmail();
            helper.setTo(InternetAddress.parse(toEmail));
            helper.setSubject(mailRequestDto.getEmailSubject());
            helper.setText(mailRequestDto.getEmailBody(), true);

            mailSender.send(message);
            mailResponse.setMessage("mail send to: " + mailRequestDto.getToEmail());
            mailResponse.setStatus(Boolean.TRUE);
            log.info("Mail Sent...");

        } catch (MessagingException e) {
            mailResponse.setMessage("Mail Sending failure: " + e.getMessage());
            mailResponse.setStatus(Boolean.FALSE);
        }

        return mailResponse;
    }


    public String getTemplateForCreateRequestAllocation(EmailType emailType, Map<String, Object> model) {
        String htmlMessageBody = "";

        try {
            Template template = null;
//            switch (emailType){
//                case CreateAllocationRequest:
//                    template = config.getTemplate("email-create-request-allocation.ftl");
//                    break;
//                case ApproveAllocationRequest:
//                    template = config.getTemplate("email-approve-request-allocation.ftl");
//                    break;
//                case RejectAllocationRequest:
//                    template = config.getTemplate("email-reject-request-allocation.ftl");
//                    break;
//                default:
//
//            }
            if(template != null) {
                htmlMessageBody = FreeMarkerTemplateUtils.processTemplateIntoString(template, model);
            }

        } catch (IOException | TemplateException e) {
            htmlMessageBody = "";
        }

        return htmlMessageBody;
    }


}
