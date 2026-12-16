package br.com.reis_wedding.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.reis_wedding.dto.AdministradorCadastroDTO;
import br.com.reis_wedding.dto.AtualizacaoStatusCasamentoRequestDTO;
import br.com.reis_wedding.dto.CadastroCasamentoRequestDTO;
import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.service.CasamentoService;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.CacheControl;

@RestController
@RequestMapping("/casamentos")
public class CasamentoController {

    private final CasamentoService casamentoService;

    public CasamentoController(CasamentoService casamentoService) {
        this.casamentoService = casamentoService;
    }

    // =========================================================
    // CADASTRAR CASAMENTO - ENDPOINT EXISTENTE
    // =========================================================

    @PostMapping
    public ResponseEntity<Casamento> cadastrar(
            @RequestBody Casamento casamento) {

        Casamento casamentoSalvo =
                casamentoService.salvar(casamento);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(casamentoSalvo);
    }

    // =========================================================
    // CADASTRAR CASAMENTO COM ADMINISTRADORES
    // ACESSO RESTRITO AO MASTER_ADMIN
    // =========================================================

    @PostMapping("/com-administradores")
    @PreAuthorize("hasRole('MASTER_ADMIN')")
    public ResponseEntity<Casamento> cadastrarComAdministradores(
            @Valid @RequestBody CadastroCasamentoRequestDTO request) {

        Casamento casamentoSalvo =
                casamentoService.cadastrarComAdministradores(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(casamentoSalvo);
    }

    // =========================================================
    // CADASTRAR ADMINISTRADOR EM CASAMENTO EXISTENTE
    // ACESSO RESTRITO AO MASTER_ADMIN
    // NOVA IMPLEMENTAÇÃO
    // =========================================================

    @PostMapping("/{id}/administradores")
    @PreAuthorize("hasRole('MASTER_ADMIN')")
    public ResponseEntity<Map<String, Object>> cadastrarAdministrador(
            @PathVariable Long id,
            @Valid @RequestBody AdministradorCadastroDTO request) {

        Usuario usuario =
                casamentoService.cadastrarAdministrador(id, request);

        Map<String, Object> resposta = Map.of(
                "usuarioId", usuario.getId(),
                "nome", usuario.getNome(),
                "email", usuario.getEmail(),
                "role", usuario.getRole(),
                "casamentoId", id
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(resposta);
    }

    // =========================================================
    // LISTAR TODOS OS CASAMENTOS
    // =========================================================

    @GetMapping
    public ResponseEntity<List<Casamento>> listarTodos() {

        return ResponseEntity.ok(
                casamentoService.listarTodos()
        );
    }

    // =========================================================
    // BUSCAR CASAMENTO POR ID
    // =========================================================

    @GetMapping("/{id}")
    public ResponseEntity<Casamento> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                casamentoService.buscarPorId(id)
        );
    }

    // =========================================================
    // ATUALIZAR CASAMENTO
    // =========================================================

    @PutMapping("/{id}")
    public ResponseEntity<Casamento> atualizar(
            @PathVariable Long id,
            @RequestBody Casamento dados) {

        return ResponseEntity.ok(
                casamentoService.atualizar(id, dados)
        );
    }
    // =========================================================
    // ALTERAR STATUS DO CASAMENTO
    // =========================================================

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('MASTER_ADMIN')")
    public ResponseEntity<Casamento> atualizarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AtualizacaoStatusCasamentoRequestDTO request) {

        return ResponseEntity.ok(
                casamentoService.atualizarStatus(id, request));
    }

 // =========================================================
 // CONSULTAR DISPONIBILIDADE DO SLUG
 // =========================================================

 @GetMapping("/slug/disponibilidade")
 @PreAuthorize("hasRole('MASTER_ADMIN')")
 public ResponseEntity<Map<String, Object>> consultarDisponibilidadeSlug(
         @RequestParam("slug") String slug) {

     boolean disponivel =
             casamentoService.consultarDisponibilidadeSlug(slug);

     return ResponseEntity.ok()
             .cacheControl(CacheControl.noStore())
             .body(Map.of(
                     "slug", slug,
                     "disponivel", disponivel
             ));
 }

}

// FIM DO ARQUIVO - CASAMENTOCONTROLLER.JAVA - REIS WEDDING
