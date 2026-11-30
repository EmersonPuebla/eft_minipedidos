package com.minipedidos.controller;

import com.minipedidos.model.Pedido;
import com.minipedidos.service.PedidoDbService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * CRUD de pedidos sobre PostgreSQL. Es la evidencia directa de la integracion
 * con la base de datos cloud de la EFT.
 */
@RestController
@RequestMapping("/api/db/pedidos")
public class PedidoDbController {

    private final PedidoDbService servicio;

    public PedidoDbController(PedidoDbService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<Pedido> listar() {
        return servicio.listar();
    }

    @GetMapping("/{id}")
    public Pedido obtener(@PathVariable Long id) {
        return servicio.obtener(id)
                .orElseThrow(() -> new NoSuchElementException("No existe el pedido " + id));
    }

    @PostMapping
    public ResponseEntity<Pedido> crear(@Valid @RequestBody Pedido pedido) {
        if (pedido.getPedidoId() == null) {
            pedido.setPedidoId(servicio.siguienteId());
        }
        if (pedido.getEstado() == null) {
            pedido.setEstado("PENDIENTE");
        }
        if (pedido.getFechaCreacion() == null) {
            pedido.setFechaCreacion(System.currentTimeMillis());
        }
        pedido.setFechaActualizacion(System.currentTimeMillis());

        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.guardar(pedido));
    }

    @PutMapping("/{id}")
    public Pedido actualizar(@PathVariable Long id, @Valid @RequestBody Pedido pedido) {
        pedido.setPedidoId(id);
        pedido.setFechaActualizacion(System.currentTimeMillis());
        return servicio.guardar(pedido);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> eliminar(@PathVariable Long id) {
        if (!servicio.eliminar(id)) {
            throw new NoSuchElementException("No existe el pedido " + id);
        }
        return ResponseEntity.ok(Map.of(
                "mensaje", "Pedido eliminado de PostgreSQL",
                "pedidoId", id));
    }
}
