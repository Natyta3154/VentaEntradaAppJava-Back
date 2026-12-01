package com.example.venta_entrada;

import com.example.venta_entrada.eventos.models.Evento;
import com.example.venta_entrada.usuarios.models.Usuario;
import com.example.venta_entrada.ventas.dtos.response.AdminEntradaResponseDTO;
import com.example.venta_entrada.ventas.dtos.response.ResumenValidacionesDTO;
import com.example.venta_entrada.ventas.models.Compra;
import com.example.venta_entrada.ventas.models.Entrada;
import com.example.venta_entrada.ventas.models.EstadoEntrada;
import com.example.venta_entrada.ventas.models.TipoEntrada;
import com.example.venta_entrada.ventas.repositories.EntradaRepository;
import com.example.venta_entrada.ventas.services.impl.AdminValidacionesServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminValidacionesServiceTest {

    @Mock
    private EntradaRepository entradaRepository;

    @InjectMocks
    private AdminValidacionesServiceImpl service;

    private Usuario asistente;
    private Usuario admin;
    private Evento evento;
    private TipoEntrada tipoEntrada;
    private Compra compra;

    @BeforeEach
    void setUp() {
        asistente = Usuario.builder()
                .id(10L)
                .nombre("Juan")
                .apellido("Pérez")
                .email("juan.perez@test.com")
                .build();

        admin = Usuario.builder()
                .id(1L)
                .nombre("Admin")
                .apellido("Sistema")
                .email("admin@test.com")
                .build();

        evento = Evento.builder()
                .id(5L)
                .nombre("Noche Electrónica")
                .fechaFin(LocalDateTime.now().plusDays(2))
                .build();

        tipoEntrada = TipoEntrada.builder()
                .id(2L)
                .nombre("VIP")
                .evento(evento)
                .build();

        compra = Compra.builder()
                .id(99L)
                .usuario(asistente)
                .build();
    }

    @Test
    @DisplayName("Debe validar manualmente una entrada EN_ESPERA y devolver VALIDADA con nombre, apellido y auditoria")
    void shouldValidateEntryManually() {
        Entrada entrada = Entrada.builder()
                .id(100L)
                .codigo("COD-100")
                .codigoQr("QR-100")
                .evento(evento)
                .tipoEntrada(tipoEntrada)
                .compra(compra)
                .estado(EstadoEntrada.VALIDA)
                .build();

        when(entradaRepository.findById(100L)).thenReturn(Optional.of(entrada));
        when(entradaRepository.save(any(Entrada.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminEntradaResponseDTO dto = service.validarManualmente(100L, admin);

        assertEquals("USADA", dto.getEstado());
        assertEquals("VALIDADA", dto.getEstadoValidacion());
        assertTrue(dto.isValidada());
        assertEquals("Juan Pérez", dto.getUsuarioNombre());
        assertEquals("Juan", dto.getUsuarioNombreSolo());
        assertEquals("Pérez", dto.getUsuarioApellido());
        assertEquals("Admin Sistema", dto.getValidadoPor());
        assertNotNull(dto.getFechaIngreso());
    }

    @Test
    @DisplayName("Debe rechazar validación si la entrada ya fue utilizada")
    void shouldRejectAlreadyValidatedEntry() {
        Entrada entrada = Entrada.builder()
                .id(101L)
                .evento(evento)
                .tipoEntrada(tipoEntrada)
                .compra(compra)
                .estado(EstadoEntrada.USADA)
                .fechaIngreso(LocalDateTime.of(2026, 12, 1, 22, 15))
                .validadoPor(admin)
                .build();

        when(entradaRepository.findById(101L)).thenReturn(Optional.of(entrada));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.validarManualmente(101L, admin));
        assertTrue(ex.getMessage().contains("ya fue validada"));
        assertTrue(ex.getMessage().contains("Admin Sistema"));
    }

    @Test
    @DisplayName("Debe revertir una entrada VALIDADA a EN_ESPERA limpiando fecha y validador")
    void shouldRevertValidatedEntry() {
        Entrada entrada = Entrada.builder()
                .id(102L)
                .evento(evento)
                .tipoEntrada(tipoEntrada)
                .compra(compra)
                .estado(EstadoEntrada.USADA)
                .fechaIngreso(LocalDateTime.now())
                .validadoPor(admin)
                .build();

        when(entradaRepository.findById(102L)).thenReturn(Optional.of(entrada));
        when(entradaRepository.save(any(Entrada.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminEntradaResponseDTO dto = service.revertirValidacion(102L);

        assertEquals("VALIDA", dto.getEstado());
        assertEquals("EN_ESPERA", dto.getEstadoValidacion());
        assertFalse(dto.isValidada());
        assertNull(dto.getFechaIngreso());
        assertNull(dto.getValidadoPor());
    }

    @Test
    @DisplayName("Debe calcular resumen de validaciones correctamente para un evento")
    void shouldCalculateSummaryCorrectly() {
        when(entradaRepository.countByEventoIdAndEstado(5L, EstadoEntrada.USADA)).thenReturn(30L);
        when(entradaRepository.countByEventoIdAndEstado(5L, EstadoEntrada.VALIDA)).thenReturn(70L);
        when(entradaRepository.countByEventoIdAndEstado(5L, EstadoEntrada.RESERVADA)).thenReturn(5L);
        when(entradaRepository.countByEventoIdAndEstado(5L, EstadoEntrada.CANCELADA)).thenReturn(2L);

        ResumenValidacionesDTO resumen = service.obtenerResumen(5L);

        assertEquals(5L, resumen.getEventoId());
        assertEquals(100L, resumen.getTotalHabilitadas());
        assertEquals(30L, resumen.getValidadas());
        assertEquals(70L, resumen.getEnEspera());
        assertEquals(107L, resumen.getTotalEntradas());
        assertEquals(30.0, resumen.getPorcentajeValidado());
    }

    @Test
    @DisplayName("Debe traducir filtro EN_ESPERA a EstadoEntrada.VALIDA al listar")
    void shouldFilterByEnEsperaStatus() {
        Entrada entrada = Entrada.builder()
                .id(103L)
                .codigo("ABC-123")
                .evento(evento)
                .tipoEntrada(tipoEntrada)
                .compra(compra)
                .estado(EstadoEntrada.VALIDA)
                .build();

        PageRequest pageable = PageRequest.of(0, 10);
        when(entradaRepository.buscarParaValidacion(eq(5L), eq(EstadoEntrada.VALIDA), eq("Juan"), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(entrada)));

        Page<AdminEntradaResponseDTO> page = service.listarEntradas(5L, "EN_ESPERA", "  Juan  ", pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals("EN_ESPERA", page.getContent().get(0).getEstadoValidacion());
        assertEquals("Juan Pérez", page.getContent().get(0).getUsuarioNombre());
    }
}
