package br.com.reis_wedding.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AtualizacaoCasamentoRequestDTO(

        @NotBlank(message = "O nome do noivo é obrigatório.")
        @Size(max = 100, message = "O nome do noivo não pode ultrapassar 100 caracteres.")
        String nomeNoivo,

        @NotBlank(message = "O nome da noiva é obrigatório.")
        @Size(max = 100, message = "O nome da noiva não pode ultrapassar 100 caracteres.")
        String nomeNoiva,

        @NotNull(message = "A data do casamento é obrigatória.")
        LocalDate dataEvento,

        @NotNull(message = "A data-limite do RSVP é obrigatória.")
        LocalDate dataLimiteRsvp

) {
}

// FIM DO ARQUIVO - ATUALIZACAOCASAMENTOREQUESTDTO.JAVA - REIS WEDDING