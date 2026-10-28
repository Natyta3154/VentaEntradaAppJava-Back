package com.example.venta_entrada.ventas.models;

import com.example.venta_entrada.usuarios.models.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "compras")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Compra {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Usuario usuario;

    @Column(name = "fecha_compra", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime fechaCompra;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCompra estado;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Pago> pagos = new ArrayList<>();

    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Entrada> entradas;

    /**
     * Obtiene el pago más relevante (el aprobado o el último registrado).
     * Mantiene retrocompatibilidad con código existente que utiliza getPago().
     */
    public Pago getPago() {
        if (pagos == null || pagos.isEmpty()) {
            return null;
        }
        return pagos.stream()
                .filter(p -> p.getEstado() == EstadoPago.APROBADO)
                .findFirst()
                .orElse(pagos.get(pagos.size() - 1));
    }

    public void setPago(Pago pago) {
        if (this.pagos == null) {
            this.pagos = new ArrayList<>();
        }
        if (pago != null) {
            pago.setCompra(this);
            this.pagos.add(pago);
        }
    }
}
