package br.com.reis_wedding.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.reis_wedding.dto.AdministradorCadastroDTO;
import br.com.reis_wedding.dto.CadastroCasamentoRequestDTO;
import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.exception.RecursoNaoEncontradoException;
import br.com.reis_wedding.repository.CasamentoRepository;
import br.com.reis_wedding.repository.UsuarioRepository;

@Service
public class CasamentoService {

    private final CasamentoRepository casamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public CasamentoService(
            CasamentoRepository casamentoRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.casamentoRepository = casamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // =========================================================
    // CADASTRAR CASAMENTO
    // =========================================================

    @Transactional
    public Casamento salvar(Casamento casamento) {

        validarDatas(casamento);

        return casamentoRepository.save(casamento);
    }

    // =========================================================
    // CADASTRAR CASAMENTO COM ADMINISTRADORES
    // =========================================================

    @Transactional
    public Casamento cadastrarComAdministradores(
            CadastroCasamentoRequestDTO request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Os dados do cadastro são obrigatórios.");
        }

        Casamento casamento = new Casamento();

        casamento.setNomeNoivo(
                validarNome(request.nomeNoivo(), "noivo"));

        casamento.setNomeNoiva(
                validarNome(request.nomeNoiva(), "noiva"));

        casamento.setDataEvento(request.dataEvento());

        casamento.setDataLimiteRsvp(
                request.dataLimiteRsvp());

        casamento.setAtivo(true);

        validarDatas(casamento);

        List<AdministradorCadastroDTO> administradores =
                request.administradores();

        if (administradores == null
                || administradores.isEmpty()) {

            throw new IllegalArgumentException(
                    "Informe pelo menos um administrador.");
        }

        Set<String> emails = new HashSet<>();

        for (AdministradorCadastroDTO admin : administradores) {

            if (admin == null) {
                throw new IllegalArgumentException(
                        "Administrador inválido.");
            }

            validarNome(admin.nome(), "administrador");

            String email = normalizarEmail(admin.email());

            if (!emails.add(email)) {
                throw new IllegalArgumentException(
                        "E-mail repetido na lista de administradores: "
                                + email);
            }

            if (usuarioRepository.existsByEmailIgnoreCase(email)) {
                throw new IllegalArgumentException(
                        "E-mail já cadastrado: " + email);
            }

            if (admin.senha() == null
                    || admin.senha().isBlank()
                    || admin.senha().length() < 8) {

                throw new IllegalArgumentException(
                        "A senha do administrador deve possuir "
                                + "pelo menos 8 caracteres.");
            }
        }

        // Salva o casamento

        Casamento casamentoSalvo =
                casamentoRepository.save(casamento);

        // Cria e vincula os administradores

        for (AdministradorCadastroDTO admin : administradores) {

            Usuario usuario = new Usuario();

            usuario.setNome(admin.nome().trim());

            usuario.setEmail(
                    normalizarEmail(admin.email()));

            usuario.setSenha(
                    passwordEncoder.encode(admin.senha()));

            usuario.setRole("CASAMENTO_ADMIN");

            usuario.setCasamento(casamentoSalvo);

            usuarioRepository.save(usuario);
        }

        return casamentoSalvo;
    }

    // =========================================================
    // CADASTRAR ADMINISTRADOR EM CASAMENTO EXISTENTE
    // NOVA IMPLEMENTAÇÃO
    // =========================================================

