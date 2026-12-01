package com.example.venta_entrada;

import com.example.venta_entrada.core.mail.BrevoEmailSender;
import com.example.venta_entrada.core.mail.EmailAttachment;
import com.example.venta_entrada.core.mail.EmailDispatcherService;
import com.example.venta_entrada.core.mail.EmailMessage;
import com.example.venta_entrada.core.mail.SmtpEmailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailDispatcherServiceTest {

    @Mock
    private SmtpEmailSender smtpEmailSender;

    @Mock
    private BrevoEmailSender brevoEmailSender;

    private EmailDispatcherService dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new EmailDispatcherService(smtpEmailSender, brevoEmailSender);
    }

    @Test
    @DisplayName("En modo auto debe elegir Brevo si BREVO_API_KEY está configurada")
    void shouldSelectBrevoInAutoModeWhenConfigured() {
        ReflectionTestUtils.setField(dispatcher, "mailProvider", "auto");
        when(brevoEmailSender.isConfigured()).thenReturn(true);

        assertSame(brevoEmailSender, dispatcher.resolveSender());
    }

    @Test
    @DisplayName("En modo auto debe usar SMTP si BREVO_API_KEY no está configurada")
    void shouldFallbackToSmtpInAutoModeWhenBrevoNotConfigured() {
        ReflectionTestUtils.setField(dispatcher, "mailProvider", "auto");
        when(brevoEmailSender.isConfigured()).thenReturn(false);

        assertSame(smtpEmailSender, dispatcher.resolveSender());
    }

    @Test
    @DisplayName("Debe respetar MAIL_PROVIDER=smtp aunque Brevo esté configurado")
    void shouldForceSmtpWhenConfiguredExplicitly() {
        ReflectionTestUtils.setField(dispatcher, "mailProvider", "smtp");

        assertSame(smtpEmailSender, dispatcher.resolveSender());
    }

    @Test
    @DisplayName("Debe respetar MAIL_PROVIDER=brevo")
    void shouldForceBrevoWhenConfiguredExplicitly() {
        ReflectionTestUtils.setField(dispatcher, "mailProvider", "brevo");

        assertSame(brevoEmailSender, dispatcher.resolveSender());
    }

    @Test
    @DisplayName("BrevoEmailSender debe armar payload válido con adjunto QR en Base64")
    @SuppressWarnings("unchecked")
    void shouldBuildBrevoPayloadWithBase64Attachment() {
        BrevoEmailSender realBrevo = new BrevoEmailSender();
        ReflectionTestUtils.setField(realBrevo, "apiKey", "xkeysib-test");
        ReflectionTestUtils.setField(realBrevo, "senderEmail", "herny3154@gmail.com");
        ReflectionTestUtils.setField(realBrevo, "senderName", "NochePass");

        byte[] fakeQr = "PNG-QR-DATA".getBytes(StandardCharsets.UTF_8);
        EmailMessage msg = EmailMessage.builder()
                .toEmail("cliente@test.com")
                .toName("Juan Pérez")
                .subject("¡Tus entradas están listas!")
                .htmlContent("<h1>Hola Juan</h1>")
                .attachments(List.of(new EmailAttachment("entrada-1.png", fakeQr, "image/png")))
                .build();

        Map<String, Object> payload = realBrevo.buildPayload(msg);

        Map<String, Object> sender = (Map<String, Object>) payload.get("sender");
        assertEquals("herny3154@gmail.com", sender.get("email"));
        assertEquals("NochePass", sender.get("name"));

        List<Map<String, Object>> to = (List<Map<String, Object>>) payload.get("to");
        assertEquals(1, to.size());
        assertEquals("cliente@test.com", to.get(0).get("email"));
        assertEquals("Juan Pérez", to.get(0).get("name"));

        List<Map<String, String>> attachments = (List<Map<String, String>>) payload.get("attachment");
        assertEquals(1, attachments.size());
        assertEquals("entrada-1.png", attachments.get(0).get("name"));
        assertEquals(Base64.getEncoder().encodeToString(fakeQr), attachments.get(0).get("content"));
    }
}
