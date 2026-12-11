package software.ulpgc.architecture.model;

/**
 * Building where employees can clock in. Only active buildings
 * are valid for the tracking-service.
 */
public record Building(String id, String name, String address, boolean active) {
    public Building withId(String id) {
        return new Building(id, name, address, active);
    }
}
