package com.pry.farmaciapos;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.servlet.annotation.WebListener;
import javax.servlet.annotation.WebServlet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Detecta registros duplicados en las clases que realmente se empaquetan. */
class RegistroWebTest {
    @Test
    void rutasUnicasYUnaSolaInicializacion() throws Exception {
        Path clases = Paths.get("target/classes").toAbsolutePath();
        Map<String, String> rutas = new HashMap<>();
        List<String> listeners = new ArrayList<>();
        try (Stream<Path> archivos = Files.walk(clases.resolve("com/pry/farmaciapos"))) {
            for (Path archivo : (Iterable<Path>) archivos.filter(p -> p.toString().endsWith(".class"))::iterator) {
                String nombre = clases.relativize(archivo).toString()
                        .replace('\\', '.').replace('/', '.').replaceAll("\\.class$", "");
                Class<?> tipo = Class.forName(nombre, false, getClass().getClassLoader());
                WebServlet servlet = tipo.getAnnotation(WebServlet.class);
                if (servlet != null) {
                    List<String> patrones = new ArrayList<>(Arrays.asList(servlet.value()));
                    patrones.addAll(Arrays.asList(servlet.urlPatterns()));
                    for (String ruta : patrones) {
                        String anterior = rutas.putIfAbsent(ruta, nombre);
                        assertNull(anterior, "Ruta duplicada " + ruta + ": " + anterior + " y " + nombre);
                    }
                }
                if (tipo.isAnnotationPresent(WebListener.class)) listeners.add(nombre);
            }
        }
        assertEquals("com.pry.farmaciapos.controller.FarmaciaServlet", rutas.get("/app/*"));
        assertEquals(Arrays.asList("com.pry.farmaciapos.config.AppListener"), listeners);
    }
}
