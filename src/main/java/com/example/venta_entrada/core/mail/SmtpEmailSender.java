package com.example.venta_entrada.core.mail;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Implementación tradicional por SMTP (JavaMailSender / Gmail).
 * Ideal para entorno local o servidores con puertos SMTP (465/587) habilitados.
 */
@Component("smtpEmailSender")
@RequiredArgsConstructor
@Slf4j
public class SmtpEmailSender implements EmailSender {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Override
    public String getProviderName() {
        return "SMTP";
    }

    @Override
    public void send(EmailMessage emailMessage) {
        try {
            boolean hasAttachments = emailMessage.getAttachments() != null && !emailMessage.getAttachments().isEmpty();
            boolean isHtml = emailMessage.getHtmlContent() != null && !emailMessage.getHtmlContent().isBlank();

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, hasAttachments || isHtml, "UTF-8");

            if (fromEmail != null && !fromEmail.isBlank()) {
                helper.setFrom(fromEmail);
            }
            helper.setTo(emailMessage.getToEmail());
            helper.setSubject(emailMessage.getSubject());

            if (isHtml) {
                helper.setText(emailMessage.getHtmlContent(), true);
            } else {
                helper.setText(emailMessage.getTextContent() != null ? emailMessage.getTextContent() : "", false);
            }

            if (hasAttachments) {
                for (EmailAttachment attachment : emailMessage.getAttachments()) {
                    if (attachment.contentType() != null && !attachment.contentType().isBlank()) {
                        helper.addAttachment(attachment.filename(), new ByteArrayResource(attachment.content()), attachment.contentType());
                    } else {
                        helper.addAttachment(attachment.filename(), new ByteArrayResource(attachment.content()));
                    }
                }
            }

            mailSender.send(mimeMessage);
            log.info("[SMTP] Email enviado exitosamente a: {}", emailMessage.getToEmail());
        } catch (Exception e) {
            throw new RuntimeException("Error al enviar correo por SMTP a " + emailMessage.getToEmail() + ": " + e.getMessage(), e);
        }
    }
}
