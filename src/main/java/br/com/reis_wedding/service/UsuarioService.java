package br.com.reis_wedding.service;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email);
    }

    @Transactional
    public Usuario cadastrarAdministrador(
            String nome,
            String email,
            String senha) {

        if (usuarioRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException(
                    "E-mail já cadastrado."
            );
        }

        Usuario usuario = new Usuario();

        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode(senha));
        usuario.setRole("ROLE_ADMIN");

        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public boolean validarCredenciais(String email, String senha) {

        return usuarioRepository.findByEmail(email)
                .map(usuario -> passwordEncoder.matches(
                        senha,
                        usuario.getSenha()
                ))
                .orElse(false);
    }
    

    // =========================================================
    // CADASTRAR ADMINISTRADOR MASTER
    // Uso exclusivo na inicialização controlada
    // =========================================================
    @Transactional
    public Usuario cadastrarMasterAdmin(
            String nome,
            String email,
            String senha) {

        if (nome == null || nome.isBlank()
                || email == null || email.isBlank()
                || senha == null || senha.length() < 8) {
            throw new IllegalArgumentException(
                    "Informe nome, e-mail e senha de pelo menos 8 caracteres."
            );
        }

        if (usuarioRepository.existsByEmailIgnoreCase(email.trim())) {
            throw new IllegalArgumentException(
                    "E-mail já cadastrado."
            );
        }

        Usuario usuario = new Usuario();
        usuario.setNome(nome.trim());
        usuario.setEmail(email.trim().toLowerCase(java.util.Locale.ROOT));
        usuario.setSenha(passwordEncoder.encode(senha));
        usuario.setRole("ROLE_MASTER_ADMIN");

        return usuarioRepository.save(usuario);
    }

    
    
}
