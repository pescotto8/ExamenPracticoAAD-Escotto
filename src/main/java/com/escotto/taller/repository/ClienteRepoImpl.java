package com.escotto.taller.repository;

import com.escotto.taller.exception.DataAccessException;
import com.escotto.taller.model.Cliente;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.util.Optional;

public class ClienteRepoImpl implements ClienteRepo {
    private final SessionFactory sessionFactory;

    public ClienteRepoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Cliente save(Cliente cliente) {
        try {
            sessionFactory.inTransaction(session -> session.persist(cliente));
            return cliente;
        } catch (HibernateException e) {
            throw new DataAccessException("Error al guardar el cliente " + cliente.getNombre(), e);
        }
    }

    @Override
    public Optional<Cliente> findByNombreAndPersonaContacto(String nombre, String personaContacto) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery("from Cliente where nombre = :nombre and personaContacto = :contacto",
                            Cliente.class)
                    .setParameter("nombre", nombre)
                    .setParameter("contacto", personaContacto)
                    .uniqueResultOptional();
        } catch (HibernateException e) {
            throw new DataAccessException("Error al buscar el cliente " + nombre, e);
        }
    }

    @Override
    public Optional<Cliente> findById(Integer id) {
        try (Session session = sessionFactory.openSession()) {
            return Optional.ofNullable(session.find(Cliente.class, id));
        } catch (HibernateException e) {
            throw new DataAccessException("Error al buscar el cliente " + id, e);
        }
    }
}
