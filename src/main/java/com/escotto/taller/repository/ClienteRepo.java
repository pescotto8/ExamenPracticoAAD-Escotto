package com.escotto.taller.repository;

import com.escotto.taller.model.Cliente;

import java.util.Optional;

public interface ClienteRepo {
    Cliente save(Cliente cliente);

    Optional<Cliente> findByNombreAndPersonaContacto(String nombre, String personaContacto);

    Optional<Cliente> findById(Integer id);
}
