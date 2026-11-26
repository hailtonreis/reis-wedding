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

    public JwtService(
            @Value("${jwt.secret}") String segredo) {

        this.chaveSecreta = Keys.hmacShaKeyFor(
                segredo.getBytes(StandardCharsets.UTF_8)
        );
    }

    // Gera um JWT para o administrador autenticado
    public String gerarToken(String email) {

        Date agora = new Date();

        Date expiracao = new Date(
                agora.getTime() + EXPIRACAO
        );

        return Jwts.builder()
                .subject(email)
                .issuedAt(agora)
                .expiration(expiracao)
                .signWith(chaveSecreta)
                .compact();
    }

    // Extrai as informações do token após validar sua assinatura
    private Claims extrairClaims(String token) {

        return Jwts.parser()
                .verifyWith(chaveSecreta)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Extrai o e-mail do administrador
    public String extrairEmail(String token) {

        return extrairClaims(token).getSubject();
    }

    // Verifica assinatura, expiração e identificação do usuário
    public boolean validarToken(String token, String email) {

        try {

            Claims claims = extrairClaims(token);

            String emailToken = claims.getSubject();

            return email != null
                    && email.equals(emailToken)
                    && claims.getExpiration() != null
                    && claims.getExpiration().after(new Date());

        } catch (JwtException | IllegalArgumentException e) {

            return false;
        }
    }
}

// FIM DO ARQUIVO