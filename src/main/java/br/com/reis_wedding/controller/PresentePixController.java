package br.com.reis_wedding.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.reis_wedding.dto.PresenteConvitePixRequestDTO;
import br.com.reis_wedding.dto.PresentePixRequestDTO;
import br.com.reis_wedding.dto.PresentePixResponseDTO;
import br.com.reis_wedding.service.PresentePixService;

import jakarta.validation.Valid;

// =========================================================
// REIS WEDDING
// CONTROLLER DE PRESENTES VIA PIX
// =========================================================

@RestController
@RequestMapping("/presentes")
public class PresentePixController {

    private final PresentePixService presentePixService;

    public PresentePixController(
            PresentePixService presentePixService) {

        this.presentePixService = presentePixService;
    }

    // =====================================================
    // GERAR PIX - PORTAL DEMONSTRATIVO
    // =====================================================

    @PostMapping("/demo/pix")
    public ResponseEntity<PresentePixResponseDTO> gerarPixDemo(
            @Valid @RequestBody PresentePixRequestDTO request) {

        PresentePixResponseDTO resposta =
                presentePixService.gerarPixDemo(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(resposta);
    }

    // =====================================================
    // GERAR PIX - CONVITE PERSONALIZADO
    // =====================================================

    @PostMapping("/convite/pix")
    public ResponseEntity<PresentePixResponseDTO> gerarPixConvite(
            @Valid @RequestBody PresenteConvitePixRequestDTO request) {

        PresentePixResponseDTO resposta =
                presentePixService.gerarPixConvite(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(resposta);
    }
}

// =========================================================
// FIM DO ARQUIVO PRESENTEPIXCONTROLLER.JAVA
// REIS WEDDING
// =========================================================