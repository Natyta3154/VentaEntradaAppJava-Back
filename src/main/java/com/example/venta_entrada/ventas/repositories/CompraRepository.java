package com.example.venta_entrada.ventas.repositories;

import com.example.venta_entrada.ventas.models.Compra;
import com.example.venta_entrada.ventas.models.EstadoCompra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface CompraRepository extends JpaRepository<Compra, Long> {
    List<Compra> findByUsuarioId(Long usuarioId);
    List<Compra> findByEstadoAndFechaCompraBefore(EstadoCompra estado, LocalDateTime fecha);
    List<Compra> findByEstado(EstadoCompra estado);
}
