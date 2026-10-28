package com.example.venta_entrada.ventas.services;

import com.example.venta_entrada.ventas.models.Compra;
import com.example.venta_entrada.ventas.models.Entrada;
import com.example.venta_entrada.ventas.models.EstadoCompra;
import com.example.venta_entrada.ventas.models.EstadoEntrada;
import com.example.venta_entrada.ventas.models.TipoEntrada;
import com.example.venta_entrada.ventas.repositories.CompraRepository;
import com.example.venta_entrada.ventas.repositories.EntradaRepository;
import com.example.venta_entrada.ventas.repositories.TipoEntradaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Servicio encargado de la expiracion automatica de compras pendientes
 * y la liberacion del stock de entradas reservadas.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VentaSchedulerService {

    private final CompraRepository compraRepository;
    private final EntradaRepository entradaRepository;
    private final TipoEntradaRepository tipoEntradaRepository;

    /**
     * Tarea programada que se ejecuta automaticamente cada 2 minutos (120000 ms).
     * Cancela compras en estado PENDIENTE creadas hace mas de 15 minutos
     * y libera las entradas asociadas devolviendo el cupo/stock.
     */
    @Scheduled(fixedRate = 120000)
    @Transactional
    public void expirarComprasPendientesAutomatico() {
        LocalDateTime limite = LocalDateTime.now().minusMinutes(15);
        liberarComprasExpiradas(limite);
    }

    /**
     * Cancela compras PENDIENTES y libera sus entradas reservadas.
     *
     * @param fechaLimite Fecha y hora limite. Si es null, cancela todas las pendientes.
     * @return Cantidad de compras canceladas.
     */
    @Transactional
    public int liberarComprasExpiradas(LocalDateTime fechaLimite) {
        List<Compra> comprasPendientes;
        if (fechaLimite != null) {
            comprasPendientes = compraRepository.findByEstadoAndFechaCompraBefore(EstadoCompra.PENDIENTE, fechaLimite);
        } else {
            comprasPendientes = compraRepository.findByEstado(EstadoCompra.PENDIENTE);
        }

        if (comprasPendientes.isEmpty()) {
            return 0;
        }

        log.info("Procesando expiracion de {} compras pendientes...", comprasPendientes.size());
        int liberadas = 0;

        for (Compra compra : comprasPendientes) {
            compra.setEstado(EstadoCompra.CANCELADA);

            List<Entrada> entradas = entradaRepository.findByCompraId(compra.getId());
            for (Entrada entrada : entradas) {
                if (entrada.getEstado() == EstadoEntrada.RESERVADA) {
                    entrada.setEstado(EstadoEntrada.CANCELADA);

                    TipoEntrada tipo = entrada.getTipoEntrada();
                    if (tipo != null && tipo.getStockDisponible() != null) {
                        tipo.setStockDisponible(tipo.getStockDisponible() + 1);
                        tipoEntradaRepository.save(tipo);
                    }
                    entradaRepository.save(entrada);
                }
            }

            compraRepository.save(compra);
            liberadas++;
        }

        log.info("Se cancelaron exitosamente {} compras pendientes y se liberaron sus entradas.", liberadas);
        return liberadas;
    }
}
