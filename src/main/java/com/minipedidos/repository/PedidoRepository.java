package com.minipedidos.repository;

import com.minipedidos.model.PedidoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<PedidoEntity, Long> {

    PedidoEntity findTopByOrderByPedidoIdDesc();
}
