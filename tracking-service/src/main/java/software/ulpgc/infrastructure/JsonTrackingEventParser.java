package software.ulpgc.infrastructure;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.architecture.ports.processing.TrackingEventParser;

import java.time.Instant;

public class JsonTrackingEventParser implements TrackingEventParser {
    private final Gson gson;

    public JsonTrackingEventParser() {
        this.gson = new GsonBuilder()
                // Adaptador para deserializar Instant desde texto ISO-8601
                .registerTypeAdapter(Instant.class, (JsonDeserializer<Instant>) (json, type, context) ->
                        Instant.parse(json.getAsString()))
                .create();
    }

    @Override
    public TrackingEvent parse(String input) {
        return gson.fromJson(input, TrackingEvent.class);
    }
}