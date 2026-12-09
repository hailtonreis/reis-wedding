package br.com.reis_wedding.pix;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;

import org.springframework.stereotype.Component;

// =========================================================
// REIS WEDDING
// GERADOR DE PIX ESTÁTICO - BR CODE
// =========================================================

@Component
public class PixBrCodeGenerator {

    private static final String GUI = "br.gov.bcb.pix";

    private static final BigDecimal VALOR_MINIMO =
            new BigDecimal("1.00");

    private static final BigDecimal VALOR_MAXIMO =
            new BigDecimal("9999999999.99");

    // =====================================================
    // GERAR PIX COPIA E COLA
    // =====================================================

    public String gerar(
            String chavePix,
            String nomeBeneficiario,
            String cidadeBeneficiario,
            BigDecimal valor) {

        String chave = validarChave(chavePix);

        String nome = normalizarTexto(
                nomeBeneficiario, 25, "Nome do beneficiário");

        String cidade = normalizarTexto(
                cidadeBeneficiario, 15, "Cidade do beneficiário");

        String valorFormatado = formatarValor(valor);

        // Informações da conta Pix
        String merchantAccountInformation =
                montarCampo("00", GUI)
                + montarCampo("01", chave);

        // Identificador de transação não especificado
        String additionalDataField =
                montarCampo("05", "***");

        String payload =
                montarCampo("00", "01")
                + montarCampo("26", merchantAccountInformation)
                + montarCampo("52", "0000")
                + montarCampo("53", "986")
                + montarCampo("54", valorFormatado)
                + montarCampo("58", "BR")
                + montarCampo("59", nome)
                + montarCampo("60", cidade)
                + montarCampo("62", additionalDataField)
                + "6304";

        return payload + calcularCrc16(payload);
    }

    // =====================================================
    // VALIDAR CHAVE PIX
    // =====================================================

    private String validarChave(String chavePix) {

        if (chavePix == null || chavePix.isBlank()) {
            throw new IllegalArgumentException(
                    "A chave Pix não foi configurada.");
        }

        String chave = chavePix.trim();

        if (chave.length() > 77
                || !chave.matches("[\\x21-\\x7E]+")) {

            throw new IllegalArgumentException(
                    "A chave Pix possui formato incompatível.");
        }

        return chave;
    }

    // =====================================================
    // NORMALIZAR NOME E CIDADE
    // =====================================================

    private String normalizarTexto(
            String texto,
            int tamanhoMaximo,
            String campo) {

        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(
                    campo + " não informado.");
        }

        String normalizado = Normalizer.normalize(
                texto.trim(), Normalizer.Form.NFD);

        normalizado = normalizado
                .replaceAll("\\p{M}+", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();

        if (normalizado.isBlank()
                || !normalizado.matches("[\\x20-\\x7E]+")) {

            throw new IllegalArgumentException(
                    campo + " possui caracteres incompatíveis.");
        }

        if (normalizado.length() > tamanhoMaximo) {
            throw new IllegalArgumentException(
                    campo + " ultrapassa o tamanho permitido.");
        }

        return normalizado;
    }

    // =====================================================
    // FORMATAR VALOR MONETÁRIO
    // =====================================================

    private String formatarValor(BigDecimal valor) {

        if (valor == null
                || valor.compareTo(VALOR_MINIMO) < 0
                || valor.compareTo(VALOR_MAXIMO) > 0) {

            throw new IllegalArgumentException(
                    "Valor do presente inválido.");
        }

        try {

            return valor
                    .setScale(2, RoundingMode.UNNECESSARY)
                    .toPlainString();

        } catch (ArithmeticException exception) {

            throw new IllegalArgumentException(
                    "Informe um valor com até duas casas decimais.");
        }
    }

    // =====================================================
    // MONTAR CAMPO TLV
    // ID + TAMANHO + VALOR
    // =====================================================

    private String montarCampo(String id, String valor) {

        int tamanho = valor
                .getBytes(StandardCharsets.UTF_8).length;

        if (tamanho > 99) {
            throw new IllegalArgumentException(
                    "Campo Pix excede o tamanho permitido: " + id);
        }

        return id
                + String.format(Locale.ROOT, "%02d", tamanho)
                + valor;
    }

    // =====================================================
    // CALCULAR CRC16-CCITT-FALSE
    // =====================================================

    private String calcularCrc16(String payload) {

        int crc = 0xFFFF;
        int polinomio = 0x1021;

        byte[] bytes =
                payload.getBytes(StandardCharsets.UTF_8);

        for (byte atual : bytes) {

            crc ^= (atual & 0xFF) << 8;

            for (int i = 0; i < 8; i++) {

                if ((crc & 0x8000) != 0) {
                    crc = (crc << 1) ^ polinomio;
                } else {
                    crc <<= 1;
                }

                crc &= 0xFFFF;
            }
        }

        return String.format(Locale.ROOT, "%04X", crc);
    }
}

// =========================================================
// FIM DO ARQUIVO PIXBRCODEGENERATOR.JAVA
// REIS WEDDING
// =========================================================