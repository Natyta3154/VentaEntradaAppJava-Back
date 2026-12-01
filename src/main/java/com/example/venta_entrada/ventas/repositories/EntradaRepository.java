package com.example.venta_entrada.ventas.repositories;

import com.example.venta_entrada.ventas.models.Entrada;
import com.example.venta_entrada.ventas.models.EstadoEntrada;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EntradaRepository extends JpaRepository<Entrada, Long> {
    Optional<Entrada> findByCodigoQr(String codigoQr);
    List<Entrada> findByCompraId(Long compraId);
    Page<Entrada> findByCompraUsuarioId(Long usuarioId, Pageable pageable);
    int countByEventoIdAndEstadoNot(Long eventoId, EstadoEntrada estado);
    int countByTipoEntradaIdAndEstadoNot(Long tipoEntradaId, EstadoEntrada estado);

    long countByEstado(EstadoEntrada estado);
    long countByEventoIdAndEstado(Long eventoId, EstadoEntrada estado);

    @Query("""
            SELECT e FROM Entrada e
            LEFT JOIN e.evento ev
            LEFT JOIN e.compra c
            LEFT JOIN c.usuario u
            WHERE (:eventoId IS NULL OR ev.id = :eventoId)
              AND (:estado IS NULL OR e.estado = :estado)
              AND (
                  :search IS NULL OR :search = ''
                  OR LOWER(COALESCE(u.nombre, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(COALESCE(u.apellido, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(CONCAT(COALESCE(u.nombre, ''), ' ', COALESCE(u.apellido, ''))) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(COALESCE(e.codigo, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(COALESCE(e.codigoQr, '')) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            ORDER BY e.id DESC
            """)
    Page<Entrada> buscarParaValidacion(
            @Param("eventoId") Long eventoId,
            @Param("estado") EstadoEntrada estado,
            @Param("search") String search,
            Pageable pageable
    );
}
