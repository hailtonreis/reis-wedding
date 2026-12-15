package br.com.reis_wedding.dto;

import jakarta.validation.constraints.NotNull;

public record AdministradorStatusDTO(

        @NotNull
        Boolean ativo

) {
}

// FIM DO ARQUIVO