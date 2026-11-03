package software.ulpgc.infrastructure;

import software.ulpgc.architecture.model.Event;
import software.ulpgc.architecture.ports.out.EventSerializer;

public class JsonEventSerializer implements EventSerializer {
    @Override
    public String serialize(Event event) {
        return "{}";
    }
}
