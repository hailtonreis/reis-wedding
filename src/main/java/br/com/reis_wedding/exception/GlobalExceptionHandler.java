package br.com.reis_wedding.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // =========================================================
    // REGRAS DE NEGÓCIO - HTTP 400
    // =========================================================

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, String>> tratarRegraNegocio(
            RegraNegocioException exception) {

        Map<String, String> erro = Map.of(
                "mensagem", exception.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(erro);
    }

    // =========================================================
    // RECURSO NÃO ENCONTRADO - HTTP 404
    // =========================================================

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, String>> tratarRecursoNaoEncontrado(
            RecursoNaoEncontradoException exception) {

        Map<String, String> erro = Map.of(
                "mensagem", exception.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(erro);
    }

    // =========================================================
    // ARGUMENTOS INVÁLIDOS - HTTP 400
    // =========================================================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> tratarArgumentoInvalido(
            IllegalArgumentException exception) {

        Map<String, String> erro = Map.of(
                "mensagem", exception.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(erro);
    }

    // =========================================================
    // CONFLITOS DE ESTADO - HTTP 409
    // =========================================================

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> tratarEstadoInvalido(
            IllegalStateException exception) {

        Map<String, String> erro = Map.of(
                "mensagem", exception.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(erro);
    }

    // =========================================================
    // VALIDAÇÃO DOS DTOs - HTTP 400
    // NOVA IMPLEMENTAÇÃO
    // =========================================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> tratarValidacaoDTO(
            MethodArgumentNotValidException exception) {

        String mensagem = exception.getBindingResult()
                .getAllErrors()
                .stream()
                .map(erro -> erro.getDefaultMessage())
                .filter(texto -> texto != null && !texto.isBlank())
                .findFirst()
                .orElse("Os dados informados são inválidos.");

        Map<String, String> erro = Map.of(
                "mensagem", mensagem
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(erro);
    }

    // =========================================================
    // CORPO DA REQUISIÇÃO INVÁLIDO - HTTP 400
    // NOVA IMPLEMENTAÇÃO
    // =========================================================

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> tratarRequisicaoInvalida(
            HttpMessageNotReadableException exception) {

        Map<String, String> erro = Map.of(
                "mensagem",
                "O corpo da requisição está ausente ou contém dados inválidos."
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(erro);
    }

    // =========================================================
    // ACESSO NEGADO - HTTP 403
    // NOVA IMPLEMENTAÇÃO
    // =========================================================

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> tratarAcessoNegado(
            AccessDeniedException exception) {

        Map<String, String> erro = Map.of(
                "mensagem",
                "Você não possui permissão para realizar esta operação."
        );

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(erro);
    }
}

// =========================================================
// FIM DO ARQUIVO
// GLOBALEXCEPTIONHANDLER.JAVA - REIS WEDDING
// =========================================================