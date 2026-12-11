package software.ulpgc.infrastructure.http;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.common.error.InvalidDataException;

import java.lang.reflect.Type;

/**
 * Reads a {@link Building} from the JSON received by the API, checking and normalizing it:
 * id and name are mandatory, text is trimmed and a missing address becomes "".
 * Errors are thrown as {@link InvalidDataException}, which the HTTP layer answers with a 400.
 */
public class BuildingDeserializer implements JsonDeserializer<Building> {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(Building.class, new BuildingDeserializer())
            .create();

    public static Building read(String body) {
        Building building;
        try {
            building = GSON.fromJson(body, Building.class);
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException e) {
            throw new InvalidDataException("El edificio no tiene el formato correcto");
        }
        if (building == null) throw new InvalidDataException("El cuerpo de la petición está vacío");
        return building;
    }

    @Override
    public Building deserialize(JsonElement element, Type type, JsonDeserializationContext context) {
        JsonObject json = element.getAsJsonObject();
        String id = text(json, "id");
        String name = text(json, "name");
        String address = text(json, "address");
        check(id, name);
        return new Building(id.trim(), name.trim(), address == null ? "" : address.trim(), bool(json, "active"));
    }

    private static void check(String id, String name) {
        if (id == null || id.isBlank()) throw new InvalidDataException("El id del edificio es obligatorio");
        if (name == null || name.isBlank()) throw new InvalidDataException("El nombre del edificio es obligatorio");
    }

    private static String text(JsonObject json, String field) {
        JsonElement value = json.get(field);
        if (value == null || value.isJsonNull()) return null;
        return value.getAsString();
    }

    private static boolean bool(JsonObject json, String field) {
        JsonElement value = json.get(field);
        if (value == null || value.isJsonNull()) return false;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean())
            throw new InvalidDataException("El campo " + field + " debe ser true o false");
        return value.getAsBoolean();
    }
}
