package com.example.venta_entrada.ventas.services;

import com.example.venta_entrada.core.mail.EmailAttachment;
import com.example.venta_entrada.core.mail.EmailDispatcherService;
import com.example.venta_entrada.core.mail.EmailMessage;
import com.example.venta_entrada.usuarios.models.Usuario;
import com.example.venta_entrada.ventas.models.Entrada;
import com.example.venta_entrada.ventas.utils.QrCodeGeneratorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final EmailDispatcherService emailDispatcherService;

    @Async
    public void enviarEntradasPorEmail(Usuario usuario, List<Entrada> entradas) {
        if (entradas == null || entradas.isEmpty()) return;

        try {
            String eventoNombre = entradas.get(0).getEvento().getNombre();
            StringBuilder htmlContent = new StringBuilder();
            htmlContent.append("<h1>Hola ").append(usuario.getNombre()).append(",</h1>");
            htmlContent.append("<p>¡Gracias por tu compra! Aquí están tus entradas para <b>")
                       .append(eventoNombre)
                       .append("</b>.</p>");
            htmlContent.append("<p>Por favor presenta los códigos QR adjuntos en la puerta del evento.</p>");
            htmlContent.append("<br>");

            List<EmailAttachment> attachments = new ArrayList<>();
            for (int i = 0; i < entradas.size(); i++) {
                Entrada entrada = entradas.get(i);
                htmlContent.append("<p>Entrada ").append(i + 1).append(": <b>")
                           .append(entrada.getTipoEntrada().getNombre())
                           .append("</b></p>");

                byte[] qrBytes = QrCodeGeneratorUtil.generateQrCodeBytes(entrada.getCodigoQr());
                attachments.add(new EmailAttachment("entrada-" + (i + 1) + ".png", qrBytes, "image/png"));
            }

            String nombreCompleto = ((usuario.getNombre() != null ? usuario.getNombre() : "")
                    + " " + (usuario.getApellido() != null ? usuario.getApellido() : "")).trim();

            EmailMessage message = EmailMessage.builder()
                    .toEmail(usuario.getEmail())
                    .toName(nombreCompleto)
                    .subject("¡Tus entradas están listas! - " + eventoNombre)
                    .htmlContent(htmlContent.toString())
                    .attachments(attachments)
                    .build();

            emailDispatcherService.send(message);

        } catch (Exception e) {
            log.error("Error al enviar el email con las entradas a: {}", usuario.getEmail(), e);
        }
    }
}
