package software.ulpgc.architecture.model;

public record Employee(String id, String name, String surname) {
    public String fullName() {
        return (name + " " + surname).trim();
    }
}
