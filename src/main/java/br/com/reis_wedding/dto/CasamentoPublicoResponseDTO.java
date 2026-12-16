package br.com.reis_wedding.dto;

import java.time.LocalDate;

public record CasamentoPublicoResponseDTO(

        Long casamentoId,
        String slug,
        String nomeNoivo,
        String nomeNoiva,
        LocalDate dataEvento

) {
}

// FIM DO ARQUIVO