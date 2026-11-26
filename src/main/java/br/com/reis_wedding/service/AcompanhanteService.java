
package br.com.reis_wedding.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.reis_wedding.dto.AcompanhanteResponseDTO;
import br.com.reis_wedding.entity.Acompanhante;
import br.com.reis_wedding.entity.Convite;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.exception.RegraNegocioException;
import br.com.reis_wedding.repository.AcompanhanteRepository;
import br.com.reis_wedding.repository.ConviteRepository;
import br.com.reis_wedding.repository.UsuarioRepository;

@Service
public class AcompanhanteService {

    private final AcompanhanteRepository acompanhanteRepository;
    private final ConviteRepository conviteRepository;
    private final UsuarioRepository usuarioRepository;

    public AcompanhanteService(
            AcompanhanteRepository acompanhanteRepository,
            ConviteRepository conviteRepository,
            UsuarioRepository usuarioRepository) {

        this.acompanhanteRepository = acompanhanteRepository;
        this.conviteRepository = conviteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // =========================================================
    // CADASTRAR ACOMPANHANTE
    // =========================================================

    @Transactional
    public Acompanhante salvar(
            Long conviteId,
            Acompanhante acompanhante) {

        Convite convite = validarAcessoConvite(conviteId);

        if (acompanhante == null || acompanhante.getId() != null) {
            throw new IllegalArgumentException(
                    "Informe um novo acompanhante, sem ID.");
        }

        long quantidadeAtual =
                acompanhanteRepository.countByConviteId(conviteId);

        if (quantidadeAtual >= convite.getLimiteAcompanhantes()) {

            throw new RegraNegocioException(
                    "Limite de acompanhantes atingido para este convite");
        }

        acompanhante.setConvite(convite);

        return acompanhanteRepository.save(acompanhante);
    }

    // =========================================================
    // LISTAR TODOS OS ACOMPANHANTES
    // =========================================================

    @Transactional(readOnly = true)
    public List<Acompanhante> listarTodos() {

        Authentication auth = obterAutenticacao();

        if (!possuiRole(auth, "MASTER_ADMIN")) {

            throw new AccessDeniedException(
                    "Acesso exclusivo do MASTER_ADMIN.");
        }

        return acompanhanteRepository.findAll();
    }

    // =========================================================
    // LISTAR ACOMPANHANTES POR CONVITE
    // =========================================================

    @Transactional(readOnly = true)
    public List<AcompanhanteResponseDTO> listarPorConvite(
            Long conviteId) {

        validarAcessoConvite(conviteId);

        return acompanhanteRepository.findByConviteId(conviteId)
                .stream()
                .map(acompanhante -> {

                    AcompanhanteResponseDTO dto =
                            new AcompanhanteResponseDTO();

                    dto.setId(acompanhante.getId());
                    dto.setConviteId(acompanhante.getConvite().getId());
                    dto.setNome(acompanhante.getNome());
                    dto.setCreatedAt(acompanhante.getCreatedAt());

                    return dto;
                })
                .toList();
    }

    // =========================================================
    // OBTER AUTENTICAÇÃO
    // =========================================================

    private Authentication obterAutenticacao() {

        Authentication auth =
                SecurityContextHolder.getContext().getAuthentication();

        if (auth == null
                || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken) {

            throw new AccessDeniedException(
                    "Usuário não autenticado.");
        }

        return auth;
    }

    // =========================================================
    // VALIDAR PERFIL
    // =========================================================

    private boolean possuiRole(
            Authentication auth,
            String role) {

        return auth.getAuthorities()
                .stream()
                .anyMatch(a ->
                        a.getAuthority().equals("ROLE_" + role));
    }

    // =========================================================
    // VALIDAR ACESSO AO CASAMENTO
    // =========================================================

    private void validarAcessoCasamento(Long casamentoId) {

        Authentication auth = obterAutenticacao();

        if (casamentoId == null || casamentoId <= 0) {

            throw new AccessDeniedException(
                    "Casamento inválido.");
        }

        if (possuiRole(auth, "MASTER_ADMIN")) {
            return;
        }

        if (!possuiRole(auth, "CASAMENTO_ADMIN")) {

            throw new AccessDeniedException(
                    "Perfil sem permissão.");
        }

        Usuario usuario = usuarioRepository
                .findByEmail(auth.getName())
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Usuário não encontrado."));

        if (usuario.getCasamento() == null
                || !casamentoId.equals(
                        usuario.getCasamento().getId())) {

            throw new AccessDeniedException(
                    "Você não possui acesso a este casamento.");
        }
    }

    // =========================================================
    // VALIDAR ACESSO AO CONVITE
    // =========================================================

    private Convite validarAcessoConvite(Long conviteId) {

        obterAutenticacao();

        if (conviteId == null || conviteId <= 0) {

            throw new AccessDeniedException(
                    "Convite inválido.");
        }

        Convite convite = conviteRepository.findById(conviteId)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Convite indisponível ou sem permissão."));

        validarAcessoCasamento(
                convite.getCasamento().getId());

        return convite;
    }

    // FIM DO ARQUIVO
}
