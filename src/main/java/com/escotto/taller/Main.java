package com.escotto.taller;

import com.escotto.taller.model.Cliente;
import com.escotto.taller.service.FicherosService;

import java.nio.file.Path;
import java.util.List;

/**
 * Punto de entrada: monta las dependencias y prueba cada historia de usuario en orden.
 */
public class Main {

    private static final Path DIRECTORIO_DATOS = Path.of("data");

    public static void main(String[] args) {
        FicherosService ficherosService = new FicherosService(DIRECTORIO_DATOS);

        // ---------- Servicio de ficheros ----------
        List<Cliente> clientes = probarH1(ficherosService);
    }

    private static void titulo(String texto) {
        System.out.println();
        System.out.println("===== " + texto + " =====");
    }

    private static List<Cliente> probarH1(FicherosService ficherosService) {
        titulo("H1 leerClientes");
        List<Cliente> clientes = ficherosService.leerClientes();
        clientes.forEach(c -> System.out.printf("  %-25s contacto: %-16s citas: %d%n",
                c.getNombre(), c.getPersonaContacto(), c.getCitas().size()));
        return clientes;
    }
}
