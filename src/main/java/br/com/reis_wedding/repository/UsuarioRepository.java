
package br.com.reis_wedding.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.reis_wedding.entity.Usuario;

public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    // =========================================================
    // METODOS EXISTENTES
    // =========================================================

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    // =========================================================
    // GERENCIAMENTO DE ADMINISTRADORES
    // =========================================================

    List<Usuario> findByCasamentoIdOrderByNomeAsc(
            Long casamentoId);

    boolean existsByEmailIgnoreCaseAndIdNot(
            String email,
            Long id);

    // =========================================================
    // BLOQUEIO PARA ATUALIZACOES CONCORRENTES
    // =========================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.id = :id")
    Optional<Usuario> buscarPorIdParaAtualizacao(
            @Param("id") Long id);

    // =========================================================
    // INVALIDAR TOKENS DOS ADMINISTRADORES DO CASAMENTO
    // =========================================================

    @Modifying(flushAutomatically = true)
    @Query("""
        UPDATE Usuario u
           SET u.tokenVersion = u.tokenVersion + 1
         WHERE u.casamento.id = :casamentoId
           AND TRIM(u.role) IN (
               'CASAMENTO_ADMIN',
               'ROLE_CASAMENTO_ADMIN'
           )
        """)
    int incrementarTokenVersionPorCasamento(
            @Param("casamentoId") Long casamentoId);

}

// =============================================================
// FIM DO ARQUIVO
// USUARIOREPOSITORY.JAVA - REIS WEDDING
// =============================================================
