package br.com.reis_wedding.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.repository.UsuarioRepository;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final UsuarioRepository usuarioRepository;

    public AdminController(
            UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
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

        return ResponseEntity.ok(resposta);
    }

    // =========================================================
    // VALIDAR PERFIL DO ADMINISTRADOR DO CASAMENTO
    // =========================================================

    private boolean isCasamentoAdmin(Usuario usuario) {

        return "CASAMENTO_ADMIN".equals(usuario.getRole())
                || "ROLE_CASAMENTO_ADMIN".equals(usuario.getRole());
    }

    // =========================================================
    // FIM DO ARQUIVO
    // ADMINCONTROLLER.JAVA - REIS WEDDING
    // =========================================================
}