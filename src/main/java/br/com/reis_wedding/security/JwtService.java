package br.com.reis_wedding.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final SecretKey chaveSecreta;

    // Validade do token: 2 horas
    private static final long EXPIRACAO = 1000L * 60 * 60 * 2;

    private static final String CLAIM_VERSAO = "ver";

    // =========================================================
    // CONSTRUTOR
    // =========================================================

    public JwtService(
            @Value("${jwt.secret}") String segredo) {

        this.chaveSecreta = Keys.hmacShaKeyFor(
                segredo.getBytes(StandardCharsets.UTF_8)
        );
    }

    // =========================================================
    // GERAR TOKEN JWT
    // =========================================================

    public String gerarToken(UsuarioPrincipal usuario) {

        if (usuario == null
                || usuario.getUsuarioId() == null
                || usuario.getUsuarioId() <= 0
                || usuario.getTokenVersion() == null
                || usuario.getTokenVersion() < 0
                || !usuario.isEnabled()) {

            throw new IllegalArgumentException(
                    "Usuário inválido para geração do token."
            );
        }

        Date agora = new Date();

        Date expiracao = new Date(
                agora.getTime() + EXPIRACAO
        );

        return Jwts.builder()
                .subject(usuario.getUsuarioId().toString())
                .claim(CLAIM_VERSAO, usuario.getTokenVersion())
                .issuedAt(agora)
                .expiration(expiracao)
                .signWith(chaveSecreta)
                .compact();
    }

    // =========================================================
    // EXTRAIR CLAIMS E VALIDAR ASSINATURA
    // =========================================================

    private Claims extrairClaims(String token) {

        return Jwts.parser()
                .verifyWith(chaveSecreta)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // =========================================================
    // EXTRAIR ID DO USUARIO
    // =========================================================

    public Long extrairUsuarioId(String token) {

        Claims claims = extrairClaims(token);

        Long usuarioId = Long.valueOf(claims.getSubject());

        if (usuarioId <= 0) {

            throw new IllegalArgumentException(
                    "Identificação inválida no token."
            );
        }

        return usuarioId;
    }

    // =========================================================
    // VALIDAR TOKEN JWT
    // =========================================================

    public boolean validarToken(
            String token,
            UsuarioPrincipal usuario) {

        if (usuario == null
                || usuario.getUsuarioId() == null
                || usuario.getTokenVersion() == null
                || !usuario.isEnabled()) {

            return false;
        }

        try {

            Claims claims = extrairClaims(token);

            Long usuarioIdToken =
                    Long.valueOf(claims.getSubject());

            Long versaoToken =
                    claims.get(CLAIM_VERSAO, Long.class);

            Date expiracao = claims.getExpiration();

            return usuarioIdToken > 0
                    && usuario.getUsuarioId().equals(usuarioIdToken)
                    && versaoToken != null
                    && versaoToken >= 0
                    && usuario.getTokenVersion().equals(versaoToken)
                    && expiracao != null
                    && expiracao.after(new Date());

        } catch (JwtException | IllegalArgumentException e) {

            return false;
        }
    }
}

// =============================================================
// FIM DO ARQUIVO JWTSERVICE.JAVA
// REIS WEDDING
// =============================================================