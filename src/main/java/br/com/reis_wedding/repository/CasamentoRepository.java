
package br.com.reis_wedding.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.reis_wedding.entity.Casamento;

public interface CasamentoRepository
        extends JpaRepository<Casamento, Long> {

    // =========================================================
    // METODOS EXISTENTES
    // =========================================================

    boolean existsBySlug(String slug);

    Optional<Casamento> findBySlug(String slug);

    // =========================================================
    // BLOQUEIO PARA ATUALIZACOES CONCORRENTES
    // =========================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Casamento c WHERE c.id = :id")
    Optional<Casamento> buscarPorIdParaAtualizacao(
            @Param("id") Long id);

}

// =============================================================
// FIM DO ARQUIVO
// CASAMENTOREPOSITORY.JAVA - REIS WEDDING
// =============================================================
