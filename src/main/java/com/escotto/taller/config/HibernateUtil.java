package com.escotto.taller.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Singleton con la {@link SessionFactory} de Hibernate que usa {@code HibernateService}.
 * Lee {@code hibernate.cfg.xml} y añade usuario y contraseña desde las variables de entorno.
 */
public class HibernateUtil {

    private static final SessionFactory sessionFactory;

    static {
        sessionFactory = new Configuration().configure()
                .setProperty("hibernate.connection.username", System.getenv("DB_USER"))
                .setProperty("hibernate.connection.password", System.getenv("DB_PASSWORD"))
                .buildSessionFactory();
    }

    /**
     * @return la SessionFactory compartida
     */
    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    /** Cierra la SessionFactory al terminar la aplicación. */
    public static void close() {
        if (sessionFactory.isOpen()) {
            sessionFactory.close();
        }
    }
}
