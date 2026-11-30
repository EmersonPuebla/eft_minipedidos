package com.minipedidos.service;

import com.minipedidos.model.Pedido;
import com.minipedidos.model.PedidoEntity;
import com.minipedidos.repository.PedidoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de pedidos en PostgreSQL.
 *
 * La demo mantiene el almacen en memoria para el panel en vivo, pero cada
 * pedido se replica en la base de datos para cumplir el CRUD de la EFT.
 */
@Service
public class PedidoDbService {

    private final PedidoRepository repository;

    public PedidoDbService(PedidoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Pedido guardar(Pedido pedido) {
        return repository.save(PedidoEntity.desde(pedido)).aPedido();
    }

    @Transactional(readOnly = true)
    public List<Pedido> listar() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "fechaCreacion"))
                .stream()
                .map(PedidoEntity::aPedido)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> obtener(Long pedidoId) {
        return repository.findById(pedidoId).map(PedidoEntity::aPedido);
    }

    @Transactional
    public boolean eliminar(Long pedidoId) {
        if (pedidoId == null || !repository.existsById(pedidoId)) {
            return false;
        }
        repository.deleteById(pedidoId);
        return true;
    }

    @Transactional(readOnly = true)
    public long siguienteId() {
        PedidoEntity ultimo = repository.findTopByOrderByPedidoIdDesc();
        return ultimo == null ? 1001L : ultimo.getPedidoId() + 1;
    }

    @Transactional(readOnly = true)
    public long total() {
        return repository.count();
    }
}
