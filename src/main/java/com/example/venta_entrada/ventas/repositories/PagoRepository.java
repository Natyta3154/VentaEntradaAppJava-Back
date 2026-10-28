package com.example.venta_entrada.ventas.repositories;

import com.example.venta_entrada.ventas.models.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Long> {
    Optional<Pago> findFirstByCompraIdOrderByIdDesc(Long compraId);
    List<Pago> findByCompraId(Long compraId);
    boolean existsByReferenciaPago(String referenciaPago);
}
