package br.com.reis_wedding.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.reis_wedding.dto.LoginRequest;
import br.com.reis_wedding.dto.LoginResponse;
import br.com.reis_wedding.security.JwtService;
import br.com.reis_wedding.security.UsuarioPrincipal;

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

    // =========================================================
    // AUTENTICAR ADMINISTRADOR
    // =========================================================

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request) {

        try {

            // Autentica o administrador com e-mail e senha.
            Authentication authentication =
                    authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(
                                    request.getEmail(),
                                    request.getSenha()
                            )
                    );

            // =================================================
            // IDENTIFICAR PERFIL ADMINISTRATIVO
            // =================================================

            String role;

            if (possuiPerfil(authentication, "MASTER_ADMIN")) {

                role = "MASTER_ADMIN";

            } else if (possuiPerfil(
                    authentication, "CASAMENTO_ADMIN")) {

                role = "CASAMENTO_ADMIN";

            } else {

                return ResponseEntity
                        .status(403)
                        .body("Perfil administrativo não autorizado.");
            }

            // =================================================
            // OBTER USUARIO PRINCIPAL AUTENTICADO
            // =================================================

            if (!(authentication.getPrincipal()
                    instanceof UsuarioPrincipal usuario)) {

                return ResponseEntity
                        .status(401)
                        .body("Não foi possível autenticar o usuário.");
            }

            // =================================================
            // GERAR TOKEN JWT COM ID E VERSAO
            // =================================================

            String token = jwtService.gerarToken(usuario);

            // Retorna o token e o perfil autenticado.
            return ResponseEntity.ok(
                    new LoginResponse(token, role)
            );

        } catch (AuthenticationException e) {

            // Não revela se o e-mail ou a senha está incorreto.
            return ResponseEntity
                    .status(401)
                    .body("Credenciais inválidas.");
        }
    }

    // =========================================================
    // VERIFICAR PERFIL DO ADMINISTRADOR
    // =========================================================

    private boolean possuiPerfil(
            Authentication authentication,
            String perfil) {

        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority ->
                        perfil.equals(authority)
                        || ("ROLE_" + perfil).equals(authority)
                );
    }
}

// =============================================================
// FIM DO ARQUIVO AUTHCONTROLLER.JAVA
// REIS WEDDING
// =============================================================