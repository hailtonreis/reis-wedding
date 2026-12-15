package br.com.reis_wedding.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.reis_wedding.dto.AdministradorAtualizacaoDTO;
import br.com.reis_wedding.dto.AdministradorResponseDTO;
import br.com.reis_wedding.dto.AdministradorSenhaDTO;
import br.com.reis_wedding.dto.AdministradorStatusDTO;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.exception.RecursoNaoEncontradoException;
import br.com.reis_wedding.repository.UsuarioRepository;

@Service
@PreAuthorize("hasRole('MASTER_ADMIN')")
public class AdministradorService {

    private final UsuarioRepository usuarioRepository;
    private final CasamentoService casamentoService;
    private final PasswordEncoder passwordEncoder;

    public AdministradorService(
            UsuarioRepository usuarioRepository,
            CasamentoService casamentoService,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.casamentoService = casamentoService;
        this.passwordEncoder = passwordEncoder;
    }

    // =========================================================
    // LISTAR ADMINISTRADORES DO CASAMENTO
    // =========================================================

    @Transactional(readOnly = true)
    public List<AdministradorResponseDTO> listarAdministradores(
            Long casamentoId) {

        validarCasamentoId(casamentoId);

        casamentoService.buscarPorId(casamentoId);

        return usuarioRepository
                .findByCasamentoIdOrderByNomeAsc(casamentoId)
                .stream()
                .filter(this::isAdministradorCasamento)
                .map(this::montarResposta)
                .toList();
    }

    // =========================================================
    // ATUALIZAR DADOS DO ADMINISTRADOR
    // =========================================================

    @Transactional
    public AdministradorResponseDTO atualizarAdministrador(
            Long casamentoId,
            Long usuarioId,
            AdministradorAtualizacaoDTO request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Informe os dados do administrador.");
        }

        Usuario usuario = buscarAdministrador(
                casamentoId, usuarioId);

        String nome = validarNome(request.nome());
        String email = normalizarEmail(request.email());

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(
                email, usuarioId)) {

            throw new IllegalArgumentException(
                    "Este e-mail já está cadastrado.");
        }

        // Verifica se houve alteracao efetiva do e-mail.
        boolean emailAlterado =
                !Objects.equals(usuario.getEmail(), email);

        usuario.setNome(nome);
        usuario.setEmail(email);

        // Invalida os tokens anteriores somente quando
        // houver alteracao do e-mail.
        if (emailAlterado) {
            usuario.incrementarTokenVersion();
        }

        return montarResposta(
                usuarioRepository.save(usuario));
    }

    // =========================================================
    // ATIVAR OU DESATIVAR ADMINISTRADOR
    // =========================================================

    @Transactional
    public AdministradorResponseDTO atualizarStatus(
            Long casamentoId,
            Long usuarioId,
            AdministradorStatusDTO request) {

        if (request == null || request.ativo() == null) {

            throw new IllegalArgumentException(
                    "Informe o status do administrador.");
        }

        Usuario usuario = buscarAdministrador(
                casamentoId, usuarioId);

        // Verifica se houve alteracao efetiva do status.
        boolean statusAlterado =
                !Objects.equals(
                        usuario.getAtivo(),
                        request.ativo());

        usuario.setAtivo(request.ativo());

        // Invalida os tokens anteriores na desativacao
        // ou reativacao do administrador.
        if (statusAlterado) {
            usuario.incrementarTokenVersion();
        }

        return montarResposta(
                usuarioRepository.save(usuario));
    }

    // =========================================================
    // REDEFINIR SENHA DO ADMINISTRADOR
    // =========================================================

    @Transactional
    public void redefinirSenha(
            Long casamentoId,
            Long usuarioId,
            AdministradorSenhaDTO request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Informe a nova senha.");
        }

        Usuario usuario = buscarAdministrador(
                casamentoId, usuarioId);

        validarSenha(request.senha());

        usuario.setSenha(
                passwordEncoder.encode(request.senha()));

        // Invalida todos os tokens emitidos anteriormente
        // para este administrador.
        usuario.incrementarTokenVersion();

        usuarioRepository.save(usuario);
    }

    // =========================================================
    // BUSCAR ADMINISTRADOR DO CASAMENTO
    // =========================================================

    private Usuario buscarAdministrador(
            Long casamentoId,
            Long usuarioId) {

        validarCasamentoId(casamentoId);

        if (usuarioId == null || usuarioId <= 0) {

            throw new IllegalArgumentException(
                    "O ID do administrador é inválido.");
        }

        Usuario usuario = usuarioRepository
                .buscarPorIdParaAtualizacao(usuarioId)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Administrador não encontrado."));

        if (!isAdministradorCasamento(usuario)
                || usuario.getCasamento() == null
                || !casamentoId.equals(
                        usuario.getCasamento().getId())) {

            throw new RecursoNaoEncontradoException(
                    "Administrador não encontrado neste casamento.");
        }

        return usuario;
    }

    // =========================================================
    // VERIFICAR PERFIL ADMINISTRATIVO
    // =========================================================

    private boolean isAdministradorCasamento(Usuario usuario) {

        String role = usuario.getRole();

        if (role == null) {
            return false;
        }

        role = role.trim();

        return "CASAMENTO_ADMIN".equals(role)
                || "ROLE_CASAMENTO_ADMIN".equals(role);
    }

    // =========================================================
    // VALIDAR ID DO CASAMENTO
    // =========================================================

    private void validarCasamentoId(Long casamentoId) {

        if (casamentoId == null || casamentoId <= 0) {

            throw new IllegalArgumentException(
                    "O ID do casamento é inválido.");
        }
    }

    // =========================================================
    // VALIDAR NOME
    // =========================================================

    private String validarNome(String nome) {

        if (nome == null || nome.isBlank()) {

            throw new IllegalArgumentException(
                    "O nome do administrador é obrigatório.");
        }

        String nomeNormalizado = nome.trim();

        if (nomeNormalizado.length() > 150) {

            throw new IllegalArgumentException(
                    "O nome não pode ultrapassar 150 caracteres.");
        }

        return nomeNormalizado;
    }

    // =========================================================
    // NORMALIZAR E VALIDAR E-MAIL
    // =========================================================

    private String normalizarEmail(String email) {

        if (email == null || email.isBlank()) {

            throw new IllegalArgumentException(
                    "O e-mail do administrador é obrigatório.");
        }

        String emailNormalizado =
                email.trim().toLowerCase(Locale.ROOT);

        if (emailNormalizado.length() > 150
                || !emailNormalizado.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "E-mail do administrador inválido.");
        }

        return emailNormalizado;
    }

    // =========================================================
    // VALIDAR SENHA
    // =========================================================

    private void validarSenha(String senha) {

        if (senha == null
                || senha.isBlank()
                || senha.length() < 8) {

            throw new IllegalArgumentException(
                    "A senha deve possuir pelo menos 8 caracteres.");
        }

        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "A senha não pode ultrapassar 72 bytes.");
        }
    }

    // =========================================================
    // MONTAR RESPOSTA SEM EXPOR A SENHA
    // =========================================================

    private AdministradorResponseDTO montarResposta(
            Usuario usuario) {

        return new AdministradorResponseDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                "CASAMENTO_ADMIN",
                usuario.getCasamento().getId(),
                Boolean.TRUE.equals(usuario.getAtivo())
        );
    }
}

// =============================================================
// FIM DO ARQUIVO
// ADMINISTRADORSERVICE.JAVA - REIS WEDDING
// =============================================================