package br.com.reis_wedding.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.repository.UsuarioRepository;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    // =========================================================
    // CARREGAR USUARIO PARA AUTENTICACAO
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuário não encontrado."
                ));

        String role = usuario.getRole();

        if (role == null || role.isBlank()) {
            throw new IllegalStateException(
                    "Usuário sem perfil de acesso configurado."
            );
        }

        role = role.trim();

        if (!role.startsWith("ROLE_")) {
            role = "ROLE_" + role;
        }

        boolean habilitado = verificarAcesso(usuario, role);

        return User.builder()
                .username(usuario.getEmail())
                .password(usuario.getSenha())
                .authorities(role)
                .disabled(!habilitado)
                .build();
    }

    // =========================================================
    // VERIFICAR SITUACAO DO ACESSO ADMINISTRATIVO
    // =========================================================

    private boolean verificarAcesso(
            Usuario usuario,
            String role) {

        // MASTER_ADMIN possui acesso global.
        if ("ROLE_MASTER_ADMIN".equals(role)) {
            return true;
        }

        // CASAMENTO_ADMIN depende de um casamento ativo.
        if ("ROLE_CASAMENTO_ADMIN".equals(role)) {

            Casamento casamento = usuario.getCasamento();

            return casamento != null
                    && Boolean.TRUE.equals(casamento.getAtivo());
        }

        // Bloqueia perfis administrativos desconhecidos.
        return false;
    }

    // =========================================================
    // FIM DO ARQUIVO USUARIODETAILSSERVICE.JAVA
    // =========================================================
}