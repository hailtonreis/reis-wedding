package br.com.reis_wedding.service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;
import java.util.Comparator;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.reis_wedding.dto.AtualizacaoConviteRequestDTO;
import br.com.reis_wedding.dto.ConfirmacaoPresencaRequestDTO;
import br.com.reis_wedding.dto.ConviteResponseDTO;
import br.com.reis_wedding.dto.GerenciamentoAcompanhantesRequestDTO;
import br.com.reis_wedding.dto.GerenciamentoAcompanhantesRequestDTO.AcompanhanteDTO;
import br.com.reis_wedding.entity.Acompanhante;
import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Convite;
import br.com.reis_wedding.enums.StatusConvite;
import br.com.reis_wedding.exception.RecursoNaoEncontradoException;
import br.com.reis_wedding.repository.AcompanhanteRepository;
import br.com.reis_wedding.repository.CasamentoRepository;
import br.com.reis_wedding.repository.ConviteRepository;
import br.com.reis_wedding.repository.UsuarioRepository;
import br.com.reis_wedding.entity.Usuario;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import br.com.reis_wedding.dto.ConviteMetadadosResponseDTO;
@Service
public class ConviteService {
    private static final ZoneId FUSO_HORARIO =
            ZoneId.of("America/Sao_Paulo");
    private final ConviteRepository conviteRepository;
    private final CasamentoRepository casamentoRepository;
    private final AcompanhanteRepository acompanhanteRepository;
    private final UsuarioRepository usuarioRepository;
    public ConviteService(
            ConviteRepository conviteRepository,
            CasamentoRepository casamentoRepository,
            AcompanhanteRepository acompanhanteRepository,
            UsuarioRepository usuarioRepository) {
        this.conviteRepository = conviteRepository;
        this.casamentoRepository = casamentoRepository;
        this.acompanhanteRepository = acompanhanteRepository;
        this.usuarioRepository = usuarioRepository;
    }
    // =========================================================
    // CADASTRAR CONVITE
    // =========================================================
    @Transactional
    public ConviteResponseDTO salvar(
            Long casamentoId,
            Convite convite) {
        validarAcessoCasamento(casamentoId);
        if (convite == null || convite.getId() != null) {
            throw new IllegalArgumentException(
                    "Informe um novo convite, sem ID.");
        }
        Casamento casamento = casamentoRepository.findById(casamentoId)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Casamento não encontrado"));
        convite.setCasamento(casamento);
        convite.setStatus(StatusConvite.PENDENTE);
        convite.setToken(UUID.randomUUID().toString());
        Convite conviteSalvo = conviteRepository.save(convite);
        return converterParaDTO(conviteSalvo);
    }
    // =========================================================
    // LISTAR TODOS OS CONVITES
    // =========================================================
    @Transactional(readOnly = true)
    public List<ConviteResponseDTO> listarTodos() {
        if (!isMasterAdmin()) {
            throw new AccessDeniedException("Acesso exclusivo do MASTER_ADMIN.");
        }
        return conviteRepository.findAll()
                .stream()
                .map(this::converterParaDTO)
                .toList();
    }
    // =========================================================
    // LISTAR CONVITES POR CASAMENTO
    // =========================================================
    @Transactional(readOnly = true)
    public List<ConviteResponseDTO> listarPorCasamento(
            Long casamentoId) {
        validarAcessoCasamento(casamentoId);
        return conviteRepository.findByCasamentoId(casamentoId)
                .stream()
                .map(this::converterParaDTO)
                .toList();
    }
    // =========================================================
    // CONFIRMAR PRESENÇA POR ID
    // =========================================================
    @Transactional
    public ConviteResponseDTO confirmarPresenca(Long conviteId) {
        validarAcessoConvite(conviteId);
        Convite convite = conviteRepository.findById(conviteId)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Convite não encontrado"));
        validarPrazoRsvp(convite);
        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);
        if (convite.getStatus() != StatusConvite.CONFIRMADO) {
            convite.setStatus(StatusConvite.CONFIRMADO);
            convite.setDataConfirmacao(agora);
        }
        convite.setUpdatedAt(agora);
        Convite conviteSalvo = conviteRepository.save(convite);
        return converterParaDTO(conviteSalvo);
    }
    // =========================================================
    // RECUSAR PRESENÇA POR ID
    // =========================================================
    @Transactional
    public ConviteResponseDTO recusarPresenca(Long conviteId) {

        validarAcessoConvite(conviteId);

        Convite convite = conviteRepository.findById(conviteId)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Convite não encontrado"));

        validarPrazoRsvp(convite);

        // Remove os acompanhantes da confirmação cancelada
        acompanhanteRepository.deleteByConviteId(convite.getId());
        acompanhanteRepository.flush();

        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);

        convite.setStatus(StatusConvite.RECUSADO);
        convite.setDataConfirmacao(null);
        convite.setUpdatedAt(agora);

        Convite conviteSalvo = conviteRepository.save(convite);

        return converterParaDTO(conviteSalvo);
    }

    // FIM DO MÉTODO RECUSAR PRESENÇA POR ID

    // =========================================================
    // CONFIRMAR PRESENÇA POR TOKEN
    // COM GESTÃO DE ACOMPANHANTES
    // =========================================================
    @Transactional
    public ConviteResponseDTO confirmarPresencaPorToken(
            String token,
            ConfirmacaoPresencaRequestDTO request) {
        // Busca o convite pelo token
        Convite convite = buscarConvitePublico(token);
        // Verifica a data-limite do RSVP
        validarPrazoRsvp(convite);
        // Valida a requisição
        if (request == null || request.getAcompanhantes() == null) {
            throw new IllegalArgumentException(
                    "A lista de acompanhantes deve ser informada.");
        }
        // Normaliza os nomes
        List<String> nomes = request.getAcompanhantes()
                .stream()
                .map(nome -> nome == null ? null : nome.trim())
                .toList();
        // Valida nomes nulos ou vazios
        if (nomes.stream().anyMatch(Objects::isNull)
                || nomes.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException(
                    "Todos os acompanhantes devem possuir um nome válido.");
        }
        // Valida o tamanho dos nomes
        if (nomes.stream().anyMatch(nome -> nome.length() > 150)) {
            throw new IllegalArgumentException(
                    "O nome do acompanhante não pode ultrapassar 150 caracteres.");
        }
        // Valida o limite de acompanhantes
        Integer limite = convite.getLimiteAcompanhantes();
        if (limite == null || limite < 0 || nomes.size() > limite) {
            throw new IllegalArgumentException(
                    "Quantidade de acompanhantes acima do limite permitido.");
        }
        // Remove acompanhantes cadastrados anteriormente
        acompanhanteRepository.deleteByConviteId(convite.getId());
        acompanhanteRepository.flush();
        // Prepara a nova lista
        List<Acompanhante> acompanhantes = new ArrayList<>();
        for (String nome : nomes) {
            Acompanhante acompanhante = new Acompanhante();
            acompanhante.setConvite(convite);
            acompanhante.setNome(nome);
            acompanhantes.add(acompanhante);
        }
        // Salva a lista atualizada
        acompanhanteRepository.saveAll(acompanhantes);
        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);
        // Confirma a presença
        if (convite.getStatus() != StatusConvite.CONFIRMADO) {
            convite.setStatus(StatusConvite.CONFIRMADO);
            convite.setDataConfirmacao(agora);
        }
        convite.setUpdatedAt(agora);
        Convite conviteSalvo = conviteRepository.save(convite);
        return converterParaDTO(conviteSalvo);
    }
    // =========================================================
    // RECUSAR PRESENÇA POR TOKEN
    // =========================================================
    @Transactional
    public ConviteResponseDTO recusarPresencaPorToken(String token) {
        Convite convite = buscarConvitePublico(token);
        // Verifica a data-limite do RSVP
        validarPrazoRsvp(convite);

        // Remove os acompanhantes da confirmação cancelada
        acompanhanteRepository.deleteByConviteId(convite.getId());
        acompanhanteRepository.flush();

        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);
        convite.setStatus(StatusConvite.RECUSADO);
        convite.setDataConfirmacao(null);
        convite.setUpdatedAt(agora);
        Convite conviteSalvo = conviteRepository.save(convite);
        return converterParaDTO(conviteSalvo);
    }
    // =========================================================
    // BUSCAR CONVITE POR TOKEN
    // =========================================================
    @Transactional(readOnly = true)
    public ConviteResponseDTO buscarPorToken(String token) {
        Convite convite = buscarConvitePublico(token);
        return converterParaDTO(convite);
    }
    // =========================================================
    // BUSCAR METADADOS PUBLICOS DO CONVITE POR TOKEN
    // =========================================================

    @Transactional(readOnly = true)
    public ConviteMetadadosResponseDTO buscarMetadadosPorToken(
            String token) {

        Convite convite = buscarConvitePublico(token);

        return new ConviteMetadadosResponseDTO(
                convite.getCasamento().getId(),
                convite.getCasamento().getNomeNoivo(),
                convite.getCasamento().getNomeNoiva(),
                convite.getCasamento().getDataEvento());
    }

    // FIM DO METODO BUSCAR METADADOS PUBLICOS

    // =========================================================
    // ATUALIZAR DADOS DO CONVIDADO (ADMINISTRATIVO)
    // Permitido mesmo após o prazo do RSVP
    // =========================================================
    @Transactional
    public ConviteResponseDTO atualizar(
            Long conviteId,
            AtualizacaoConviteRequestDTO request) {
        validarAcessoConvite(conviteId);
        Convite convite = conviteRepository.findById(conviteId)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Convite não encontrado"));
        if (request == null || request.getNomeConvidado() == null
                || request.getNomeConvidado().isBlank()) {
            throw new IllegalArgumentException(
                    "O nome do convidado é obrigatório.");
        }
        String nome = request.getNomeConvidado().trim();
        String telefone = request.getTelefone() == null
                ? null : request.getTelefone().trim();
        if (nome.length() > 150) {
            throw new IllegalArgumentException(
                    "O nome não pode ultrapassar 150 caracteres.");
        }
        if (telefone != null && telefone.length() > 20) {
            throw new IllegalArgumentException(
                    "O telefone não pode ultrapassar 20 caracteres.");
        }
        Integer novoLimite = request.getLimiteAcompanhantes();
        validarLimiteAcompanhantes(convite, novoLimite);
        convite.setNomeConvidado(nome);
        convite.setTelefone(telefone == null || telefone.isBlank()
                ? null : telefone);
        convite.setLimiteAcompanhantes(novoLimite);
        convite.setUpdatedAt(LocalDateTime.now(FUSO_HORARIO));
        return converterParaDTO(conviteRepository.save(convite));
    }
    // =========================================================
    // EXCLUIR CONVITE DEFINITIVAMENTE (ADMINISTRATIVO)
    // =========================================================
    @Transactional
    public void excluir(Long conviteId) {
        validarAcessoConvite(conviteId);

        Convite convite = conviteRepository.findById(conviteId)
                .orElseThrow(() -> new AccessDeniedException(
                        "Convite indisponível ou sem permissão."));

        acompanhanteRepository.deleteByConviteId(conviteId);
        acompanhanteRepository.flush();

        conviteRepository.delete(convite);
        conviteRepository.flush();
    }

    // =========================================================
    // ALTERAR LIMITE DE ACOMPANHANTES
    // =========================================================
    @Transactional
    public ConviteResponseDTO alterarLimiteAcompanhantes(
            Long conviteId,
            Integer novoLimite) {
        validarAcessoConvite(conviteId);
        Convite convite = conviteRepository.findById(conviteId)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Convite não encontrado"));
        validarLimiteAcompanhantes(convite, novoLimite);
        convite.setLimiteAcompanhantes(novoLimite);
        convite.setUpdatedAt(LocalDateTime.now(FUSO_HORARIO));
        Convite conviteSalvo = conviteRepository.save(convite);
        return converterParaDTO(conviteSalvo);
    }
    // =========================================================
    // LISTAR ACOMPANHANTES (ADMINISTRATIVO)
    // =========================================================

    @Transactional(readOnly = true)
    public List<AcompanhanteDTO> listarAcompanhantes(Long conviteId) {
        validarAcessoConvite(conviteId);
        return acompanhanteRepository.findByConviteId(conviteId)
                .stream()
                .sorted(Comparator.comparing(Acompanhante::getId))
                .map(this::converterAcompanhanteParaDTO)
                .toList();
    }

    // =========================================================
    // ATUALIZAR ACOMPANHANTES (ADMINISTRATIVO)
    // Permitido mesmo após o prazo do RSVP
    // =========================================================

    @Transactional
    public ConviteResponseDTO atualizarAcompanhantes(
            Long conviteId, GerenciamentoAcompanhantesRequestDTO request) {
        validarAcessoConvite(conviteId);

        Convite convite = conviteRepository.findById(conviteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Convite não encontrado"));

        if (request == null || request.getAcompanhantes() == null) {
            throw new IllegalArgumentException(
                    "A lista de acompanhantes deve ser informada.");
        }

        List<AcompanhanteDTO> itens = request.getAcompanhantes();
        Integer limite = convite.getLimiteAcompanhantes();
        if (limite == null || limite < 0 || itens.size() > limite) {
            throw new IllegalArgumentException(
                    "Quantidade de acompanhantes acima do limite permitido.");
        }

        List<Acompanhante> existentes = acompanhanteRepository
                .findByConviteId(conviteId);
        Map<Long, Acompanhante> porId = new HashMap<>();
        for (Acompanhante acompanhante : existentes) {
            porId.put(acompanhante.getId(), acompanhante);
        }

        // Valida toda a lista antes de modificar qualquer entidade.
        Set<Long> idsInformados = new HashSet<>();
        for (AcompanhanteDTO item : itens) {
            if (item == null || item.getNome() == null
                    || item.getNome().isBlank()
                    || item.getNome().length() > 150) {
                throw new IllegalArgumentException(
                        "Todos os acompanhantes devem possuir um nome válido de até 150 caracteres.");
            }
            Long id = item.getId();
            if (id != null) {
                if (id <= 0 || !porId.containsKey(id)) {
                    throw new IllegalArgumentException(
                            "Acompanhante inválido para este convite.");
                }
                if (!idsInformados.add(id)) {
                    throw new IllegalArgumentException(
                            "Não é permitido repetir o ID de um acompanhante.");
                }
            }
        }

        // Remove somente os acompanhantes ausentes da lista final.
        List<Acompanhante> removidos = existentes.stream()
                .filter(a -> !idsInformados.contains(a.getId()))
                .toList();
        acompanhanteRepository.deleteAll(removidos);

        // Atualiza os existentes e cria somente os novos.
        List<Acompanhante> atualizados = new ArrayList<>();
        for (AcompanhanteDTO item : itens) {
            Acompanhante acompanhante;
            if (item.getId() == null) {
                acompanhante = new Acompanhante();
                acompanhante.setConvite(convite);
                acompanhante.setCreatedAt(LocalDateTime.now(FUSO_HORARIO));
            } else {
                acompanhante = porId.get(item.getId());
            }
            acompanhante.setNome(item.getNome().trim());
            atualizados.add(acompanhante);
        }
        acompanhanteRepository.saveAll(atualizados);
        acompanhanteRepository.flush();

        // Preserva token, status e data de confirmação.
        convite.setUpdatedAt(LocalDateTime.now(FUSO_HORARIO));
        return converterParaDTO(conviteRepository.save(convite));
    }

    private AcompanhanteDTO converterAcompanhanteParaDTO(
            Acompanhante acompanhante) {
        AcompanhanteDTO dto = new AcompanhanteDTO();
        dto.setId(acompanhante.getId());
        dto.setNome(acompanhante.getNome());
        return dto;
    }

    // =========================================================
    // VALIDAR LIMITE DE ACOMPANHANTES
    // =========================================================
    private void validarLimiteAcompanhantes(
            Convite convite, Integer novoLimite) {
        if (novoLimite == null || novoLimite < 0) {
            throw new IllegalArgumentException(
                    "O limite de acompanhantes deve ser maior ou igual a zero.");
        }
        int quantidadeCadastrada = acompanhanteRepository
                .findByConviteId(convite.getId()).size();
        if (novoLimite < quantidadeCadastrada) {
            throw new IllegalArgumentException(
                    "O limite não pode ser inferior à quantidade de acompanhantes cadastrados.");
        }
    }
    // =========================================================
    // VALIDAR DATA-LIMITE DO RSVP
    // =========================================================
    private void validarPrazoRsvp(Convite convite) {
        validarCasamentoAtivo(convite);
        LocalDate dataLimite =
                convite.getCasamento().getDataLimiteRsvp();
        if (dataLimite == null) {
            throw new IllegalStateException(
                    "A data-limite do RSVP não foi configurada para este casamento.");
        }
        LocalDate hoje = LocalDate.now(FUSO_HORARIO);
        if (hoje.isAfter(dataLimite)) {
            throw new IllegalStateException(
                    "O prazo para confirmação de presença e alterações foi encerrado.");
        }
    }
    // =========================================================
    // CONVERTER ENTIDADE PARA DTO
    // =========================================================
    private ConviteResponseDTO converterParaDTO(Convite convite) {
        ConviteResponseDTO dto = new ConviteResponseDTO();
        // Dados do convite
        dto.setId(convite.getId());
        dto.setCasamentoId(convite.getCasamento().getId());

        // Dados do casamento para o convite digital
        dto.setNomeNoivo(convite.getCasamento().getNomeNoivo());
        dto.setNomeNoiva(convite.getCasamento().getNomeNoiva());
        dto.setDataEvento(convite.getCasamento().getDataEvento());

        dto.setNomeConvidado(convite.getNomeConvidado());
        dto.setTelefone(convite.getTelefone());
        dto.setToken(convite.getToken());
        dto.setStatus(convite.getStatus());
        dto.setLimiteAcompanhantes(convite.getLimiteAcompanhantes());
        dto.setDataConfirmacao(convite.getDataConfirmacao());
        dto.setCreatedAt(convite.getCreatedAt());
        dto.setUpdatedAt(convite.getUpdatedAt());
        // Recupera os acompanhantes cadastrados
        List<String> nomesAcompanhantes = acompanhanteRepository
                .findByConviteId(convite.getId())
                .stream()
                .map(Acompanhante::getNome)
                .toList();
        dto.setAcompanhantes(nomesAcompanhantes);
        // Recupera a data-limite do casamento
        LocalDate dataLimite =
                convite.getCasamento().getDataLimiteRsvp();
        dto.setDataLimiteRsvp(dataLimite);
        // Verifica se o prazo está encerrado
        LocalDate hoje = LocalDate.now(FUSO_HORARIO);
        boolean prazoEncerrado =
                dataLimite == null || hoje.isAfter(dataLimite);
        dto.setPrazoRsvpEncerrado(prazoEncerrado);
        return dto;
    }
    // VALIDAR AUTORIZAÇÃO ADMINISTRATIVA
    private Authentication obterAutenticacao() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Usuário não autenticado.");
        }
        return auth;
    }
    private boolean possuiRole(Authentication auth, String role) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
    private boolean isMasterAdmin() {
        return possuiRole(obterAutenticacao(), "MASTER_ADMIN");
    }
    private void validarAcessoCasamento(Long casamentoId) {
        Authentication auth = obterAutenticacao();
        if (casamentoId == null || casamentoId <= 0) {
            throw new AccessDeniedException("Casamento inválido.");
        }
        if (possuiRole(auth, "MASTER_ADMIN")) return;
        if (!possuiRole(auth, "CASAMENTO_ADMIN")) {
            throw new AccessDeniedException("Perfil sem permissão.");
        }
        Usuario usuario = usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Usuário não encontrado."));
        if (usuario.getCasamento() == null
                || !casamentoId.equals(usuario.getCasamento().getId())) {
            throw new AccessDeniedException("Você não possui acesso a este casamento.");
        }
    }
    private void validarAcessoConvite(Long conviteId) {
        obterAutenticacao();
        if (conviteId == null || conviteId <= 0) {
            throw new AccessDeniedException("Convite inválido.");
        }
        Convite convite = conviteRepository.findById(conviteId)
                .orElseThrow(() -> new AccessDeniedException("Convite indisponível ou sem permissão."));
        validarAcessoCasamento(convite.getCasamento().getId());
    }
    // =========================================================
    // VALIDAR DISPONIBILIDADE DO CONVITE PUBLICO
    // =========================================================
    private Convite buscarConvitePublico(String token) {
        Convite convite = conviteRepository.findByToken(token)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Convite não encontrado"));
        validarCasamentoAtivo(convite);
        return convite;
    }

    private void validarCasamentoAtivo(Convite convite) {
        if (convite.getCasamento() == null
                || !Boolean.TRUE.equals(convite.getCasamento().getAtivo())) {
            throw new IllegalStateException(
                    "Este casamento está indisponível.");
        }
    }

    // FIM DO ARQUIVO
}
