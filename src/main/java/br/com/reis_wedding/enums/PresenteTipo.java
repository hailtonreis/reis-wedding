package br.com.reis_wedding.enums;

import java.math.BigDecimal;

// =========================================================
// REIS WEDDING
// CATÁLOGO DE PRESENTES
// =========================================================

public enum PresenteTipo {

    JANTAR(
        "Jantar especial na lua de mel",
        new BigDecimal("250.00")
    ),

    CANTINHO(
        "Um cantinho para chamar de nosso",
        new BigDecimal("350.00")
    ),

    PASSEIO(
        "Um passeio para guardar na memória",
        new BigDecimal("500.00")
    ),

    LIVRE(
        "Presenteie com carinho",
        null
    );

    private final String titulo;
    private final BigDecimal valor;

    PresenteTipo(String titulo, BigDecimal valor) {
        this.titulo = titulo;
        this.valor = valor;
    }

    public String getTitulo() {
        return titulo;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public boolean isValorLivre() {
        return this == LIVRE;
    }
}

// =========================================================
// FIM DO ARQUIVO PRESENTETIPO.JAVA
// REIS WEDDING
// =========================================================