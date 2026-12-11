package com.escotto.taller.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente del taller. Se usa como POJO de Jackson (lectura de clientes.json)
 * y como entidad JPA (tabla {@code clientes}).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Entity
@Table(name = "cliente")
public class Cliente implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    /** "Empresa" o "Particular". */
    @Column(name = "tipo", nullable = false)
    private String tipo;

    @Column(name = "fecha_alta")
    private LocalDate fechaAlta;

    @Column(name = "persona_contacto", nullable = false)
    private String personaContacto;

    @Column(name = "telefono_contacto")
    private String telefonoContacto;

    @Column(name = "ultima_cita")
    private LocalDate ultimaCita;

    @Builder.Default
    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Cita> citas = new ArrayList<>();

    /**
     * Añade una cita al cliente manteniendo sincronizados los dos lados de la relación.
     *
     * @param cita cita a añadir
     */
    public void addCita(Cita cita) {
        cita.setCliente(this);
        citas.add(cita);
    }

    /**
     * Quita una cita del cliente y rompe la referencia inversa.
     *
     * @param cita cita a quitar
     */
    public void removeCita(Cita cita) {
        citas.remove(cita);
        cita.setCliente(null);
    }
}
