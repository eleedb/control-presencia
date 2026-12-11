package software.ulpgc.architecture.model;

public record Building(String id, String name, String address, boolean active) {
    public Building withActive(boolean active) {
        return new Building(id, name, address, active);
    }
}
