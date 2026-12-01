package com.example.venta_entrada.ventas.services;

import com.example.venta_entrada.usuarios.models.Usuario;
import com.example.venta_entrada.ventas.dtos.response.AdminEntradaResponseDTO;
import com.example.venta_entrada.ventas.dtos.response.ResumenValidacionesDTO;
import com.example.venta_entrada.ventas.models.Entrada;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminValidacionesService {
    Page<AdminEntradaResponseDTO> listarEntradas(Long eventoId, String estadoFiltro, String search, Pageable pageable);
    ResumenValidacionesDTO obtenerResumen(Long eventoId);
    AdminEntradaResponseDTO validarManualmente(Long entradaId, Usuario validador);
    AdminEntradaResponseDTO revertirValidacion(Long entradaId);
    AdminEntradaResponseDTO mapearEntrada(Entrada entrada);
}
