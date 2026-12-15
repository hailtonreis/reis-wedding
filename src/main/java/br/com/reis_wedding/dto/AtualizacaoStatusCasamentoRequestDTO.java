package br.com.reis_wedding.dto;

import jakarta.validation.constraints.NotNull;

public record AtualizacaoStatusCasamentoRequestDTO(
        @NotNull(message = "Informe o status do casamento.")
        Boolean ativo
) {
}

// FIM DO ARQUIVO - ATUALIZACAOSTATUSCASAMENTOREQUESTDTO.JAVA
