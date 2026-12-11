package com.escotto.taller.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Singleton con la {@link SessionFactory} de Hibernate que usa {@code HibernateService}.
 * Lee {@code hibernate.cfg.xml} y añade las credenciales desde {@link AppProperties}.
 */
public final class HibernateUtil {

    private static SessionFactory sessionFactory;

    private HibernateUtil() {
    }

    /**
     * Crea la SessionFactory la primera vez que se pide.
     *
     * @return la SessionFactory compartida
     */
    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            sessionFactory = new Configuration().configure()
                    .setProperty("hibernate.connection.url", AppProperties.get("DB_URL"))
                    .setProperty("hibernate.connection.username", AppProperties.get("DB_USER"))
                    .setProperty("hibernate.connection.password", AppProperties.get("DB_PASSWORD"))
                    .buildSessionFactory();
        }
        return sessionFactory;
    }

    /** Cierra la SessionFactory al terminar la aplicación. */
    public static synchronized void close() {
        if (sessionFactory != null && sessionFactory.isOpen()) {
            sessionFactory.close();
        }
    }
}
