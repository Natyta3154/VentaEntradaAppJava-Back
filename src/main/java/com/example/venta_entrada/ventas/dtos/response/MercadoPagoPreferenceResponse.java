package com.example.venta_entrada.ventas.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO que encapsula las URLs de checkout devueltas por Mercado Pago.
 * Contiene tanto la URL del modo activo como ambas URLs específicas (Sandbox de prueba y Producción real).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MercadoPagoPreferenceResponse {
    /**
     * URL activa recomendada según la configuración del servidor (Sandbox o Real).
     */
    private String checkoutUrl;

    /**
     * URL específica para pruebas con dinero ficticio (Sandbox).
     */
    private String sandboxCheckoutUrl;

    /**
     * URL específica para cobros reales con dinero verdadero (Producción).
     */
    private String realCheckoutUrl;

    /**
     * Indicador del modo activo: "TEST / SANDBOX" o "PRODUCCIÓN / REAL".
     */
    private String modo;
}
