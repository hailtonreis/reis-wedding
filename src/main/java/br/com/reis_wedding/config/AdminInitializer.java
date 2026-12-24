
package br.com.reis_wedding.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import br.com.reis_wedding.repository.UsuarioRepository;
import br.com.reis_wedding.service.UsuarioService;

@Component
@Profile({"dev", "bootstrap-admin"})
public class AdminInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;

    @Value("${app.admin.inicializar:false}")
    private boolean inicializar;

    @Value("${app.admin.nome:}")
    private String nome;

    @Value("${app.admin.email:}")
    private String email;

    @Value("${app.admin.senha:}")
    private String senha;

    public AdminInitializer(
            UsuarioRepository usuarioRepository,
            UsuarioService usuarioService) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
    }

    @Override
    public void run(String... args) {

        // Executa somente quando habilitado.
        if (!inicializar) {
            return;
        }

        // Impede nova inicialização se já existir um MASTER_ADMIN.
        boolean masterExiste = usuarioRepository.findAll()
                .stream()
                .anyMatch(usuario ->
                        "MASTER_ADMIN".equals(usuario.getRole())
                        || "ROLE_MASTER_ADMIN".equals(usuario.getRole())
                );

        if (masterExiste) {
            System.out.println(
                    "MASTER_ADMIN já cadastrado. Inicialização ignorada."
            );
            return;
        }

        // Valida os dados obrigatórios.
        if (nome == null || nome.isBlank()
                || email == null || email.isBlank()
                || senha == null || senha.length() < 8) {
            throw new IllegalStateException(
                    "Configure nome, e-mail e senha "
                    + "com pelo menos 8 caracteres."
            );
        }

        // Impede reutilizar e-mail existente.
        if (usuarioRepository.existsByEmailIgnoreCase(email.trim())) {
            throw new IllegalStateException(
                    "E-mail do administrador inicial já cadastrado."
            );
        }

        // Cria o primeiro MASTER_ADMIN com BCrypt.
        usuarioService.cadastrarMasterAdmin(
                nome,
                email,
                senha
        );

        System.out.println(
                "MASTER_ADMIN inicial cadastrado com sucesso."
        );
    }

    // FIM DO ARQUIVO
}
