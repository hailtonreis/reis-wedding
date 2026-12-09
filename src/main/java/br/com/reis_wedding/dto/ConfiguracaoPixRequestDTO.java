package br.com.reis_wedding.dto;

import br.com.reis_wedding.enums.PixTipoChave;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConfiguracaoPixRequestDTO(

        @NotNull(message = "Informe se o Pix está habilitado.")
        Boolean pixHabilitado,

        PixTipoChave pixTipoChave,

        @Size(
            max = 77,
            message = "A chave Pix não pode ultrapassar 77 caracteres."
        )
        String pixChave,

        @Size(
            max = 25,
            message = "O nome do beneficiário não pode ultrapassar 25 caracteres."
        )
        String pixNomeBeneficiario,

        @Size(
            max = 15,
            message = "A cidade do beneficiário não pode ultrapassar 15 caracteres."
        )
        String pixCidadeBeneficiario

) {
}

// FIM DO ARQUIVO