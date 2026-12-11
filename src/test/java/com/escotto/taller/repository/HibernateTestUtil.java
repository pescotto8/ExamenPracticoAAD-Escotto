package com.escotto.taller.repository;

import com.escotto.taller.model.Cita;
import com.escotto.taller.model.Cliente;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Crea una SessionFactory sobre H2 en memoria para los tests (esquema create-drop).
 */
public final class HibernateTestUtil {

    private HibernateTestUtil() {
    }

    public static SessionFactory crearSessionFactory() {
        return new Configuration()
                .addAnnotatedClass(Cliente.class)
                .addAnnotatedClass(Cita.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:hibernate;DB_CLOSE_DELAY=-1")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .buildSessionFactory();
    }
}
