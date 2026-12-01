package com.example.venta_entrada.core.mail;

/**
 * Representa un archivo adjunto para enviar por correo (por ejemplo, imagen PNG de un código QR).
 */
public record EmailAttachment(String filename, byte[] content, String contentType) {
}
