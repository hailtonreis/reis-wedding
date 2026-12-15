package br.com.reis_wedding.security;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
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
    // CARREGAR USUARIO PELO EMAIL PARA AUTENTICACAO
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuário não encontrado."
                ));

        return montarUsuarioPrincipal(usuario);
    }

    // =========================================================
    // CARREGAR USUARIO PELO ID PARA VALIDACAO JWT
    // =========================================================

    @Transactional(readOnly = true)
    public UsuarioPrincipal carregarUsuarioPorId(Long usuarioId)
            throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuário não encontrado."
                ));

        return montarUsuarioPrincipal(usuario);
    }

    // =========================================================
    // MONTAR USUARIO PRINCIPAL
    // =========================================================

    private UsuarioPrincipal montarUsuarioPrincipal(Usuario usuario) {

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

        return new UsuarioPrincipal(
                usuario.getId(),
                usuario.getTokenVersion(),
                usuario.getEmail(),
                usuario.getSenha(),
                habilitado,
                List.of(new SimpleGrantedAuthority(role))
        );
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

        // CASAMENTO_ADMIN depende do seu status individual
        // e da situacao do casamento vinculado.
        if ("ROLE_CASAMENTO_ADMIN".equals(role)) {

            if (!Boolean.TRUE.equals(usuario.getAtivo())) {
                return false;
            }

            Casamento casamento = usuario.getCasamento();

            return casamento != null
                    && Boolean.TRUE.equals(casamento.getAtivo());
        }

        // Bloqueia perfis administrativos desconhecidos.
        return false;
    }

    // =========================================================
    // FIM DO ARQUIVO USUARIODETAILSSERVICE.JAVA
    // REIS WEDDING
    // =========================================================
}