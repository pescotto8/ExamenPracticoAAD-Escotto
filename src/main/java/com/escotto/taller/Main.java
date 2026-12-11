package com.escotto.taller;

import com.escotto.taller.config.DatabaseConfig;
import com.escotto.taller.config.HibernateUtil;
import com.escotto.taller.model.Cita;
import com.escotto.taller.model.Cliente;
import com.escotto.taller.repository.CitaRepoImpl;
import com.escotto.taller.repository.ClienteRepoImpl;
import com.escotto.taller.service.FicherosService;
import com.escotto.taller.service.HibernateService;
import com.escotto.taller.service.JdbcService;
import org.hibernate.SessionFactory;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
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
        probarH2(ficherosService, clientes);

        // ---------- Servicio JDBC ----------
        try {
            JdbcService jdbcService = new JdbcService(DatabaseConfig.getDataSource());
            titulo("Preparando la base de datos vacía");
            jdbcService.crearEsquema();
            probarH3(jdbcService, clientes);
            probarH4(jdbcService);
            probarH5(jdbcService);
        } finally {
            DatabaseConfig.close();
        }

        // ---------- Servicio Hibernate ----------
        try {
            SessionFactory sessionFactory = HibernateUtil.getSessionFactory();
            HibernateService hibernateService = new HibernateService(
                    new ClienteRepoImpl(sessionFactory), new CitaRepoImpl(sessionFactory));
            Cliente nuevo = probarH6(hibernateService);
            probarH7(hibernateService, nuevo.getId());
            probarH8(hibernateService, nuevo.getId());
            probarH9(hibernateService);
        } finally {
            HibernateUtil.close();
        }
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

    private static void probarH2(FicherosService ficherosService, List<Cliente> clientes) {
        titulo("H2 generarAgenda");
        Path conCitas = ficherosService.generarAgenda(clientes, LocalDate.of(2026, 2, 18));
        Path sinCitas = ficherosService.generarAgenda(clientes, LocalDate.of(2026, 12, 25));
        System.out.println("  Agenda con citas generada en: " + conCitas);
        System.out.println("  Agenda sin citas generada en: " + sinCitas);
    }

    private static void probarH3(JdbcService jdbcService, List<Cliente> clientes) {
        titulo("H3 importarClientes");
        System.out.println("  Primera importación: " + jdbcService.importarClientes(clientes) + " clientes insertados");
        System.out.println("  Segunda importación: " + jdbcService.importarClientes(clientes) + " clientes insertados");
    }

    private static void probarH4(JdbcService jdbcService) {
        titulo("H4 registrarCita");
        Cita cita = Cita.builder()
                .fecha(LocalDate.of(2026, 12, 15))
                .motivo("Revisión de luces")
                .importe(new BigDecimal("60.00"))
                .build();
        int idCita = jdbcService.registrarCita(1, cita);
        System.out.println("  Cita " + idCita + " registrada para el cliente 1; su ultima_cita pasa a " + cita.getFecha());
    }

    private static void probarH5(JdbcService jdbcService) {
        titulo("H5 facturacionPorCliente");
        jdbcService.facturacionPorCliente().forEach(f ->
                System.out.printf("  Cliente %d -> %s EUR%n", f.clienteId(), f.total()));
    }

    private static Cliente probarH6(HibernateService hibernateService) {
        titulo("H6 guardarClienteConCitas");
        Cliente cliente = Cliente.builder()
                .nombre("Autoescuela Vía Rápida")
                .tipo("Empresa")
                .fechaAlta(LocalDate.of(2026, 12, 11))
                .personaContacto("Laura Sanz")
                .telefonoContacto("611222333")
                .build();
        cliente.addCita(Cita.builder().fecha(LocalDate.of(2026, 12, 12))
                .motivo("Revisión pre-ITV").importe(new BigDecimal("95.00")).build());
        cliente.addCita(Cita.builder().fecha(LocalDate.of(2026, 12, 19))
                .motivo("Cambio de correa de distribución").importe(new BigDecimal("620.00")).build());
        Cliente guardado = hibernateService.guardarClienteConCitas(cliente);
        System.out.println("  Guardado cliente " + guardado.getId() + " (" + guardado.getNombre()
                + ") con " + guardado.getCitas().size() + " citas");
        return guardado;
    }

    private static void probarH7(HibernateService hibernateService, int idCliente) {
        titulo("H7 buscarFichaCompleta");
        Cliente ficha = hibernateService.buscarFichaCompleta(idCliente);
        System.out.printf("  Cliente %d: %s (%s) | contacto: %s, tel. %s | alta: %s | última cita: %s%n",
                ficha.getId(), ficha.getNombre(), ficha.getTipo(), ficha.getPersonaContacto(),
                ficha.getTelefonoContacto(), ficha.getFechaAlta(), ficha.getUltimaCita());
        ficha.getCitas().forEach(c -> System.out.printf("    - Cita %d: %s | %s | %s EUR%n",
                c.getId(), c.getFecha(), c.getMotivo(), c.getImporte()));
    }

    /**
     * Mueve la primera cita del cliente creado en H6 a "Transportes Lara" (id 1 tras importar en H3).
     */
    private static void probarH8(HibernateService hibernateService, int idClienteOrigen) {
        titulo("H8 moverCita");
        int idCita = hibernateService.buscarFichaCompleta(idClienteOrigen).getCitas().get(0).getId();
        Cita movida = hibernateService.moverCita(idCita, 1);
        System.out.println("  Cita " + movida.getId() + " (" + movida.getFecha() + ", " + movida.getMotivo()
                + ", " + movida.getImporte() + " EUR) movida del cliente " + idClienteOrigen
                + " al cliente " + movida.getCliente().getId() + " (" + movida.getCliente().getNombre() + ")");
    }

    private static void probarH9(HibernateService hibernateService) {
        titulo("H9 citasCaras (importe > 300 EUR)");
        hibernateService.citasCaras(new BigDecimal("300")).forEach(c ->
                System.out.printf("  %s | %-32s | %8s EUR | %s (contacto: %s)%n",
                        c.fecha(), c.motivo(), c.importe(), c.nombreCliente(), c.personaContacto()));
    }
}
