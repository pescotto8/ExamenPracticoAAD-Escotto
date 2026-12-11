package com.escotto.taller.repository;

import com.escotto.taller.exception.DataAccessException;
import com.escotto.taller.model.Cita;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Implementación de {@link CitaRepo} con Hibernate. Recibe la SessionFactory por constructor.
 */
public class CitaRepoImpl implements CitaRepo {

    private final SessionFactory sessionFactory;

    /**
     * @param sessionFactory factoría de sesiones de Hibernate
     */
    public CitaRepoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Optional<Cita> findById(Integer id) {
        try (Session session = sessionFactory.openSession()) {
            return Optional.ofNullable(session.find(Cita.class, id));
        } catch (HibernateException e) {
            throw new DataAccessException("Error al buscar la cita " + id, e);
        }
    }

    @Override
    public void update(Cita cita) {
        try {
            sessionFactory.inTransaction(session -> session.merge(cita));
        } catch (HibernateException e) {
            throw new DataAccessException("Error al actualizar la cita " + cita.getId(), e);
        }
    }

    @Override
    public List<Cita> findByImporteMayorQue(BigDecimal importeMinimo) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery("from Cita where importe > :minimo order by importe desc", Cita.class)
                    .setParameter("minimo", importeMinimo)
                    .list();
        } catch (HibernateException e) {
            throw new DataAccessException("Error al buscar las citas de más de " + importeMinimo, e);
        }
    }
}
