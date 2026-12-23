package br.com.reis_wedding.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.reis_wedding.dto.AdministradorCadastroDTO;
import br.com.reis_wedding.dto.AtualizacaoStatusCasamentoRequestDTO;
import br.com.reis_wedding.dto.CadastroCasamentoRequestDTO;
import br.com.reis_wedding.dto.ConfiguracaoPixRequestDTO;
import br.com.reis_wedding.dto.ConfiguracaoPixResponseDTO;
import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.exception.RecursoNaoEncontradoException;
import br.com.reis_wedding.repository.CasamentoRepository;
import br.com.reis_wedding.repository.UsuarioRepository;
import br.com.reis_wedding.validation.ConfiguracaoPixValidator;
import org.springframework.dao.DataIntegrityViolationException;
import br.com.reis_wedding.dto.CasamentoPublicoResponseDTO;

@Service
public class CasamentoService {

    private final CasamentoRepository casamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ConfiguracaoPixValidator configuracaoPixValidator;

    public CasamentoService(
            CasamentoRepository casamentoRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            ConfiguracaoPixValidator configuracaoPixValidator) {

        this.casamentoRepository = casamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.configuracaoPixValidator = configuracaoPixValidator;
    }

    // =========================================================
    // CADASTRAR CASAMENTO
    // =========================================================

    @Transactional
    public Casamento salvar(Casamento casamento) {

        if (casamento == null) {

            throw new IllegalArgumentException(
                    "Os dados do casamento são obrigatórios.");
        }

        // Impede a sobrescrita de um casamento existente
        // por meio do endpoint de cadastro.

        if (casamento.getId() != null) {

            throw new IllegalArgumentException(
                    "Não informe o ID ao cadastrar um casamento.");
        }

        Casamento novo = new Casamento();
        novo.setSlug(validarSlugDisponivel(casamento.getSlug()));
        novo.setNomeNoivo(validarNome(casamento.getNomeNoivo(), "noivo"));
        novo.setNomeNoiva(validarNome(casamento.getNomeNoiva(), "noiva"));
        novo.setDataEvento(casamento.getDataEvento());
        novo.setDataLimiteRsvp(casamento.getDataLimiteRsvp());
        novo.setAtivo(true);

        validarDatas(novo);

        return salvarNovoCasamento(novo);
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
        casamento.setSlug(validarSlugDisponivel(request.slug()));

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
                salvarNovoCasamento(casamento);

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

        Authentication auth = SecurityContextHolder.getContext()
                .getAuthentication();

        if (auth == null || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken
                || auth.getAuthorities().stream().noneMatch(
                        a -> "ROLE_MASTER_ADMIN".equals(
                                a.getAuthority()))) {

            throw new AccessDeniedException(
                    "Perfil sem permissão.");
        }

        Casamento casamento = buscarPorId(id);

        return aplicarConfiguracoes(casamento, dados);
    }

    // =========================================================
    // ALTERAR STATUS DO CASAMENTO
    // =========================================================

