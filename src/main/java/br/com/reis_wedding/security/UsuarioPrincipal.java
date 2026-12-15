package br.com.reis_wedding.security;

import java.util.Collection;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

public class UsuarioPrincipal extends User {

    private static final long serialVersionUID = 1L;

    // =========================================================
    // IDENTIFICACAO E VERSIONAMENTO JWT
    // =========================================================

    private final Long usuarioId;

    private final Long tokenVersion;

    // =========================================================
    // CONSTRUTOR
    // =========================================================

    public UsuarioPrincipal(
            Long usuarioId,
            Long tokenVersion,
            String email,
            String senha,
            boolean habilitado,
            Collection<? extends GrantedAuthority> authorities) {

        super(
                email,
                senha,
                habilitado,
                true,
                true,
                true,
                authorities
        );

        this.usuarioId = usuarioId;
        this.tokenVersion = tokenVersion;
    }

    // =========================================================
    // GETTERS
    // =========================================================

    public Long getUsuarioId() {
        return usuarioId;
    }

    public Long getTokenVersion() {
        return tokenVersion;
    }
}

// =============================================================
// FIM DO ARQUIVO USUARIOPRINCIPAL.JAVA
// REIS WEDDING
// =============================================================