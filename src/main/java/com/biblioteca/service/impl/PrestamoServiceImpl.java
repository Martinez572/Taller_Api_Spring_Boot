package com.biblioteca.service.impl;

import com.biblioteca.dto.PrestamoRequest;
import com.biblioteca.dto.PrestamoResponse;
import com.biblioteca.model.Ejemplar;
import com.biblioteca.model.Prestamo;
import com.biblioteca.repository.EjemplarRepository;
import com.biblioteca.repository.PrestamoRepository;
import com.biblioteca.repository.UsuarioRepository;
import com.biblioteca.service.PrestamoService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PrestamoServiceImpl implements PrestamoService {

    private final PrestamoRepository prestamoRepository;
    private final EjemplarRepository ejemplarRepository;
    private final UsuarioRepository usuarioRepository;

    public PrestamoServiceImpl(PrestamoRepository prestamoRepository,
                               EjemplarRepository ejemplarRepository,
                               UsuarioRepository usuarioRepository) {
        this.prestamoRepository = prestamoRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public PrestamoResponse crearPrestamo(PrestamoRequest request) {

        // 1. Verificar que el usuario exista
        usuarioRepository.findById(request.getUsuarioId())
                .orElseThrow(() -> new RuntimeException(
                        "Usuario no encontrado con id: " + request.getUsuarioId()));

        // 2. Verificar que el ejemplar exista
        Ejemplar ejemplar = ejemplarRepository.findById(request.getEjemplarId())
                .orElseThrow(() -> new RuntimeException(
                        "Ejemplar no encontrado con id: " + request.getEjemplarId()));

        // 3. *** REGLA DE NEGOCIO: el ejemplar debe estar DISPONIBLE ***
        if (!"DISPONIBLE".equals(ejemplar.getEstado())) {
            throw new RuntimeException(
                    "El ejemplar no está disponible. Estado actual: " + ejemplar.getEstado());
        }

        // 4. Cambiar el estado del ejemplar a PRESTADO y guardarlo
        ejemplar.setEstado("PRESTADO");
        ejemplarRepository.save(ejemplar);

        // 5. Crear el préstamo
        Prestamo prestamo = new Prestamo();
        prestamo.setUsuarioId(request.getUsuarioId());
        prestamo.setEjemplarId(request.getEjemplarId());
        prestamo.setFechaPrestamo(LocalDate.now());
        prestamo.setFechaDevolucionEsperada(request.getFechaDevolucionEsperada());
        prestamo.setEstado("ACTIVO");

        return mapToResponse(prestamoRepository.save(prestamo));
    }

    @Override
    public PrestamoResponse registrarDevolucion(String prestamoId) {

        // 1. Buscar el préstamo
        Prestamo prestamo = prestamoRepository.findById(prestamoId)
                .orElseThrow(() -> new RuntimeException(
                        "Préstamo no encontrado con id: " + prestamoId));

        // 2. Verificar que el préstamo no esté ya devuelto
        if ("DEVUELTO".equals(prestamo.getEstado())) {
            throw new RuntimeException("Este préstamo ya fue registrado como devuelto.");
        }

        // 3. *** REGLA DE NEGOCIO: cambiar el estado del ejemplar a DISPONIBLE ***
        Ejemplar ejemplar = ejemplarRepository.findById(prestamo.getEjemplarId())
                .orElseThrow(() -> new RuntimeException(
                        "Ejemplar no encontrado con id: " + prestamo.getEjemplarId()));

        ejemplar.setEstado("DISPONIBLE");
        ejemplarRepository.save(ejemplar);

        // 4. Cambiar el estado del préstamo a DEVUELTO
        prestamo.setEstado("DEVUELTO");

        return mapToResponse(prestamoRepository.save(prestamo));
    }

    @Override
    public PrestamoResponse consultarPrestamo(String id) {
        Prestamo prestamo = prestamoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Préstamo no encontrado con id: " + id));
        return mapToResponse(prestamo);
    }

    @Override
    public List<PrestamoResponse> listarPrestamos() {
        return prestamoRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private PrestamoResponse mapToResponse(Prestamo prestamo) {
        return new PrestamoResponse(
                prestamo.getId(),
                prestamo.getUsuarioId(),
                prestamo.getEjemplarId(),
                prestamo.getFechaPrestamo(),
                prestamo.getFechaDevolucionEsperada(),
                prestamo.getEstado()
        );
    }
}