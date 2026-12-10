package br.com.reis_wedding.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.reis_wedding.dto.PresentePixRequestDTO;
import br.com.reis_wedding.dto.PresenteConvitePixRequestDTO;
import br.com.reis_wedding.dto.PresentePixResponseDTO;
import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Convite;
import br.com.reis_wedding.enums.PresenteTipo;
import br.com.reis_wedding.exception.RecursoNaoEncontradoException;
import br.com.reis_wedding.pix.PixBrCodeGenerator;
import br.com.reis_wedding.repository.CasamentoRepository;
import br.com.reis_wedding.repository.ConviteRepository;

// =========================================================
// REIS WEDDING
// SERVIÇO DE PRESENTES VIA PIX
// =========================================================

@Service
public class PresentePixService {

    private static final BigDecimal VALOR_MINIMO =
            new BigDecimal("1.00");

    private static final BigDecimal VALOR_MAXIMO =
            new BigDecimal("100000.00");

    private final CasamentoRepository casamentoRepository;
    private final ConviteRepository conviteRepository;
    private final PixBrCodeGenerator pixBrCodeGenerator;

    private final Long casamentoDemoId;

    private final boolean pixDemoHabilitado;

    public PresentePixService(
            CasamentoRepository casamentoRepository,
            ConviteRepository conviteRepository,
            PixBrCodeGenerator pixBrCodeGenerator,
            @Value("${app.wedding.demo.casamento-id:1}")
            Long casamentoDemoId,
            @Value("${app.wedding.demo.pix-habilitado:false}")
            boolean pixDemoHabilitado) {

        this.casamentoRepository = casamentoRepository;
        this.conviteRepository = conviteRepository;
        this.pixBrCodeGenerator = pixBrCodeGenerator;
        this.casamentoDemoId = casamentoDemoId;
        this.pixDemoHabilitado = pixDemoHabilitado;
    }

    // =====================================================
    // GERAR PIX - PORTAL DEMONSTRATIVO
    // =====================================================

    @Transactional(readOnly = true)
    public PresentePixResponseDTO gerarPixDemo(
            PresentePixRequestDTO request) {

        if (!pixDemoHabilitado) {

            throw new IllegalStateException(
                    "O Pix demonstrativo está indisponível.");
        }

        if (request == null) {

            throw new IllegalArgumentException(
                    "Informe os dados do presente.");
        }

        Casamento casamento = casamentoRepository
                .findById(casamentoDemoId)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Casamento demonstrativo não encontrado."));

        return gerarPix(
                casamento,
                request.presente(),
                request.valorLivre(),
                true);
    }

    // =====================================================
    // GERAR PIX - CONVITE PERSONALIZADO
    // =====================================================

    @Transactional(readOnly = true)
    public PresentePixResponseDTO gerarPixConvite(
            PresenteConvitePixRequestDTO request) {

        if (request == null
                || request.token() == null
                || request.token().isBlank()
                || request.token().length() > 100) {

            throw new IllegalArgumentException(
                    "Informe um token de convite válido.");
        }

        Convite convite = conviteRepository
                .findByToken(request.token().trim())
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Convite não encontrado."));

        return gerarPix(
                convite.getCasamento(),
                request.presente(),
                request.valorLivre(),
                false);
    }

    // =====================================================
    // GERAR PIX DO CASAMENTO IDENTIFICADO
    // =====================================================

    private PresentePixResponseDTO gerarPix(
            Casamento casamento,
            PresenteTipo presente,
            BigDecimal valorLivre,
            boolean demonstracao) {

        validarCasamento(casamento);

        BigDecimal valor =
                determinarValor(presente, valorLivre);

        String pixCopiaCola = pixBrCodeGenerator.gerar(
                casamento.getPixChave(),
                casamento.getPixNomeBeneficiario(),
                casamento.getPixCidadeBeneficiario(),
                valor);

        return new PresentePixResponseDTO(
                casamento.getId(),
                demonstracao,
                presente,
                presente.getTitulo(),
                valor,
                casamento.getPixNomeBeneficiario(),
                casamento.getPixCidadeBeneficiario(),
                pixCopiaCola);
    }

    // =====================================================
    // VALIDAR CASAMENTO E CONFIGURAÇÃO PIX
    // =====================================================

    private void validarCasamento(Casamento casamento) {

        if (casamento == null
                || !Boolean.TRUE.equals(casamento.getAtivo())) {

            throw new IllegalStateException(
                    "Este casamento está indisponível.");
        }

        if (!Boolean.TRUE.equals(casamento.getPixHabilitado())) {

            throw new IllegalStateException(
                    "O recebimento de presentes via Pix "
                    + "está indisponível neste momento.");
        }

        if (casamento.getPixTipoChave() == null
                || textoVazio(casamento.getPixChave())
                || textoVazio(casamento.getPixNomeBeneficiario())
                || textoVazio(casamento.getPixCidadeBeneficiario())) {

            throw new IllegalStateException(
                    "A configuração Pix deste casamento "
                    + "está incompleta.");
        }
    }

    // =====================================================
    // DETERMINAR VALOR DO PRESENTE
    // =====================================================

    private BigDecimal determinarValor(
            PresenteTipo presente,
            BigDecimal valorLivre) {

        if (presente == null) {

            throw new IllegalArgumentException(
                    "Selecione um presente.");
        }

        // O valor fixo é determinado exclusivamente
        // pelo catálogo do backend.

        if (!presente.isValorLivre()) {

            return presente.getValor();
        }

        if (valorLivre == null
                || valorLivre.compareTo(VALOR_MINIMO) < 0) {

            throw new IllegalArgumentException(
                    "Informe um valor de pelo menos R$ 1,00.");
        }

        if (valorLivre.compareTo(VALOR_MAXIMO) > 0) {

            throw new IllegalArgumentException(
                    "O valor máximo permitido para o presente "
                    + "é de R$ 100.000,00.");
        }

        try {

            return valorLivre.setScale(
                    2, RoundingMode.UNNECESSARY);

        } catch (ArithmeticException exception) {

            throw new IllegalArgumentException(
                    "Informe um valor com até duas casas decimais.");
        }
    }

    // =====================================================
    // VERIFICAR TEXTO VAZIO
    // =====================================================

    private boolean textoVazio(String texto) {

        return texto == null || texto.isBlank();
    }
}

// =========================================================
// FIM DO ARQUIVO PRESENTEPIXSERVICE.JAVA
// REIS WEDDING
// =========================================================