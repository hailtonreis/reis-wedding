package br.com.reis_wedding.security;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UsuarioDetailsService usuarioDetailsService) {

        this.jwtService = jwtService;
        this.usuarioDetailsService = usuarioDetailsService;
    }

    // =========================================================
    // VALIDAR AUTENTICACAO JWT
    // =========================================================

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7);

        // =====================================================
        // VERIFICAR AUTENTICACAO EXISTENTE
        // =====================================================

        if (SecurityContextHolder.getContext()
                .getAuthentication() == null) {

            try {

                // Extrai o ID apos validar a assinatura do JWT.
                Long usuarioId =
                        jwtService.extrairUsuarioId(token);

                // Carrega a situacao atual do usuario no banco.
                UsuarioPrincipal usuario =
                        usuarioDetailsService
                                .carregarUsuarioPorId(usuarioId);

                // =============================================
                // VERIFICAR STATUS DO USUARIO
                // =============================================

                boolean usuarioHabilitado =
                        usuario.isEnabled()
                        && usuario.isAccountNonLocked()
                        && usuario.isAccountNonExpired()
                        && usuario.isCredentialsNonExpired();

                // =============================================
                // VALIDAR IDENTIDADE E VERSAO DO JWT
                // =============================================

                if (usuarioHabilitado
                        && jwtService.validarToken(token, usuario)) {

                    // Remove a senha do principal autenticado.
                    usuario.eraseCredentials();

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    usuario,
                                    null,
                                    usuario.getAuthorities()
                            );

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                }

            } catch (Exception e) {

                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    // =========================================================
    // FIM DO ARQUIVO JWTAUTHENTICATIONFILTER.JAVA
    // REIS WEDDING
    // =========================================================
}