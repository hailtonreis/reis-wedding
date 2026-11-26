package br.com.reis_wedding.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.reis_wedding.dto.LoginRequest;
import br.com.reis_wedding.dto.LoginResponse;
import br.com.reis_wedding.security.JwtService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService) {

        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request) {

        try {

            // Autentica o administrador com e-mail e senha.
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getSenha()
                    )
            );

            // Gera o JWT somente após a autenticação.
            String token = jwtService.gerarToken(
                    request.getEmail()
            );

            // Retorna o token para o cliente.
            return ResponseEntity.ok(
                    new LoginResponse(token)
            );

        } catch (AuthenticationException e) {

            // Não revela se o e-mail ou a senha está incorreto.
            return ResponseEntity
                    .status(401)
                    .body("Credenciais inválidas.");
        }
    }
}

// FIM DO ARQUIVO