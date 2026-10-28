package com.example.venta_entrada.ventas.services.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.example.venta_entrada.ventas.dtos.response.AdminCompraResponseDTO;
import com.example.venta_entrada.ventas.dtos.response.AdminEntradaResponseDTO;
import com.example.venta_entrada.ventas.repositories.CompraRepository;
import com.example.venta_entrada.ventas.repositories.EntradaRepository;
import com.example.venta_entrada.ventas.repositories.TipoEntradaRepository;
import com.example.venta_entrada.ventas.services.AdminVentasService;
import com.example.venta_entrada.ventas.services.VentaSchedulerService;

import com.example.venta_entrada.ventas.models.Compra;
import com.example.venta_entrada.ventas.models.Entrada;
import com.example.venta_entrada.ventas.models.EstadoCompra;
import com.example.venta_entrada.ventas.models.EstadoEntrada;
import com.example.venta_entrada.ventas.models.EstadoPago;
import com.example.venta_entrada.ventas.models.TipoEntrada;
import com.example.venta_entrada.ventas.services.MercadoPagoService;
import com.mercadopago.resources.payment.PaymentRefund;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import lombok.RequiredArgsConstructor;

/**
 * Implementacion del servicio de administracion de ventas y entradas.
 */
@Service
@RequiredArgsConstructor
public class AdminVentasServiceImpl implements AdminVentasService {

    private final CompraRepository compraRepository;
    private final EntradaRepository entradaRepository;
    private final TipoEntradaRepository tipoEntradaRepository;
    private final MercadoPagoService mercadoPagoService;
    private final VentaSchedulerService ventaSchedulerService;

    @Override
    public Page<AdminCompraResponseDTO> obtenerTodasLasCompras(Pageable pageable) {
        return compraRepository.findAll(pageable).map(compra -> {
            String uEmail = (compra.getUsuario() != null) ? compra.getUsuario().getEmail() : "Usuario Inactivo";
            String uNombre = (compra.getUsuario() != null) 
                    ? (compra.getUsuario().getNombre() + " " + compra.getUsuario().getApellido()) 
                    : "Usuario Inactivo";
            String mpId = (compra.getPago() != null) ? compra.getPago().getReferenciaPago() : null;

            return AdminCompraResponseDTO.builder()
                    .id(compra.getId())
                    .usuarioEmail(uEmail)
                    .usuarioNombre(uNombre)
                    .total(compra.getTotal())
                    .estado(compra.getEstado() != null ? compra.getEstado().name() : "DESCONOCIDO")
                    .fechaCompra(compra.getFechaCompra())
                    .mercadoPagoId(mpId)
                    .build();
        });
    }

    @Override
    public Page<AdminEntradaResponseDTO> obtenerTodasLasEntradas(Pageable pageable) {
        return entradaRepository.findAll(pageable).map(entrada -> {
            String eventoNombre = (entrada.getEvento() != null && entrada.getEvento().getNombre() != null) 
                    ? entrada.getEvento().getNombre() 
                    : "Evento Inactivo/Eliminado";
            String tipoNombre = (entrada.getTipoEntrada() != null && entrada.getTipoEntrada().getNombre() != null) 
                    ? entrada.getTipoEntrada().getNombre() 
                    : "Entrada General";
            String usuarioEmail = (entrada.getCompra() != null && entrada.getCompra().getUsuario() != null) 
                    ? entrada.getCompra().getUsuario().getEmail() 
                    : "N/A";
            String usuarioNombre = (entrada.getCompra() != null && entrada.getCompra().getUsuario() != null) 
                    ? (entrada.getCompra().getUsuario().getNombre() + " " + entrada.getCompra().getUsuario().getApellido()) 
                    : "N/A";
            Long compraId = (entrada.getCompra() != null) ? entrada.getCompra().getId() : null;

            return AdminEntradaResponseDTO.builder()
                    .id(entrada.getId())
                    .eventoNombre(eventoNombre)
                    .tipoEntradaNombre(tipoNombre)
                    .estado(entrada.getEstado() != null ? entrada.getEstado().name() : "DESCONOCIDO")
                    .usuarioEmail(usuarioEmail)
                    .usuarioNombre(usuarioNombre)
                    .compraId(compraId)
                    .build();
        });
    }

    @Override
    @Transactional
    public void procesarDevolucion(Long compraId) {
        Compra compra = compraRepository.findById(compraId)
                .orElseThrow(() -> new RuntimeException("Compra no encontrada"));
        
        if (compra.getEstado() != EstadoCompra.COMPLETADA) {
            throw new RuntimeException("Solo se pueden devolver compras COMPLETADAS.");
        }
        
        if (compra.getPago() == null || compra.getPago().getReferenciaPago() == null) {
            throw new RuntimeException("No se encontro el ID de MercadoPago para esta compra.");
        }
        
        Long paymentId = Long.valueOf(compra.getPago().getReferenciaPago());
        
        PaymentRefund refund = mercadoPagoService.procesarDevolucion(paymentId);
        
        if (refund != null && "approved".equals(refund.getStatus())) {
            compra.setEstado(EstadoCompra.REEMBOLSADA);
            compra.getPago().setEstado(EstadoPago.REEMBOLSADO);
            
            // Invalidar todas las entradas asociadas a esta compra
            compra.getEntradas().forEach(entrada -> {
                entrada.setEstado(EstadoEntrada.CANCELADA);
            });
            
            compraRepository.save(compra);
        } else {
            throw new RuntimeException("La devolucion fue rechazada por Mercado Pago.");
        }
    }

    @Override
    @Transactional
    public void eliminarCompra(Long id) {
        Compra compra = compraRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Compra no encontrada"));

        // Si tenia entradas reservadas, restaurar el stock antes de eliminar
        if (compra.getEntradas() != null) {
            for (Entrada entrada : compra.getEntradas()) {
                if (entrada.getEstado() == EstadoEntrada.RESERVADA) {
                    TipoEntrada tipo = entrada.getTipoEntrada();
                    if (tipo != null && tipo.getStockDisponible() != null) {
                        tipo.setStockDisponible(tipo.getStockDisponible() + 1);
                        tipoEntradaRepository.save(tipo);
                    }
                }
            }
        }

        compraRepository.delete(compra);
    }

    @Override
    @Transactional
    public int limpiarComprasExpiradas(boolean soloAntiguas) {
        LocalDateTime limite = soloAntiguas ? LocalDateTime.now().minusMinutes(15) : null;
        return ventaSchedulerService.liberarComprasExpiradas(limite);
    }
}
