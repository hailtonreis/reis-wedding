
package br.com.reis_wedding.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.reis_wedding.entity.Usuario;

public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

}

