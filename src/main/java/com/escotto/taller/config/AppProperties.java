package com.escotto.taller.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Lee la configuración de conexión sin guardar credenciales en el código.
 * Prioridad: variable de entorno ({@code DB_URL}, {@code DB_USER}, {@code DB_PASSWORD})
 * y, si no existe, el fichero {@code application.properties} de la raíz del proyecto
 * (excluido en .gitignore; ver {@code application.properties.example}).
 */
public final class AppProperties {

    private static final Logger LOGGER = Logger.getLogger(AppProperties.class.getName());
    private static final Path FICHERO = Path.of("application.properties");
    private static final Properties PROPIEDADES = cargar();

    private AppProperties() {
    }

    private static Properties cargar() {
        Properties props = new Properties();
        if (Files.exists(FICHERO)) {
            try (InputStream in = Files.newInputStream(FICHERO)) {
                props.load(in);
            } catch (IOException e) {
                LOGGER.log(Level.WARNING, "No se pudo leer " + FICHERO, e);
            }
        }
        return props;
    }

    /**
     * Devuelve el valor de configuración.
     *
     * @param clave nombre de la variable de entorno / propiedad (p. ej. {@code DB_URL})
     * @return valor configurado
     * @throws IllegalStateException si no está definida en ningún sitio
     */
    public static String get(String clave) {
        String valor = System.getenv(clave);
        if (valor == null) {
            valor = PROPIEDADES.getProperty(clave);
        }
        if (valor == null) {
            throw new IllegalStateException("Falta la configuración " + clave
                    + " (variable de entorno o application.properties)");
        }
        return valor;
    }
}
