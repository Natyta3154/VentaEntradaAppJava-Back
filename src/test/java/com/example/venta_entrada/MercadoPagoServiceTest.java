package com.example.venta_entrada;

import com.example.venta_entrada.ventas.services.MercadoPagoService;
import com.mercadopago.MercadoPagoConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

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
}
