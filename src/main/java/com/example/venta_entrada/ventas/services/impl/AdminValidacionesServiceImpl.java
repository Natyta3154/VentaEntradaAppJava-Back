package com.example.venta_entrada.ventas.services.impl;

import com.example.venta_entrada.usuarios.models.Usuario;
import com.example.venta_entrada.ventas.dtos.response.AdminEntradaResponseDTO;
import com.example.venta_entrada.ventas.dtos.response.ResumenValidacionesDTO;
import com.example.venta_entrada.ventas.models.Entrada;
import com.example.venta_entrada.ventas.models.EstadoEntrada;
import com.example.venta_entrada.ventas.repositories.EntradaRepository;
import com.example.venta_entrada.ventas.services.AdminValidacionesService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Servicio independiente para la gestión de validaciones (check-in) desde el Panel Admin.
 * Permite consultar el estado de validación de cada entrada (VALIDADA vs EN_ESPERA),
 * filtrar por evento/estado/asistente, ver métricas en vivo y ejecutar validaciones manuales.
 */
@Service
@RequiredArgsConstructor
public class AdminValidacionesServiceImpl implements AdminValidacionesService {

    private static final DateTimeFormatter FECHA_HORA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EntradaRepository entradaRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<AdminEntradaResponseDTO> listarEntradas(Long eventoId, String estadoFiltro, String search, Pageable pageable) {
        EstadoEntrada estado = parsearEstadoFiltro(estadoFiltro);
        String termino = (search != null && !search.isBlank()) ? search.trim() : null;
        return entradaRepository.buscarParaValidacion(eventoId, estado, termino, pageable)
                .map(this::mapearEntrada);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenValidacionesDTO obtenerResumen(Long eventoId) {
        long validadas;
        long enEspera;
        long pagoPendiente;
        long canceladas;

        if (eventoId != null) {
            validadas = entradaRepository.countByEventoIdAndEstado(eventoId, EstadoEntrada.USADA);
            enEspera = entradaRepository.countByEventoIdAndEstado(eventoId, EstadoEntrada.VALIDA);
            pagoPendiente = entradaRepository.countByEventoIdAndEstado(eventoId, EstadoEntrada.RESERVADA);
            canceladas = entradaRepository.countByEventoIdAndEstado(eventoId, EstadoEntrada.CANCELADA);
        } else {
            validadas = entradaRepository.countByEstado(EstadoEntrada.USADA);
            enEspera = entradaRepository.countByEstado(EstadoEntrada.VALIDA);
            pagoPendiente = entradaRepository.countByEstado(EstadoEntrada.RESERVADA);
            canceladas = entradaRepository.countByEstado(EstadoEntrada.CANCELADA);
        }

        long totalHabilitadas = validadas + enEspera;
        long totalEntradas = totalHabilitadas + pagoPendiente + canceladas;
        double porcentajeValidado = totalHabilitadas > 0
                ? Math.round(((double) validadas / totalHabilitadas) * 10000.0) / 100.0
                : 0.0;

        return ResumenValidacionesDTO.builder()
                .eventoId(eventoId)
                .totalEntradas(totalEntradas)
                .totalHabilitadas(totalHabilitadas)
                .validadas(validadas)
                .enEspera(enEspera)
                .pagoPendiente(pagoPendiente)
                .canceladas(canceladas)
                .porcentajeValidado(porcentajeValidado)
                .build();
    }

    @Override
    @Transactional
    public AdminEntradaResponseDTO validarManualmente(Long entradaId, Usuario validador) {
        Entrada entrada = entradaRepository.findById(entradaId)
                .orElseThrow(() -> new RuntimeException("Entrada no encontrada con ID: " + entradaId));

        if (entrada.getEstado() == EstadoEntrada.USADA) {
            String detalle = construirDetalleUsoPrevio(entrada);
            throw new RuntimeException("Esta entrada ya fue validada" + detalle + ".");
        }

        if (entrada.getEstado() == EstadoEntrada.CANCELADA) {
            throw new RuntimeException("No se puede validar una entrada cancelada o reembolsada.");
        }

        if (entrada.getEstado() == EstadoEntrada.RESERVADA) {
            throw new RuntimeException("No se puede validar esta entrada porque el pago aún está pendiente.");
        }

        if (entrada.getEvento() != null
                && entrada.getEvento().getFechaFin() != null
                && entrada.getEvento().getFechaFin().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("No se puede validar: el evento ya ha finalizado.");
        }

        entrada.setEstado(EstadoEntrada.USADA);
        entrada.setFechaIngreso(LocalDateTime.now());
        entrada.setValidadoPor(validador);

        Entrada guardada = entradaRepository.save(entrada);
        return mapearEntrada(guardada);
    }

    @Override
    @Transactional
    public AdminEntradaResponseDTO revertirValidacion(Long entradaId) {
        Entrada entrada = entradaRepository.findById(entradaId)
                .orElseThrow(() -> new RuntimeException("Entrada no encontrada con ID: " + entradaId));

        if (entrada.getEstado() != EstadoEntrada.USADA) {
            throw new RuntimeException("Solo se puede revertir una entrada que ya se encuentre validada (USADA).");
        }

        entrada.setEstado(EstadoEntrada.VALIDA);
        entrada.setFechaIngreso(null);
        entrada.setValidadoPor(null);

        Entrada guardada = entradaRepository.save(entrada);
        return mapearEntrada(guardada);
    }

    @Override
    public AdminEntradaResponseDTO mapearEntrada(Entrada entrada) {
        Long eventoId = (entrada.getEvento() != null) ? entrada.getEvento().getId() : null;
        String eventoNombre = (entrada.getEvento() != null && entrada.getEvento().getNombre() != null)
                ? entrada.getEvento().getNombre()
                : "Evento Inactivo/Eliminado";
        String tipoNombre = (entrada.getTipoEntrada() != null && entrada.getTipoEntrada().getNombre() != null)
                ? entrada.getTipoEntrada().getNombre()
                : "Entrada General";

        Usuario titular = (entrada.getCompra() != null) ? entrada.getCompra().getUsuario() : null;
        String usuarioEmail = (titular != null && titular.getEmail() != null) ? titular.getEmail() : "N/A";
        String nombreSolo = (titular != null && titular.getNombre() != null) ? titular.getNombre() : "";
        String apellidoSolo = (titular != null && titular.getApellido() != null) ? titular.getApellido() : "";
        String usuarioNombre = (titular != null)
                ? (nombreSolo + " " + apellidoSolo).trim()
                : "N/A";
        if (usuarioNombre.isBlank()) {
            usuarioNombre = "N/A";
        }

        Long compraId = (entrada.getCompra() != null) ? entrada.getCompra().getId() : null;

        Usuario validador = entrada.getValidadoPor();
        String validadoPor = null;
        if (validador != null) {
            String vNombre = validador.getNombre() != null ? validador.getNombre() : "";
            String vApellido = validador.getApellido() != null ? validador.getApellido() : "";
            String full = (vNombre + " " + vApellido).trim();
            validadoPor = !full.isBlank() ? full : validador.getEmail();
        }

        EstadoEntrada estado = entrada.getEstado();
        String estadoTecnico = (estado != null) ? estado.name() : "DESCONOCIDO";
        String estadoValidacion = mapearEstadoValidacion(estado);
        boolean validada = (estado == EstadoEntrada.USADA);

        return AdminEntradaResponseDTO.builder()
                .id(entrada.getId())
                .codigo(entrada.getCodigo())
                .codigoQr(entrada.getCodigoQr())
                .eventoId(eventoId)
                .eventoNombre(eventoNombre)
                .tipoEntradaNombre(tipoNombre)
                .estado(estadoTecnico)
                .estadoValidacion(estadoValidacion)
                .validada(validada)
                .usuarioEmail(usuarioEmail)
                .usuarioNombre(usuarioNombre)
                .usuarioNombreSolo(nombreSolo)
                .usuarioApellido(apellidoSolo)
                .compraId(compraId)
                .fechaCreacion(entrada.getFechaCreacion())
                .fechaIngreso(entrada.getFechaIngreso())
                .validadoPor(validadoPor)
                .build();
    }

    private String mapearEstadoValidacion(EstadoEntrada estado) {
        if (estado == null) {
            return "DESCONOCIDO";
        }
        return switch (estado) {
            case USADA -> "VALIDADA";
            case VALIDA -> "EN_ESPERA";
            case RESERVADA -> "PAGO_PENDIENTE";
            case CANCELADA -> "CANCELADA";
        };
    }

    private EstadoEntrada parsearEstadoFiltro(String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return null;
        }
        String norm = filtro.trim().toUpperCase();
        return switch (norm) {
            case "TODOS", "ALL" -> null;
            case "VALIDADA", "USADA" -> EstadoEntrada.USADA;
            case "EN_ESPERA", "PENDIENTE_VALIDACION", "VALIDA" -> EstadoEntrada.VALIDA;
            case "PAGO_PENDIENTE", "RESERVADA" -> EstadoEntrada.RESERVADA;
            case "CANCELADA" -> EstadoEntrada.CANCELADA;
            default -> throw new RuntimeException("Filtro de estado inválido: " + filtro
                    + ". Valores válidos: EN_ESPERA, VALIDADA, PAGO_PENDIENTE, CANCELADA, VALIDA, USADA, RESERVADA.");
        };
    }

    private String construirDetalleUsoPrevio(Entrada entrada) {
        StringBuilder sb = new StringBuilder();
        if (entrada.getFechaIngreso() != null) {
            sb.append(" el ").append(entrada.getFechaIngreso().format(FECHA_HORA_FMT));
        }
        if (entrada.getValidadoPor() != null) {
            String nombre = ((entrada.getValidadoPor().getNombre() != null ? entrada.getValidadoPor().getNombre() : "")
                    + " " + (entrada.getValidadoPor().getApellido() != null ? entrada.getValidadoPor().getApellido() : "")).trim();
            if (!nombre.isBlank()) {
                sb.append(" por ").append(nombre);
            }
        }
        return sb.toString();
    }
}
