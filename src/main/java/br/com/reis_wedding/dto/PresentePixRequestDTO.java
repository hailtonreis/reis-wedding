package br.com.reis_wedding.dto;

import java.math.BigDecimal;

import br.com.reis_wedding.enums.PresenteTipo;
import jakarta.validation.constraints.NotNull;

// =========================================================
// REIS WEDDING
// DTO - SOLICITAÇÃO PIX DEMONSTRATIVO
// =========================================================

public record PresentePixRequestDTO(

    @NotNull(message = "Selecione um presente.")
    PresenteTipo presente,

    BigDecimal valorLivre

) {
}

// =========================================================
// FIM DO ARQUIVO PRESENTEPIXREQUESTDTO.JAVA
// =========================================================