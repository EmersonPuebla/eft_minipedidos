package com.minipedidos.dto;

import com.minipedidos.model.Pedido;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PedidoEventoTest {

    @Test
    void construyeUnEventoValidoDesdeUnPedido() {
        Pedido pedido = new Pedido(1001L, "Ana", "Notebook", 2);
        pedido.setEstado("PENDIENTE");
        pedido.setMessageId("pedido-1001-abc");

        PedidoEvento evento = PedidoEvento.desde(
                pedido, PedidoEvento.CREADO, "API", null);

        assertEquals(1001L, evento.pedidoId());
        assertEquals("Ana", evento.cliente());
        assertEquals("Notebook", evento.producto());
        assertEquals(2, evento.cantidad());
        assertEquals("PEDIDO_CREADO", evento.tipoEvento());
        assertEquals("pedido-1001-abc", evento.messageId());
        assertNotNull(evento.fecha());
        evento.validar();
    }

    @Test
    void generaMessageIdSiElPedidoNoTiene() {
        Pedido pedido = new Pedido(1002L, "Pedro", "Mouse", 1);

        PedidoEvento evento = PedidoEvento.desde(
                pedido, PedidoEvento.PROCESADO, "RABBITMQ", null);

        assertNotNull(evento.messageId());
        evento.validar();
    }

    @Test
    void rechazaEventosConContratoIncompleto() {
        PedidoEvento sinCliente = new PedidoEvento(
                1L, "m", " ", "Mouse", 1, "PENDIENTE",
                PedidoEvento.CREADO, "API", null, 1L);
        assertThrows(IllegalArgumentException.class, sinCliente::validar);

        PedidoEvento cantidadInvalida = new PedidoEvento(
                1L, "m", "Ana", "Mouse", 0, "PENDIENTE",
                PedidoEvento.CREADO, "API", null, 1L);
        assertThrows(IllegalArgumentException.class, cantidadInvalida::validar);

        PedidoEvento sinTipo = new PedidoEvento(
                1L, "m", "Ana", "Mouse", 1, "PENDIENTE",
                "", "API", null, 1L);
        assertThrows(IllegalArgumentException.class, sinTipo::validar);
    }
}