    @Transactional
    @PreAuthorize("hasRole('MASTER_ADMIN')")
    public Casamento atualizarStatus(
            Long id, AtualizacaoStatusCasamentoRequestDTO request) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException("O ID do casamento é inválido.");
        }

        if (request == null || request.ativo() == null) {
            throw new IllegalArgumentException("Informe o status do casamento.");
        }

        // Bloqueia o registro durante a alteracao do status.
        Casamento casamento = casamentoRepository
                .buscarPorIdParaAtualizacao(id)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Casamento não encontrado."));

        // Verifica se houve alteracao efetiva do status.
        boolean statusAlterado = !Objects.equals(
                casamento.getAtivo(), request.ativo());

        // Preserva as versoes quando o status nao mudar.
        if (!statusAlterado) {
            return casamento;
        }

        casamento.setAtivo(request.ativo());
        Casamento casamentoAtualizado =
                casamentoRepository.save(casamento);

        // Invalida os tokens dos administradores vinculados.
        usuarioRepository.incrementarTokenVersionPorCasamento(id);

        return casamentoAtualizado;
    }

    // =========================================================
    // CONFIGURAÇÕES DO CASAMENTO DO ADMINISTRADOR AUTENTICADO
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

    // =========================================================
    // CONSULTAR CONFIGURAÇÕES PIX DO PRÓPRIO CASAMENTO
    // NOVA IMPLEMENTAÇÃO
    // =========================================================

    @Transactional(readOnly = true)
    public ConfiguracaoPixResponseDTO consultarConfiguracaoPix() {

        Casamento casamento = obterCasamentoDoAdministrador();

        return montarRespostaConfiguracaoPix(casamento);
    }

    // =========================================================
    // ATUALIZAR CONFIGURAÇÕES PIX DO PRÓPRIO CASAMENTO
    // NOVA IMPLEMENTAÇÃO
    // =========================================================

    @Transactional
    public ConfiguracaoPixResponseDTO atualizarConfiguracaoPix(
            ConfiguracaoPixRequestDTO request) {

        // Identifica o casamento exclusivamente pelo
        // administrador autenticado.

        Casamento casamento = obterCasamentoDoAdministrador();

        // Valida os dados recebidos.

        configuracaoPixValidator.validar(request);

        // =====================================================
        // DESABILITAR PIX
        // =====================================================

        // Preserva a chave, o tipo de chave, o nome
        // e a cidade do beneficiário.

        if (!request.pixHabilitado()) {

            casamento.setPixHabilitado(false);

            Casamento casamentoAtualizado =
                    casamentoRepository.save(casamento);

            return montarRespostaConfiguracaoPix(
                    casamentoAtualizado);
        }

        // =====================================================
        // HABILITAR OU ATUALIZAR CONFIGURAÇÕES PIX
        // =====================================================

        // Valida e normaliza a chave conforme o tipo selecionado.

        String chaveNormalizada =
                configuracaoPixValidator.normalizarChave(
                        request.pixTipoChave(),
                        request.pixChave());

        // Atualiza exclusivamente os campos relacionados ao Pix.

        casamento.setPixTipoChave(
                request.pixTipoChave());

        casamento.setPixChave(
                chaveNormalizada);

        casamento.setPixNomeBeneficiario(
                request.pixNomeBeneficiario().trim());

        casamento.setPixCidadeBeneficiario(
                request.pixCidadeBeneficiario().trim());

        casamento.setPixHabilitado(true);

        // Persiste as configurações Pix.

        Casamento casamentoAtualizado =
                casamentoRepository.save(casamento);

        return montarRespostaConfiguracaoPix(
                casamentoAtualizado);
    }

    // =========================================================
    // MONTAR RESPOSTA DAS CONFIGURAÇÕES PIX
    // =========================================================

    private ConfiguracaoPixResponseDTO montarRespostaConfiguracaoPix(
            Casamento casamento) {

        return new ConfiguracaoPixResponseDTO(
                casamento.getId(),
                Boolean.TRUE.equals(casamento.getPixHabilitado()),
                casamento.getPixTipoChave(),
                casamento.getPixChave(),
                casamento.getPixNomeBeneficiario(),
                casamento.getPixCidadeBeneficiario()
        );
    }

    // =========================================================
    // OBTER CASAMENTO DO ADMINISTRADOR AUTENTICADO
    // =========================================================

    private Casamento obterCasamentoDoAdministrador() {

        Authentication auth = SecurityContextHolder.getContext()
                .getAuthentication();

        if (auth == null || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken) {

            throw new AccessDeniedException(
                    "Usuário não autenticado.");
        }

        boolean administrador = auth.getAuthorities().stream()
                .anyMatch(a ->
                        "ROLE_CASAMENTO_ADMIN".equals(
                                a.getAuthority()));

        if (!administrador) {

            throw new AccessDeniedException(
                    "Perfil sem permissão.");
        }

        Usuario usuario = usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Usuário não encontrado."));

        if (usuario.getCasamento() == null
                || usuario.getCasamento().getId() == null) {

            throw new AccessDeniedException(
                    "Administrador sem casamento vinculado.");
        }

        return casamentoRepository
                .findById(usuario.getCasamento().getId())
                .orElseThrow(() -> new AccessDeniedException(
                        "Casamento indisponível ou sem permissão."));
    }

    // =========================================================
    // APLICAR CONFIGURAÇÕES GERAIS DO CASAMENTO
    // =========================================================

    private Casamento aplicarConfiguracoes(
            Casamento casamento,
            Casamento dados) {

        if (dados == null) {

            throw new IllegalArgumentException(
                    "Os dados do casamento são obrigatórios.");
        }

        String nomeNoivo =
                validarNome(dados.getNomeNoivo(), "noivo");

        String nomeNoiva =
                validarNome(dados.getNomeNoiva(), "noiva");

        validarDatas(dados);

        // Atualiza exclusivamente as configurações gerais.
        // Os dados Pix permanecem preservados.

        casamento.setNomeNoivo(nomeNoivo);

        casamento.setNomeNoiva(nomeNoiva);

        casamento.setDataEvento(dados.getDataEvento());

        casamento.setDataLimiteRsvp(
                dados.getDataLimiteRsvp());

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

 // =========================================================
 // VALIDAR FORMATO DO SLUG
 // =========================================================

 private String validarSlug(String slug) {

     if (slug == null || slug.isBlank()) {
         throw new IllegalArgumentException(
                 "O identificador do portal é obrigatório.");
     }

     if (slug.length() > 100) {
         throw new IllegalArgumentException(
                 "O slug não pode ultrapassar 100 caracteres.");
     }

     if (!slug.matches("^[a-z0-9]+(-[a-z0-9]+)*$")) {
         throw new IllegalArgumentException(
                 "Utilize apenas letras minúsculas, "
                 + "números e hífens no slug.");
     }

     return slug;
 }

 // =========================================================
 // CONSULTAR DISPONIBILIDADE DO SLUG
 // =========================================================

 @Transactional(readOnly = true)
 @PreAuthorize("hasRole('MASTER_ADMIN')")
 public boolean consultarDisponibilidadeSlug(String slug) {

     String slugValidado = validarSlug(slug);

     return !casamentoRepository.existsBySlug(slugValidado);
 }

 // =========================================================
 // VALIDAR DISPONIBILIDADE PARA CADASTRO
 // =========================================================

 private String validarSlugDisponivel(String slug) {

     String slugValidado = validarSlug(slug);

     if (casamentoRepository.existsBySlug(slugValidado)) {
         throw new IllegalStateException(
                 "Este identificador já está sendo utilizado.");
     }

     return slugValidado;
 }

 // =========================================================
 // PERSISTIR NOVO CASAMENTO
 // =========================================================

 private Casamento salvarNovoCasamento(Casamento casamento) {

     try {

         return casamentoRepository.saveAndFlush(casamento);

     } catch (DataIntegrityViolationException exception) {

         throw new IllegalStateException(
                 "Não foi possível cadastrar o casamento. "
                 + "Verifique a disponibilidade do identificador.",
                 exception);
     }
 }

//=========================================================
//CONSULTAR CASAMENTO PUBLICO PELO SLUG
//=========================================================

@Transactional(readOnly = true)
public CasamentoPublicoResponseDTO consultarCasamentoPublico(
      String slug) {

  String slugValidado = validarSlug(slug);

  Casamento casamento = casamentoRepository
          .findBySlug(slugValidado)
          .filter(c -> Boolean.TRUE.equals(c.getAtivo()))
          .orElseThrow(() ->
                  new RecursoNaoEncontradoException(
                          "Casamento não encontrado ou indisponível."));

  return new CasamentoPublicoResponseDTO(
          casamento.getId(),
          casamento.getSlug(),
          casamento.getNomeNoivo(),
          casamento.getNomeNoiva(),
          casamento.getDataEvento()
  );
}


}

// =============================================================
// FIM DO ARQUIVO
// CASAMENTOSERVICE.JAVA - REIS WEDDING
// =============================================================
