package software.ulpgc.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.common.json.Json;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads a module's settings from {@code configuration.json}.
 * <p>
 * The file is looked up first in the working directory and then in the module folder, so it works
 * whether the program is launched from the project root or from the module itself. The settings class
 * needs a no-argument constructor that sets the defaults: any field missing
 * from the file keeps its default value.
 */
public final class ConfigurationLoader {
    public static final String FILE_NAME = "configuration.json";
    private static final Logger log = LoggerFactory.getLogger(ConfigurationLoader.class);

    private ConfigurationLoader() {
    }

    public static <T> T load(String module, Class<T> type) {
        return load(type, Path.of(FILE_NAME), Path.of(module, FILE_NAME));
    }

    public static <T> T load(Class<T> type, Path... candidates) {
        for (Path path : candidates) {
            if (!Files.exists(path)) continue;
            try {
                T config = Json.read(Files.readString(path, StandardCharsets.UTF_8), type);
                log.info("Configuración cargada de {}", path.toAbsolutePath());
                return config == null ? defaults(type) : config;
            } catch (IOException e) {
                throw new UncheckedIOException("No se pudo leer " + path, e);
            }
        }
        log.info("No se encontró {}, se usan los valores por defecto", FILE_NAME);
        return defaults(type);
    }

    private static <T> T defaults(Class<T> type) {
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (InstantiationException | IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            throw new IllegalStateException(type.getSimpleName() + " necesita un constructor público sin argumentos", e);
        }
    }
}
