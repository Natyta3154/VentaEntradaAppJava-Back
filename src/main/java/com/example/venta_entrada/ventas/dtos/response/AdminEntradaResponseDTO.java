package com.example.venta_entrada.ventas.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminEntradaResponseDTO {
    private Long id;
    private String codigo;
    private String codigoQr;
    private Long eventoId;
    private String eventoNombre;
    private String tipoEntradaNombre;

    /**
     * Estado técnico en BD: RESERVADA, VALIDA, USADA, CANCELADA.
     */
    private String estado;

    /**
     * Estado de validación legible para el Panel Admin:
     * VALIDADA, EN_ESPERA, PAGO_PENDIENTE, CANCELADA.
     */
    private String estadoValidacion;

    /**
     * true si la entrada ya fue validada (USADA); false en caso contrario.
     */
    private boolean validada;

    private String usuarioEmail;
    private String usuarioNombre;
    private String usuarioNombreSolo;
    private String usuarioApellido;
    private Long compraId;

    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaIngreso;
    private String validadoPor;
}
