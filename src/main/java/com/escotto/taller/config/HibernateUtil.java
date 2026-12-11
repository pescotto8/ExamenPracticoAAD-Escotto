package com.escotto.taller.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtil {
    private static final SessionFactory sessionFactory;

    static {
        sessionFactory = new Configuration().configure()
                .setProperty("hibernate.connection.username", System.getenv("DB_USER"))
                .setProperty("hibernate.connection.password", System.getenv("DB_PASSWORD"))
                .buildSessionFactory();
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    public static void close() {
        if (sessionFactory.isOpen()) {
            sessionFactory.close();
        }
    }
}
