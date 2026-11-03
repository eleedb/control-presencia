package software.ulpgc.infrastructure;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import software.ulpgc.architecture.model.Event;
import software.ulpgc.architecture.ports.out.EventSerializer;

import java.time.Instant;

public class TrackingEventSerializer implements EventSerializer {

    private final Gson gson;

    public TrackingEventSerializer() {
        this.gson = new GsonBuilder()
                .registerTypeAdapter(Instant.class, (JsonSerializer<Instant>)(src, typeOfSrc, context) ->
                        new JsonPrimitive(src.toString()))
                .setPrettyPrinting()
                .create();
    }

    @Override
    public String serialize(Event event) {
        return gson.toJson(event);
    }
}
