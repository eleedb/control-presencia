package software.ulpgc.architecture.model;

import java.util.Arrays;

/** Levels according to the accumulated score. */
public enum Level {
    BRONCE("Bronce", 0),
    PLATA("Plata", 100),
    ORO("Oro", 250),
    PLATINO("Platino", 500),
    DIAMANTE("Diamante", 1000);

    public final String label;
    public final int minPoints;

    Level(String label, int minPoints) {
        this.label = label;
        this.minPoints = minPoints;
    }

    /** The highest level reached with {@code points}. Levels are declared from lowest to highest. */
    public static Level of(int points) {
        return Arrays.stream(values())
                .filter(level -> points >= level.minPoints)
                .reduce(BRONCE, (lower, higher) -> higher);
    }

    public Level next() {
        return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
    }
}
