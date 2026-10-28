package com.example.venta_entrada.ventas.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompraResponseDTO {
    private Long id;
    private String estado;
    private BigDecimal total;
    
    /**
     * URL activa según el modo (Sandbox o Real).
     */
    private String checkoutUrl;

    /**
     * URL directa para Sandbox (formato camelCase).
     */
    private String sandboxCheckoutUrl;

    /**
     * URL directa para Producción Real (formato camelCase).
     */
    private String realCheckoutUrl;

    /**
     * Formato que espera Home.tsx del frontend (sandbox_init_point).
     */
    @JsonProperty("sandbox_init_point")
    private String sandboxInitPoint;

    /**
     * Formato nativo de Mercado Pago para producción (init_point).
     */
    @JsonProperty("init_point")
    private String initPoint;

    /**
     * Modo activo: "TEST / SANDBOX" o "PRODUCCIÓN / REAL".
     */
    private String modo;
}