    @Transactional
    public Usuario cadastrarAdministrador(
            Long casamentoId,
            AdministradorCadastroDTO admin) {

        if (casamentoId == null || casamentoId <= 0) {
            throw new IllegalArgumentException(
                    "O ID do casamento é inválido.");
        }

        if (admin == null) {
            throw new IllegalArgumentException(
                    "Os dados do administrador são obrigatórios.");
        }

        // Localiza o casamento existente

        Casamento casamento = buscarPorId(casamentoId);

        // Valida os dados do administrador

        String nome = validarNome(
                admin.nome(), "administrador");

        String email = normalizarEmail(admin.email());

        // Impede o cadastro de e-mail duplicado

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "E-mail já cadastrado: " + email);
        }

        // Valida a senha

        if (admin.senha() == null
                || admin.senha().isBlank()
                || admin.senha().length() < 8) {

            throw new IllegalArgumentException(
                    "A senha do administrador deve possuir "
                            + "pelo menos 8 caracteres.");
        }

        // Cria o novo administrador

        Usuario usuario = new Usuario();

        usuario.setNome(nome);

        usuario.setEmail(email);

        usuario.setSenha(
                passwordEncoder.encode(admin.senha()));

        usuario.setRole("CASAMENTO_ADMIN");

        // Relacionamento direto com o casamento existente

        usuario.setCasamento(casamento);

        // Salva e retorna o administrador cadastrado

        return usuarioRepository.save(usuario);
    }

    // =========================================================
    // LISTAR TODOS OS CASAMENTOS
    // =========================================================

    public List<Casamento> listarTodos() {

        return casamentoRepository.findAll();
    }

    // =========================================================
    // BUSCAR CASAMENTO POR ID
    // =========================================================

    public Casamento buscarPorId(Long id) {

        return casamentoRepository.findById(id)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Casamento não encontrado"));
    }

    // =========================================================
    // ATUALIZAR CASAMENTO
    // =========================================================

    @Transactional
    public Casamento atualizar(Long id, Casamento dados) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken
                || auth.getAuthorities().stream().noneMatch(
                        a -> "ROLE_MASTER_ADMIN".equals(a.getAuthority()))) {
            throw new AccessDeniedException("Perfil sem permissão.");
        }

        Casamento casamento = buscarPorId(id);

        return aplicarConfiguracoes(casamento, dados);
    }

    // =========================================================
    // CONFIGURACOES DO CASAMENTO DO ADMINISTRADOR AUTENTICADO
    // =========================================================

    @Transactional(readOnly = true)
    public Casamento consultarMeuCasamento() {
        return obterCasamentoDoAdministrador();
    }

    @Transactional
    public Casamento atualizarMeuCasamento(Casamento dados) {
        Casamento casamento = obterCasamentoDoAdministrador();
        return aplicarConfiguracoes(casamento, dados);
    }

    private Casamento obterCasamentoDoAdministrador() {
        Authentication auth = SecurityContextHolder.getContext()
                .getAuthentication();

        if (auth == null || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Usuário não autenticado.");
        }

        boolean administrador = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CASAMENTO_ADMIN".equals(a.getAuthority()));

        if (!administrador) {
            throw new AccessDeniedException("Perfil sem permissão.");
        }

        Usuario usuario = usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Usuário não encontrado."));

        if (usuario.getCasamento() == null
                || usuario.getCasamento().getId() == null) {
            throw new AccessDeniedException(
                    "Administrador sem casamento vinculado.");
        }

        return casamentoRepository.findById(usuario.getCasamento().getId())
                .orElseThrow(() -> new AccessDeniedException(
                        "Casamento indisponível ou sem permissão."));
    }

    private Casamento aplicarConfiguracoes(Casamento casamento, Casamento dados) {
        if (dados == null) {
            throw new IllegalArgumentException(
                    "Os dados do casamento são obrigatórios.");
        }

        String nomeNoivo = validarNome(dados.getNomeNoivo(), "noivo");
        String nomeNoiva = validarNome(dados.getNomeNoiva(), "noiva");
        validarDatas(dados);

        casamento.setNomeNoivo(nomeNoivo);
        casamento.setNomeNoiva(nomeNoiva);
        casamento.setDataEvento(dados.getDataEvento());
        casamento.setDataLimiteRsvp(dados.getDataLimiteRsvp());

        return casamentoRepository.save(casamento);
    }

    // =========================================================
    // VALIDAR DATAS
    // =========================================================

    private void validarDatas(Casamento casamento) {

        if (casamento.getDataEvento() == null) {
            throw new IllegalArgumentException(
                    "A data do casamento é obrigatória.");
        }

        if (casamento.getDataLimiteRsvp() == null) {
            throw new IllegalArgumentException(
                    "A data-limite do RSVP é obrigatória.");
        }

        if (casamento.getDataLimiteRsvp()
                .isAfter(casamento.getDataEvento())) {

            throw new IllegalArgumentException(
                    "A data-limite do RSVP não pode ser "
                            + "posterior à data do casamento.");
        }
    }

    // =========================================================
    // VALIDAR NOMES
    // =========================================================

    private String validarNome(String nome, String campo) {

        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome do " + campo + " é obrigatório.");
        }

        String nomeNormalizado = nome.trim();

        if (nomeNormalizado.length() > 100
                && !campo.equals("administrador")) {

            throw new IllegalArgumentException(
                    "O nome do " + campo
                            + " não pode ultrapassar 100 caracteres.");
        }

        if (nomeNormalizado.length() > 150) {

            throw new IllegalArgumentException(
                    "O nome não pode ultrapassar 150 caracteres.");
        }

        return nomeNormalizado;
    }

    // =========================================================
    // NORMALIZAR E-MAIL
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
}

// FIM DO ARQUIVO - CASAMENTOSERVICE.JAVA - REIS WEDDING