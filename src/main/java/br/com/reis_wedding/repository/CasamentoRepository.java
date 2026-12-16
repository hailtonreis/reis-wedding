package br.com.reis_wedding.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.reis_wedding.entity.Casamento;

public interface CasamentoRepository
        extends JpaRepository<Casamento, Long> {

    boolean existsBySlug(String slug);

    Optional<Casamento> findBySlug(String slug);

}

// FIM DO ARQUIVO