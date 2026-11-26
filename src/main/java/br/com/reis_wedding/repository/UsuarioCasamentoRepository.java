package br.com.reis_wedding.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.reis_wedding.entity.UsuarioCasamento;

public interface UsuarioCasamentoRepository
        extends JpaRepository<UsuarioCasamento, Long> {

    // Busca os casamentos vinculados a um usuário
    List<UsuarioCasamento> findByUsuarioId(Long usuarioId);

    // Busca os usuários vinculados a um casamento
    List<UsuarioCasamento> findByCasamentoId(Long casamentoId);

    // Busca um vínculo específico entre usuário e casamento
    Optional<UsuarioCasamento> findByUsuarioIdAndCasamentoId(
            Long usuarioId,
            Long casamentoId
    );

    // Verifica se o usuário já está vinculado ao casamento
    boolean existsByUsuarioIdAndCasamentoId(
            Long usuarioId,
            Long casamentoId
    );

}

// FIM DO ARQUIVO