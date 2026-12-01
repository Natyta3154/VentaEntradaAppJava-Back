package com.example.venta_entrada.ventas.config;

import com.mercadopago.MercadoPagoConfig;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration("ventasMercadoPagoConfig")
@Slf4j
public class MercadoPagoConfiguration {

    @Value("${mercadopago.sandbox:}")
    private String sandboxConfig;

    @Value("${mercadopago.access-token:}")
    private String accessToken;

    @Value("${mercadopago.access-token-test:}")
    private String accessTokenTest;

    @Value("${mercadopago.access-token-prod:}")
    private String accessTokenProd;

    @PostConstruct
    public void init() {
        String selectedToken = resolveAccessToken();
        if (selectedToken != null && !selectedToken.isBlank()) {
            MercadoPagoConfig.setAccessToken(selectedToken.trim());
            boolean sandbox = isSandboxEnabled(selectedToken.trim());
            String maskedTail = selectedToken.length() > 6
                    ? selectedToken.substring(selectedToken.length() - 6)
                    : "******";
            log.info("Mercado Pago configurado -> Modo: {} | Token activo termina en: ...{}",
                    sandbox ? "TEST / SANDBOX (Cuenta Ficticia)" : "PRODUCCIÓN / REAL (Dinero Real)",
                    maskedTail);
        } else {
            log.warn("Mercado Pago NO tiene Access Token configurado (revise MERCADOPAGO_ACCESS_TOKEN / MP_TOKEN_TEST / MP_TOKEN_PROD).");
        }
    }

    /**
     * Resuelve qué Access Token utilizar según MERCADOPAGO_SANDBOX:
     * - Si MERCADOPAGO_SANDBOX=true  -> usa MP_TOKEN_TEST si existe; si no, usa el token único MERCADOPAGO_ACCESS_TOKEN.
     * - Si MERCADOPAGO_SANDBOX=false -> usa MP_TOKEN_PROD si existe; si no, usa el token único MERCADOPAGO_ACCESS_TOKEN.
     * - Si MERCADOPAGO_SANDBOX está vacío -> usa MERCADOPAGO_ACCESS_TOKEN (y como respaldo MP_TOKEN_PROD o MP_TOKEN_TEST).
     */
    public String resolveAccessToken() {
        if (sandboxConfig != null && !sandboxConfig.isBlank()) {
            boolean sandbox = Boolean.parseBoolean(sandboxConfig.trim());
            if (sandbox && hasText(accessTokenTest)) {
                return accessTokenTest.trim();
            }
            if (!sandbox && hasText(accessTokenProd)) {
                return accessTokenProd.trim();
            }
        }
        if (hasText(accessToken)) {
            return accessToken.trim();
        }
        if (hasText(accessTokenTest)) {
            return accessTokenTest.trim();
        }
        if (hasText(accessTokenProd)) {
            return accessTokenProd.trim();
        }
        return null;
    }

    private boolean isSandboxEnabled(String token) {
        if (sandboxConfig != null && !sandboxConfig.isBlank()) {
            return Boolean.parseBoolean(sandboxConfig.trim());
        }
        return token != null && token.toUpperCase().startsWith("TEST-");
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
