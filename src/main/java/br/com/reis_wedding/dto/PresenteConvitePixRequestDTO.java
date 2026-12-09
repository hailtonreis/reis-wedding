package br.com.reis_wedding.dto;

import java.math.BigDecimal;

import br.com.reis_wedding.enums.PresenteTipo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// =========================================================
// REIS WEDDING
// DTO - SOLICITAÇÃO PIX POR CONVITE
// =========================================================

public record PresenteConvitePixRequestDTO(

    @NotBlank(message = "Informe o token do convite.")
    @Size(max = 100, message = "Token do convite inválido.")
    String token,

    @NotNull(message = "Selecione um presente.")
    PresenteTipo presente,

    BigDecimal valorLivre

) {
}

// =========================================================
// FIM DO ARQUIVO PRESENTECONVITEPIXREQUESTDTO.JAVA
// =========================================================