package com.escotto.taller.repository;

import com.escotto.taller.exception.DataAccessException;
import com.escotto.taller.model.Cita;
import com.escotto.taller.model.dto.CitaCaraDTO;
import org.hibernate.HibernateException;
import org.hibernate.SessionFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Implementación de {@link CitaRepo} con Hibernate. Recibe la SessionFactory por constructor.
 */
public class CitaRepoImpl implements CitaRepo {

    private static final String HQL_CITAS_CARAS =
            "select new com.escotto.taller.model.dto.CitaCaraDTO("
                    + "c.fecha, c.motivo, c.importe, cl.nombre, cl.personaContacto) "
                    + "from Cita c join c.cliente cl "
                    + "where c.importe > :minimo "
                    + "order by c.importe desc";

    private final SessionFactory sessionFactory;

    /**
     * @param sessionFactory factoría de sesiones de Hibernate
     */
    public CitaRepoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Optional<Cita> findById(Integer id) {
        try {
            return sessionFactory.fromSession(session -> Optional.ofNullable(session.find(Cita.class, id)));
        } catch (HibernateException e) {
            throw new DataAccessException("Error al buscar la cita " + id, e);
        }
    }

    @Override
    public Cita update(Cita cita) {
        try {
            return sessionFactory.fromTransaction(session -> session.merge(cita));
        } catch (HibernateException e) {
            throw new DataAccessException("Error al actualizar la cita " + cita.getId(), e);
        }
    }

    @Override
    public List<CitaCaraDTO> findImporteMayorQue(BigDecimal importeMinimo) {
        try {
            return sessionFactory.fromSession(session -> session
                    .createSelectionQuery(HQL_CITAS_CARAS, CitaCaraDTO.class)
                    .setParameter("minimo", importeMinimo)
                    .list());
        } catch (HibernateException e) {
            throw new DataAccessException("Error al buscar las citas de más de " + importeMinimo, e);
        }
    }
}
