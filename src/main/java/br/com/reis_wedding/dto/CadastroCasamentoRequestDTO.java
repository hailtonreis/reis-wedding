package br.com.reis_wedding.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CadastroCasamentoRequestDTO(

        @NotBlank
        String nomeNoivo,

        @NotBlank
        String nomeNoiva,

        @NotBlank(message = "O slug é obrigatório.")
        @Size(
            max = 100,
            message = "O slug não pode ultrapassar 100 caracteres."
        )
        @Pattern(
            regexp = "^[a-z0-9]+(-[a-z0-9]+)*$",
            message = "Utilize apenas letras minúsculas, números e hífens no slug."
        )
        String slug,

        @NotNull
        LocalDate dataEvento,

        @NotNull
        LocalDate dataLimiteRsvp,

        @NotEmpty
        List<@Valid AdministradorCadastroDTO> administradores

) {
}

// FIM DO ARQUIVO