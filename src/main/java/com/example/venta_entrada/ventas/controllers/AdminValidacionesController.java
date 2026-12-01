package com.example.venta_entrada.ventas.controllers;

import com.example.venta_entrada.usuarios.models.Usuario;
import com.example.venta_entrada.usuarios.repositories.UsuarioRepository;
import com.example.venta_entrada.ventas.dtos.response.AdminEntradaResponseDTO;
import com.example.venta_entrada.ventas.dtos.response.ResumenValidacionesDTO;
import com.example.venta_entrada.ventas.services.AdminValidacionesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controlador independiente para la gestión de validaciones (check-in) en el Panel Admin.
 *
 * Permite a administradores y porteros ver en una pestaña dedicada qué entradas
 * ya fueron validadas y cuáles siguen en espera (con nombre y apellido del asistente),
 * filtrar por evento/estado/búsqueda y ejecutar validaciones manuales.
 */
@RestController
@RequestMapping("/api/admin/validaciones")
@RequiredArgsConstructor
@Tag(name = "Admin Validaciones", description = "Gestión independiente de validaciones y control de accesos")
public class AdminValidacionesController {

    private final AdminValidacionesService adminValidacionesService;
    private final UsuarioRepository usuarioRepository;

    @Operation(summary = "Listar entradas con estado de validación (VALIDADA / EN_ESPERA) y filtros")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('PORTERO')")
    public ResponseEntity<Page<AdminEntradaResponseDTO>> listarValidaciones(
            @RequestParam(required = false) Long eventoId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return ResponseEntity.ok(
                adminValidacionesService.listarEntradas(eventoId, estado, search, pageable)
        );
    }

    @Operation(summary = "Obtener métricas resumen de validaciones (global o filtrado por evento)")
    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PORTERO')")
    public ResponseEntity<ResumenValidacionesDTO> obtenerResumen(
            @RequestParam(required = false) Long eventoId) {
        return ResponseEntity.ok(adminValidacionesService.obtenerResumen(eventoId));
    }

    @Operation(summary = "Validar ingreso manualmente (Check-in desde el Panel Admin)")
    @PostMapping("/{entradaId}/validar")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PORTERO')")
    public ResponseEntity<?> validarManualmente(@PathVariable Long entradaId) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            Usuario validador = usuarioRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado"));

            AdminEntradaResponseDTO actualizada = adminValidacionesService.validarManualmente(entradaId, validador);
            return ResponseEntity.ok(actualizada);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        }
    }

    @Operation(summary = "Revertir validación de una entrada (Solo ADMIN: pasa de VALIDADA a EN_ESPERA)")
    @PostMapping("/{entradaId}/revertir")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> revertirValidacion(@PathVariable Long entradaId) {
        try {
            AdminEntradaResponseDTO actualizada = adminValidacionesService.revertirValidacion(entradaId);
            return ResponseEntity.ok(actualizada);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        }
    }
}
