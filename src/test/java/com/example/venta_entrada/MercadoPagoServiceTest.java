package com.example.venta_entrada;

import com.example.venta_entrada.ventas.config.MercadoPagoConfiguration;
import com.example.venta_entrada.ventas.services.MercadoPagoService;
import com.mercadopago.MercadoPagoConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MercadoPagoServiceTest {

    private MercadoPagoService mercadoPagoService;

    @BeforeEach
    void setUp() {
        mercadoPagoService = new MercadoPagoService();
    }

    @AfterEach
    void tearDown() {
        MercadoPagoConfig.setAccessToken(null);
    }

    @Test
    @DisplayName("Debe detectar modo Sandbox si el Access Token empieza con TEST-")
    void shouldDetectSandboxWhenTokenStartsWithTest() {
        MercadoPagoConfig.setAccessToken("TEST-1234567890");
        ReflectionTestUtils.setField(mercadoPagoService, "sandboxConfig", "");

        assertTrue(mercadoPagoService.isSandboxMode());
    }

    @Test
    @DisplayName("Debe detectar modo Real si el Access Token empieza con APP_USR-")
    void shouldDetectRealWhenTokenStartsWithAppUsr() {
        MercadoPagoConfig.setAccessToken("APP_USR-9876543210");
        ReflectionTestUtils.setField(mercadoPagoService, "sandboxConfig", "");

        assertFalse(mercadoPagoService.isSandboxMode());
    }

    @Test
    @DisplayName("Debe respetar override explicito sandbox=true sin importar el token")
    void shouldRespectExplicitSandboxTrue() {
        MercadoPagoConfig.setAccessToken("APP_USR-9876543210");
        ReflectionTestUtils.setField(mercadoPagoService, "sandboxConfig", "true");

        assertTrue(mercadoPagoService.isSandboxMode());
    }

    @Test
    @DisplayName("Debe respetar override explicito sandbox=false sin importar el token")
    void shouldRespectExplicitSandboxFalse() {
        MercadoPagoConfig.setAccessToken("TEST-1234567890");
        ReflectionTestUtils.setField(mercadoPagoService, "sandboxConfig", "false");

        assertFalse(mercadoPagoService.isSandboxMode());
    }

    @Test
    @DisplayName("MercadoPagoConfiguration debe elegir MP_TOKEN_TEST cuando MERCADOPAGO_SANDBOX=true")
    void shouldSelectTestTokenWhenSandboxIsTrue() {
        MercadoPagoConfiguration config = new MercadoPagoConfiguration();
        ReflectionTestUtils.setField(config, "sandboxConfig", "true");
        ReflectionTestUtils.setField(config, "accessToken", "APP_USR-FALLBACK");
        ReflectionTestUtils.setField(config, "accessTokenTest", "APP_USR-TEST-TOKEN");
        ReflectionTestUtils.setField(config, "accessTokenProd", "APP_USR-PROD-TOKEN");

        config.init();

        assertEquals("APP_USR-TEST-TOKEN", MercadoPagoConfig.getAccessToken());
    }

    @Test
    @DisplayName("MercadoPagoConfiguration debe elegir MP_TOKEN_PROD cuando MERCADOPAGO_SANDBOX=false")
    void shouldSelectProdTokenWhenSandboxIsFalse() {
        MercadoPagoConfiguration config = new MercadoPagoConfiguration();
        ReflectionTestUtils.setField(config, "sandboxConfig", "false");
        ReflectionTestUtils.setField(config, "accessToken", "APP_USR-FALLBACK");
        ReflectionTestUtils.setField(config, "accessTokenTest", "APP_USR-TEST-TOKEN");
        ReflectionTestUtils.setField(config, "accessTokenProd", "APP_USR-PROD-TOKEN");

        config.init();

        assertEquals("APP_USR-PROD-TOKEN", MercadoPagoConfig.getAccessToken());
    }

    @Test
    @DisplayName("MercadoPagoConfiguration debe usar el token único MERCADOPAGO_ACCESS_TOKEN si no hay tokens separados")
    void shouldFallbackToSingleAccessToken() {
        MercadoPagoConfiguration config = new MercadoPagoConfiguration();
        ReflectionTestUtils.setField(config, "sandboxConfig", "true");
        ReflectionTestUtils.setField(config, "accessToken", "APP_USR-SINGLE-TOKEN");
        ReflectionTestUtils.setField(config, "accessTokenTest", "");
        ReflectionTestUtils.setField(config, "accessTokenProd", "");

        config.init();

        assertEquals("APP_USR-SINGLE-TOKEN", MercadoPagoConfig.getAccessToken());
    }

    @Test
    @DisplayName("En modo sandbox con token moderno APP_USR- debe usar init_point (www.mercadopago.com.ar)")
    void shouldUseInitPointForModernAppUsrTokenInSandbox() {
        MercadoPagoConfig.setAccessToken("APP_USR-TEST-SELLER-2695167164");
        ReflectionTestUtils.setField(mercadoPagoService, "sandboxConfig", "true");

        String url = mercadoPagoService.resolveCheckoutUrl(
                "https://www.mercadopago.com.ar/checkout/v1/redirect?pref_id=2695167164-abc",
                "https://sandbox.mercadopago.com.ar/checkout/v1/redirect?pref_id=2695167164-abc"
        );

        assertEquals("https://www.mercadopago.com.ar/checkout/v1/redirect?pref_id=2695167164-abc", url);
    }

    @Test
    @DisplayName("En modo sandbox con token legacy TEST- debe usar sandbox_init_point")
    void shouldUseSandboxInitPointForLegacyTestToken() {
        MercadoPagoConfig.setAccessToken("TEST-1234567890");
        ReflectionTestUtils.setField(mercadoPagoService, "sandboxConfig", "true");

        String url = mercadoPagoService.resolveCheckoutUrl(
                "https://www.mercadopago.com.ar/checkout/v1/redirect?pref_id=123-abc",
                "https://sandbox.mercadopago.com.ar/checkout/v1/redirect?pref_id=123-abc"
        );

        assertEquals("https://sandbox.mercadopago.com.ar/checkout/v1/redirect?pref_id=123-abc", url);
    }
}
