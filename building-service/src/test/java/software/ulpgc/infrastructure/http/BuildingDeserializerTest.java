package software.ulpgc.infrastructure.http;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.common.error.InvalidDataException;

import static org.junit.jupiter.api.Assertions.*;

class BuildingDeserializerTest {
    @Test
    void lee_un_edificio_completo() {
        Building b = BuildingDeserializer.read("""
                {"id": "B1", "name": "Informática", "address": "Tafira", "active": true}""");
        assertEquals(new Building("B1", "Informática", "Tafira", true), b);
    }

    @Test
    void el_nombre_y_el_id_son_obligatorios() {
        assertThrows(InvalidDataException.class, () -> BuildingDeserializer.read("""
                {"id": " ", "name": "X"}"""));
        assertThrows(InvalidDataException.class, () -> BuildingDeserializer.read("""
                {"id": "B1"}"""));
        assertThrows(InvalidDataException.class, () -> BuildingDeserializer.read("""
                {"id": "B1", "name": null}"""));
    }

    @Test
    void recorta_los_textos_y_la_direccion_ausente_es_vacia() {
        Building b = BuildingDeserializer.read("""
                {"id": " B1 ", "name": " X ", "active": true}""");
        assertEquals(new Building("B1", "X", "", true), b);
    }

    @Test
    void active_ausente_es_false() {
        assertFalse(BuildingDeserializer.read("""
                {"id": "B1", "name": "X"}""").active());
    }

    @Test
    void rechaza_cuerpos_vacios_o_con_tipos_incorrectos() {
        assertThrows(InvalidDataException.class, () -> BuildingDeserializer.read(""));
        assertThrows(InvalidDataException.class, () -> BuildingDeserializer.read("[]"));
        assertThrows(InvalidDataException.class, () -> BuildingDeserializer.read("""
                {"id": {"x": 1}, "name": "X"}"""));
        assertThrows(InvalidDataException.class, () -> BuildingDeserializer.read("""
                {"id": "B1", "name": "X", "active": "si"}"""));
    }
}
