package br.com.reis_wedding.dto;

public record AdministradorResponseDTO(

        Long usuarioId,

        String nome,

        String email,

        String role,

        Long casamentoId,

        Boolean ativo

) {
}

// FIM DO ARQUIVO