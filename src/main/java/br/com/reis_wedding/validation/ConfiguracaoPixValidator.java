package br.com.reis_wedding.validation;

import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import br.com.reis_wedding.dto.ConfiguracaoPixRequestDTO;
import br.com.reis_wedding.enums.PixTipoChave;

@Component
public class ConfiguracaoPixValidator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile(
                "^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+"
                + "@[a-zA-Z0-9-]+"
                + "(\\.[a-zA-Z0-9-]+)+$"
            );

    private static final Pattern TELEFONE_PATTERN =
            Pattern.compile("^\\+[1-9][0-9]{1,14}$");

    private static final Pattern UUID_PATTERN =
            Pattern.compile(
                "^[0-9a-fA-F]{8}-"
                + "[0-9a-fA-F]{4}-"
                + "[0-9a-fA-F]{4}-"
                + "[0-9a-fA-F]{4}-"
                + "[0-9a-fA-F]{12}$"
            );

    // =========================================================
    // VALIDAR CONFIGURAÇÕES PIX
    // =========================================================

    public void validar(ConfiguracaoPixRequestDTO request) {

        if (request == null
                || request.pixHabilitado() == null) {

            throw new IllegalArgumentException(
                "Informe se o Pix está habilitado."
            );
        }

        // Ao desabilitar, os dados existentes serão preservados.

        if (!request.pixHabilitado()) {
            return;
        }

        if (request.pixTipoChave() == null) {

            throw new IllegalArgumentException(
                "Selecione o tipo de chave Pix."
            );
        }

        validarCampoObrigatorio(
            request.pixChave(),
            77,
            "Chave Pix"
        );

        validarCampoObrigatorio(
            request.pixNomeBeneficiario(),
            25,
            "Nome do beneficiário"
        );

        validarCampoObrigatorio(
            request.pixCidadeBeneficiario(),
            15,
            "Cidade do beneficiário"
        );

        normalizarChave(
            request.pixTipoChave(),
            request.pixChave()
        );
    }

    // =========================================================
    // NORMALIZAR E VALIDAR CHAVE PIX
    // =========================================================

    public String normalizarChave(
            PixTipoChave tipo,
            String chave) {

        if (tipo == null || chave == null || chave.isBlank()) {

            throw new IllegalArgumentException(
                "Informe uma chave Pix válida."
            );
        }

        String valor = chave.trim();

        return switch (tipo) {

            case CPF -> normalizarCpf(valor);

            case CNPJ -> normalizarCnpj(valor);

            case EMAIL -> normalizarEmail(valor);

            case TELEFONE -> normalizarTelefone(valor);

            case ALEATORIA -> normalizarChaveAleatoria(valor);
        };
    }

    // =========================================================
    // VALIDAR CPF
    // =========================================================

    private String normalizarCpf(String chave) {

        String cpf = chave.replaceAll("[.\\-]", "");

        if (!cpf.matches("[0-9]{11}")
                || cpf.matches("(\\d)\\1{10}")) {

            throw new IllegalArgumentException("CPF inválido.");
        }

        for (int posicao = 9; posicao <= 10; posicao++) {

            int soma = 0;

            for (int i = 0; i < posicao; i++) {

                soma += (cpf.charAt(i) - '0')
                        * (posicao + 1 - i);
            }

            int digito = (soma * 10) % 11;

            if (digito == 10) {
                digito = 0;
            }

            if (digito != cpf.charAt(posicao) - '0') {

                throw new IllegalArgumentException(
                    "CPF inválido."
                );
            }
        }

        return cpf;
    }

    // =========================================================
    // VALIDAR CNPJ NUMÉRICO OU ALFANUMÉRICO
    // =========================================================

    private String normalizarCnpj(String chave) {

        String cnpj = chave
                .replaceAll("[./\\-]", "")
                .toUpperCase(Locale.ROOT);

        if (!cnpj.matches("[A-Z0-9]{12}[0-9]{2}")
                || cnpj.matches("(\\d)\\1{13}")) {

            throw new IllegalArgumentException(
                "CNPJ inválido."
            );
        }

        int[] pesosPrimeiro = {
            5, 4, 3, 2, 9, 8,
            7, 6, 5, 4, 3, 2
        };

        int[] pesosSegundo = {
            6, 5, 4, 3, 2, 9, 8,
            7, 6, 5, 4, 3, 2
        };

        int primeiro = calcularDigitoCnpj(
            cnpj.substring(0, 12),
            pesosPrimeiro
        );

        int segundo = calcularDigitoCnpj(
            cnpj.substring(0, 12) + primeiro,
            pesosSegundo
        );

        if (primeiro != cnpj.charAt(12) - '0'
                || segundo != cnpj.charAt(13) - '0') {

            throw new IllegalArgumentException(
                "CNPJ inválido."
            );
        }

        return cnpj;
    }

    private int calcularDigitoCnpj(
            String base,
            int[] pesos) {

        int soma = 0;

        for (int i = 0; i < pesos.length; i++) {

            int valor = base.charAt(i) - '0';

            soma += valor * pesos[i];
        }

        int resto = soma % 11;

        return resto < 2 ? 0 : 11 - resto;
    }

    // =========================================================
    // VALIDAR E-MAIL
    // =========================================================

    private String normalizarEmail(String chave) {

        String email = chave.toLowerCase(Locale.ROOT);

        if (email.length() > 77
                || !EMAIL_PATTERN.matcher(email).matches()
                || email.contains("..")
                || email.startsWith(".")
                || email.contains(".@")) {

            throw new IllegalArgumentException(
                "E-mail inválido."
            );
        }

        return email;
    }

    // =========================================================
    // VALIDAR TELEFONE
    // =========================================================

    private String normalizarTelefone(String chave) {

        String telefone = chave.replaceAll("[\\s()\\-]", "");

        if (!TELEFONE_PATTERN.matcher(telefone).matches()) {

            throw new IllegalArgumentException(
                "Informe o telefone no formato internacional, "
                + "incluindo o código do país."
            );
        }

        return telefone;
    }

    // =========================================================
    // VALIDAR CHAVE ALEATÓRIA
    // =========================================================

    private String normalizarChaveAleatoria(String chave) {

        if (!UUID_PATTERN.matcher(chave).matches()) {

            throw new IllegalArgumentException(
                "Chave aleatória Pix inválida."
            );
        }

        return chave.toLowerCase(Locale.ROOT);
    }

    // =========================================================
    // VALIDAR CAMPO OBRIGATÓRIO
    // =========================================================

    private void validarCampoObrigatorio(
            String valor,
            int tamanhoMaximo,
            String campo) {

        if (valor == null || valor.isBlank()) {

            throw new IllegalArgumentException(
                campo + " é obrigatório."
            );
        }

        if (valor.trim().length() > tamanhoMaximo) {

            throw new IllegalArgumentException(
                campo + " não pode ultrapassar "
                + tamanhoMaximo + " caracteres."
            );
        }
    }
}

// =============================================================
// FIM DO ARQUIVO
// CONFIGURACAOPIXVALIDATOR.JAVA - REIS WEDDING
// =============================================================