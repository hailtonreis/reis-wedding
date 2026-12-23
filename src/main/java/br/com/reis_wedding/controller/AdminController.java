
package br.com.reis_wedding.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.reis_wedding.dto.AtualizacaoCasamentoRequestDTO;
import br.com.reis_wedding.dto.ConfiguracaoPixRequestDTO;
import br.com.reis_wedding.dto.ConfiguracaoPixResponseDTO;
import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.repository.UsuarioRepository;
import br.com.reis_wedding.service.CasamentoService;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final UsuarioRepository usuarioRepository;
    private final CasamentoService casamentoService;

    public AdminController(
            UsuarioRepository usuarioRepository,
            CasamentoService casamentoService) {

        this.usuarioRepository = usuarioRepository;
        this.casamentoService = casamentoService;
    }

    // =========================================================
    // CONSULTAR ADMINISTRADOR AUTENTICADO
    // =========================================================

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public ResponseEntity<?> obterAdministrador(
            Authentication authentication) {

        String email = authentication.getName();

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElse(null);

        if (usuario == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> resposta = new LinkedHashMap<>();

        resposta.put("usuarioId", usuario.getId());
        resposta.put("nome", usuario.getNome());
        resposta.put("email", usuario.getEmail());
        resposta.put("role", usuario.getRole());

        // MASTER_ADMIN não precisa de casamento vinculado.

        if ("MASTER_ADMIN".equals(usuario.getRole())
                || "ROLE_MASTER_ADMIN".equals(usuario.getRole())) {

            return ResponseEntity.ok(resposta);
        }

        if (!isCasamentoAdmin(usuario)) {
            return ResponseEntity.status(403).build();
        }

        // CASAMENTO_ADMIN precisa de vínculo direto.

        Casamento casamento = usuario.getCasamento();

        if (casamento == null) {
            return ResponseEntity.notFound().build();
        }

        resposta.put("casamentoId", casamento.getId());

        return ResponseEntity.ok(resposta);
    }

    // =========================================================
    // CONSULTAR CASAMENTO DO ADMINISTRADOR
    // IDENTIFICAÇÃO PERSONALIZADA DO PAINEL ADMINISTRATIVO
    // =========================================================

    @GetMapping("/casamento")
    @Transactional(readOnly = true)
    public ResponseEntity<?> obterCasamento(
            Authentication authentication) {

        String email = authentication.getName();

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElse(null);

        if (usuario == null) {
            return ResponseEntity.notFound().build();
        }

        if (!isCasamentoAdmin(usuario)) {
            return ResponseEntity.status(403).build();
        }

        Casamento casamento = usuario.getCasamento();

        if (casamento == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> resposta = new LinkedHashMap<>();

        resposta.put("casamentoId", casamento.getId());
        resposta.put("nomeNoivo", casamento.getNomeNoivo());
        resposta.put("nomeNoiva", casamento.getNomeNoiva());
        resposta.put("dataEvento", casamento.getDataEvento());
        resposta.put("dataLimiteRsvp", casamento.getDataLimiteRsvp());
        resposta.put("ativo", casamento.getAtivo());

        // Identifica o administrador autenticado no painel.

        resposta.put("nomeAdministrador", usuario.getNome());

        return ResponseEntity.ok(resposta);
    }

    // =========================================================
    // CONSULTAR CONFIGURAÇÕES DO PRÓPRIO CASAMENTO
    // ACESSO RESTRITO AO CASAMENTO_ADMIN
    // =========================================================

    @GetMapping("/casamento/configuracoes")
    @PreAuthorize("hasRole('CASAMENTO_ADMIN')")
    public ResponseEntity<Map<String, Object>>
            consultarConfiguracoesCasamento() {

        Casamento casamento =
                casamentoService.consultarMeuCasamento();

        return ResponseEntity.ok(
                montarRespostaConfiguracoes(casamento)
        );
    }

    // =========================================================
    // ATUALIZAR CONFIGURAÇÕES DO PRÓPRIO CASAMENTO
    // ACESSO RESTRITO AO CASAMENTO_ADMIN
    // =========================================================

    @PutMapping("/casamento/configuracoes")
    @PreAuthorize("hasRole('CASAMENTO_ADMIN')")
    public ResponseEntity<Map<String, Object>>
            atualizarConfiguracoesCasamento(
                    @Valid @RequestBody
                    AtualizacaoCasamentoRequestDTO request) {

        // Transfere exclusivamente os campos permitidos.

        Casamento dados = new Casamento();

        dados.setNomeNoivo(request.nomeNoivo());
        dados.setNomeNoiva(request.nomeNoiva());
        dados.setDataEvento(request.dataEvento());
        dados.setDataLimiteRsvp(request.dataLimiteRsvp());

        // O serviço identifica o casamento pelo
        // administrador autenticado.

        Casamento casamentoAtualizado =
                casamentoService.atualizarMeuCasamento(dados);

        return ResponseEntity.ok(
                montarRespostaConfiguracoes(casamentoAtualizado)
        );
    }

    // =========================================================
    // CONSULTAR CONFIGURAÇÕES PIX DO PRÓPRIO CASAMENTO
    // NOVA IMPLEMENTAÇÃO
    // ACESSO RESTRITO AO CASAMENTO_ADMIN
    // =========================================================

    @GetMapping("/casamento/configuracoes/pix")
    @PreAuthorize("hasRole('CASAMENTO_ADMIN')")
    public ResponseEntity<ConfiguracaoPixResponseDTO>
            consultarConfiguracoesPix() {

        ConfiguracaoPixResponseDTO resposta =
                casamentoService.consultarConfiguracaoPix();

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(resposta);
    }

    // =========================================================
    // ATUALIZAR CONFIGURAÇÕES PIX DO PRÓPRIO CASAMENTO
    // NOVA IMPLEMENTAÇÃO
    // ACESSO RESTRITO AO CASAMENTO_ADMIN
    // =========================================================

    @PutMapping("/casamento/configuracoes/pix")
    @PreAuthorize("hasRole('CASAMENTO_ADMIN')")
    public ResponseEntity<ConfiguracaoPixResponseDTO>
            atualizarConfiguracoesPix(
                    @Valid @RequestBody
                    ConfiguracaoPixRequestDTO request) {

        // O casamento é identificado exclusivamente pelo
        // administrador autenticado no CasamentoService.

        ConfiguracaoPixResponseDTO resposta =
                casamentoService.atualizarConfiguracaoPix(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(resposta);
    }

    // =========================================================
    // MONTAR RESPOSTA DAS CONFIGURAÇÕES DO CASAMENTO
    // =========================================================

    private Map<String, Object> montarRespostaConfiguracoes(
            Casamento casamento) {

        Map<String, Object> resposta = new LinkedHashMap<>();

        resposta.put("casamentoId", casamento.getId());
        resposta.put("nomeNoivo", casamento.getNomeNoivo());
        resposta.put("nomeNoiva", casamento.getNomeNoiva());
        resposta.put("dataEvento", casamento.getDataEvento());
        resposta.put("dataLimiteRsvp", casamento.getDataLimiteRsvp());

        return resposta;
    }

    // =========================================================
    // VALIDAR PERFIL DO ADMINISTRADOR DO CASAMENTO
    // =========================================================

    private boolean isCasamentoAdmin(Usuario usuario) {

        return "CASAMENTO_ADMIN".equals(usuario.getRole())
                || "ROLE_CASAMENTO_ADMIN".equals(usuario.getRole());
    }
}

// =========================================================
// FIM DO ARQUIVO
// ADMINCONTROLLER.JAVA - REIS WEDDING
// =========================================================
