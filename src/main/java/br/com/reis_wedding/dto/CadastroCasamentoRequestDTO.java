
package br.com.reis_wedding.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record CadastroCasamentoRequestDTO(

        @NotBlank
        String nomeNoivo,

        @NotBlank
        String nomeNoiva,

        @NotNull
        LocalDate dataEvento,

        @NotNull
        LocalDate dataLimiteRsvp,

        @NotEmpty
        List<@Valid AdministradorCadastroDTO> administradores

) {
    // FIM DO ARQUIVO
}
