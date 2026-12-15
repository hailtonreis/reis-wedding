package br.com.reis_wedding.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.reis_wedding.dto.AdministradorAtualizacaoDTO;
import br.com.reis_wedding.dto.AdministradorResponseDTO;
import br.com.reis_wedding.dto.AdministradorSenhaDTO;
import br.com.reis_wedding.dto.AdministradorStatusDTO;
import br.com.reis_wedding.service.AdministradorService;

@RestController
@RequestMapping("/casamentos/{casamentoId}/administradores")
@PreAuthorize("hasRole('MASTER_ADMIN')")
public class AdministradorController {

    private final AdministradorService administradorService;

    public AdministradorController(
            AdministradorService administradorService) {

        this.administradorService = administradorService;
    }

    // =========================================================
    // LISTAR ADMINISTRADORES DO CASAMENTO
    // =========================================================

    @GetMapping
    public ResponseEntity<List<AdministradorResponseDTO>> listar(
            @PathVariable Long casamentoId) {

        return ResponseEntity.ok(
                administradorService.listarAdministradores(
                        casamentoId));
    }

    // =========================================================
    // ATUALIZAR DADOS DO ADMINISTRADOR
    // =========================================================

    @PutMapping("/{usuarioId}")
    public ResponseEntity<AdministradorResponseDTO> atualizar(
            @PathVariable Long casamentoId,
            @PathVariable Long usuarioId,
            @Valid @RequestBody AdministradorAtualizacaoDTO request) {

        return ResponseEntity.ok(
                administradorService.atualizarAdministrador(
                        casamentoId,
                        usuarioId,
                        request));
    }

    // =========================================================
    // ATIVAR OU DESATIVAR ADMINISTRADOR
    // =========================================================

    @PatchMapping("/{usuarioId}/status")
    public ResponseEntity<AdministradorResponseDTO> atualizarStatus(
            @PathVariable Long casamentoId,
            @PathVariable Long usuarioId,
            @Valid @RequestBody AdministradorStatusDTO request) {

        return ResponseEntity.ok(
                administradorService.atualizarStatus(
                        casamentoId,
                        usuarioId,
                        request));
    }

    // =========================================================
    // REDEFINIR SENHA DO ADMINISTRADOR
    // =========================================================

    @PatchMapping("/{usuarioId}/senha")
    public ResponseEntity<Void> redefinirSenha(
            @PathVariable Long casamentoId,
            @PathVariable Long usuarioId,
            @Valid @RequestBody AdministradorSenhaDTO request) {

        administradorService.redefinirSenha(
                casamentoId,
                usuarioId,
                request);

        return ResponseEntity.noContent().build();
    }
}

// =============================================================
// FIM DO ARQUIVO
// ADMINISTRADORCONTROLLER.JAVA - REIS WEDDING
// =============================================================