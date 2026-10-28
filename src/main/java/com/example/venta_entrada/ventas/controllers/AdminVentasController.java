package com.example.venta_entrada.ventas.controllers;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.venta_entrada.ventas.dtos.response.AdminCompraResponseDTO;
import com.example.venta_entrada.ventas.dtos.response.AdminEntradaResponseDTO;
import com.example.venta_entrada.ventas.services.AdminVentasService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/ventas")
@RequiredArgsConstructor
@Tag(name = "Admin Ventas", description = "Endpoints de administracion para ventas y entradas")
@PreAuthorize("hasRole('ADMIN')")
public class AdminVentasController {

    private final AdminVentasService adminVentasService;

    @Operation(summary = "Obtener todas las compras")
    @GetMapping
    public ResponseEntity<Page<AdminCompraResponseDTO>> obtenerTodasLasCompras(Pageable pageable) {
        return ResponseEntity.ok(adminVentasService.obtenerTodasLasCompras(pageable));
    }

    @Operation(summary = "Obtener todas las entradas generadas")
    @GetMapping("/entradas")
    public ResponseEntity<Page<AdminEntradaResponseDTO>> obtenerTodasLasEntradas(Pageable pageable) {
        return ResponseEntity.ok(adminVentasService.obtenerTodasLasEntradas(pageable));
    }

    @Operation(summary = "Procesar devolucion de una compra mediante Mercado Pago")
    @PostMapping("/{id}/devolucion")
    public ResponseEntity<?> procesarDevolucion(@PathVariable Long id) {
        try {
            adminVentasService.procesarDevolucion(id);
            return ResponseEntity.ok(Map.of("mensaje", "Devolucion procesada con exito"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        }
    }

    @Operation(summary = "Eliminar una compra por su ID")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarCompra(@PathVariable Long id) {
        try {
            adminVentasService.eliminarCompra(id);
            return ResponseEntity.ok(Map.of("mensaje", "Compra eliminada exitosamente"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        }
    }

    @Operation(summary = "Limpiar y cancelar compras pendientes expiradas devolviendo cupos")
    @PostMapping("/limpiar-expiradas")
    public ResponseEntity<?> limpiarExpiradas(
            @RequestParam(defaultValue = "true") boolean soloAntiguas) {
        try {
            int canceladas = adminVentasService.limpiarComprasExpiradas(soloAntiguas);
            return ResponseEntity.ok(Map.of(
                "mensaje", "Se cancelaron " + canceladas + " compras pendientes y se liberaron sus entradas.",
                "totalCanceladas", canceladas
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        }
    }
}
