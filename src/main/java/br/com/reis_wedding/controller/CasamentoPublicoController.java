package br.com.reis_wedding.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.reis_wedding.dto.CasamentoPublicoResponseDTO;
import br.com.reis_wedding.service.CasamentoService;

@RestController
@RequestMapping("/public/casamentos")
public class CasamentoPublicoController {

    private final CasamentoService casamentoService;

    public CasamentoPublicoController(
            CasamentoService casamentoService) {

        this.casamentoService = casamentoService;
    }

    // =====================================================
    // CONSULTAR CASAMENTO PELO SLUG
    // =====================================================

    @GetMapping("/{slug}")
    public ResponseEntity<CasamentoPublicoResponseDTO> consultar(
            @PathVariable String slug) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                    casamentoService.consultarCasamentoPublico(slug)
                );
    }
}

// FIM DO ARQUIVO