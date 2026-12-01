package com.example.venta_entrada.ventas.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resumen de métricas de validación de entradas para la pestaña independiente
 * de Gestión de Validaciones en el Panel Admin.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumenValidacionesDTO {
    private Long eventoId;
    private long totalEntradas;
    private long totalHabilitadas;
    private long validadas;
    private long enEspera;
    private long pagoPendiente;
    private long canceladas;
    private double porcentajeValidado;
}
