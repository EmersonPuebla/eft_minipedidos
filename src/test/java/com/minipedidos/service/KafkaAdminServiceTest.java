package com.minipedidos.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Valida las reglas que se aplican antes de contactar a Kafka. No requiere
 * un broker en ejecucion.
 */
class KafkaAdminServiceTest {

    private final KafkaAdminService servicio =
            new KafkaAdminService("localhost:9092");

    @Test
    void rechazaNombresInvalidos() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crearTopico("con espacios", 3, (short) 1, null));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crearTopico(".", 3, (short) 1, null));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crearTopico("", 3, (short) 1, null));
    }

    @Test
    void rechazaParticionesYReplicasFueraDeRango() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crearTopico("pedidos-x", 0, (short) 1, null));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crearTopico("pedidos-x", 21, (short) 1, null));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crearTopico("pedidos-x", 3, (short) 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crearTopico("pedidos-x", 3, (short) 4, null));
    }

    @Test
    void validaLaRetencionAntesDeConectar() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.modificarRetencion("pedidos-x", 0));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.modificarRetencion("pedidos-x", 366));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.modificarConfiguracion("pedidos-x",
                        java.util.Map.of("clave.invalida", "1")));
        assertDoesNotThrow(() -> servicio.bootstrapServers());
    }
}
