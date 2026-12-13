package software.ulpgc.common.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

import java.lang.reflect.Type;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Function;

/**
 * JSON serialization shared by every module, so that server and clients use exactly
 * the same format. java.time types are written as ISO-8601 text.
 */
public final class Json {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(Instant.class, new Iso<>(Instant::parse))
            .registerTypeAdapter(LocalDate.class, new Iso<>(LocalDate::parse))
            .registerTypeAdapter(LocalDateTime.class, new Iso<>(LocalDateTime::parse))
            .registerTypeAdapter(LocalTime.class, new Iso<>(LocalTime::parse))
            .registerTypeAdapter(Duration.class, new Iso<>(Duration::parse))
            .create();

    private Json() {
    }

    public static String write(Object value) {
        return GSON.toJson(value);
    }

    public static <T> T read(String json, Type type) {
        return GSON.fromJson(json, type);
    }

    /** Writes the value with toString() (ISO-8601) and reads it back with the given parser. */
    private record Iso<T>(Function<String, T> parser) implements JsonSerializer<T>, JsonDeserializer<T> {
        @Override
        public JsonElement serialize(T value, Type type, JsonSerializationContext context) {
            return new JsonPrimitive(value.toString());
        }

        @Override
        public T deserialize(JsonElement json, Type type, JsonDeserializationContext context) {
            return parser.apply(json.getAsString());
        }
    }
}
