package br.com.reis_wedding.dto;

import br.com.reis_wedding.enums.PixTipoChave;

public record ConfiguracaoPixResponseDTO(

        Long casamentoId,

        Boolean pixHabilitado,

        PixTipoChave pixTipoChave,

        String pixChave,

        String pixNomeBeneficiario,

        String pixCidadeBeneficiario

) {
}

// FIM DO ARQUIVO