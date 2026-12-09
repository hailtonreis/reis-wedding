package br.com.reis_wedding.dto;

import java.math.BigDecimal;

import br.com.reis_wedding.enums.PresenteTipo;

// =========================================================
// REIS WEDDING
// DTO - RESPOSTA DO PAGAMENTO PIX
// =========================================================

public record PresentePixResponseDTO(

    Long casamentoId,

    boolean demonstracao,

    PresenteTipo presente,

    String titulo,

    BigDecimal valor,

    String nomeBeneficiario,

    String cidadeBeneficiario,

    String pixCopiaCola

) {
}

// =========================================================
// FIM DO ARQUIVO PRESENTEPIXRESPONSEDTO.JAVA
// =========================================================