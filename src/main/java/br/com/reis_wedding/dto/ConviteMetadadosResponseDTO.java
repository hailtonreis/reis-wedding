package br.com.reis_wedding.dto;

import java.time.LocalDate;

public class ConviteMetadadosResponseDTO {

    private Long casamentoId;

    private String nomeNoivo;

    private String nomeNoiva;

    private LocalDate dataEvento;

    // =========================================================
    // CONSTRUTOR
    // =========================================================

    public ConviteMetadadosResponseDTO(
            Long casamentoId,
            String nomeNoivo,
            String nomeNoiva,
            LocalDate dataEvento) {

        this.casamentoId = casamentoId;
        this.nomeNoivo = nomeNoivo;
        this.nomeNoiva = nomeNoiva;
        this.dataEvento = dataEvento;
    }

    // =========================================================
    // IDENTIFICADOR DO CASAMENTO
    // =========================================================

    public Long getCasamentoId() {
        return casamentoId;
    }

    // =========================================================
    // NOME DO NOIVO
    // =========================================================

    public String getNomeNoivo() {
        return nomeNoivo;
    }

    // =========================================================
    // NOME DA NOIVA
    // =========================================================

    public String getNomeNoiva() {
        return nomeNoiva;
    }

    // =========================================================
    // DATA DO CASAMENTO
    // =========================================================

    public LocalDate getDataEvento() {
        return dataEvento;
    }

    // =========================================================
    // FIM DO ARQUIVO CONVITEMETADADOSRESPONSEDTO.JAVA
    // =========================================================

}