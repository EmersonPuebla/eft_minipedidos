package com.minipedidos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA para la integracion con PostgreSQL (Neon o contenedor local).
 * Se mantiene separada de {@link Pedido} para no acoplar el modelo de
 * mensajeria a la base de datos.
 */
@Entity
@Table(name = "pedidos")
public class PedidoEntity {

    @Id
    @Column(name = "pedido_id", nullable = false)
    private Long pedidoId;

    @Column(nullable = false, length = 120)
    private String cliente;

    @Column(nullable = false, length = 120)
    private String producto;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(length = 40)
    private String estado;

    @Column(name = "tipo_error", length = 80)
    private String tipoError;

    private Integer intentos;

    @Column(name = "ultimo_error", length = 500)
    private String ultimoError;

    @Column(name = "message_id", length = 120)
    private String messageId;

    @Column(name = "fecha_creacion")
    private Long fechaCreacion;

    @Column(name = "fecha_actualizacion")
    private Long fechaActualizacion;

    public PedidoEntity() {
    }

    public static PedidoEntity desde(Pedido pedido) {
        PedidoEntity entidad = new PedidoEntity();
        entidad.pedidoId = pedido.getPedidoId();
        entidad.cliente = pedido.getCliente();
        entidad.producto = pedido.getProducto();
        entidad.cantidad = pedido.getCantidad();
        entidad.estado = pedido.getEstado();
        entidad.tipoError = pedido.getTipoError();
        entidad.intentos = pedido.getIntentos();
        entidad.ultimoError = pedido.getUltimoError();
        entidad.messageId = pedido.getMessageId();
        entidad.fechaCreacion = pedido.getFechaCreacion();
        entidad.fechaActualizacion = pedido.getFechaActualizacion();
        return entidad;
    }

    public Pedido aPedido() {
        Pedido pedido = new Pedido();
        pedido.setPedidoId(pedidoId);
        pedido.setCliente(cliente);
        pedido.setProducto(producto);
        pedido.setCantidad(cantidad);
        pedido.setEstado(estado);
        pedido.setTipoError(tipoError);
        pedido.setIntentos(intentos);
        pedido.setUltimoError(ultimoError);
        pedido.setMessageId(messageId);
        pedido.setFechaCreacion(fechaCreacion);
        pedido.setFechaActualizacion(fechaActualizacion);
        return pedido;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public void setPedidoId(Long pedidoId) {
        this.pedidoId = pedidoId;
    }

    public String getCliente() {
        return cliente;
    }

    public void setCliente(String cliente) {
        this.cliente = cliente;
    }

    public String getProducto() {
        return producto;
    }

    public void setProducto(String producto) {
        this.producto = producto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getTipoError() {
        return tipoError;
    }

    public void setTipoError(String tipoError) {
        this.tipoError = tipoError;
    }

    public Integer getIntentos() {
        return intentos;
    }

    public void setIntentos(Integer intentos) {
        this.intentos = intentos;
    }

    public String getUltimoError() {
        return ultimoError;
    }

    public void setUltimoError(String ultimoError) {
        this.ultimoError = ultimoError;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public Long getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Long fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Long getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(Long fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
}
