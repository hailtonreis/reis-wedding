package br.com.reis_wedding.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdministradorSenhaDTO(

        @NotBlank
        @Size(min = 8, max = 72)
        String senha

) {
}

// FIM DO ARQUIVO