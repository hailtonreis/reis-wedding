package br.com.reis_wedding.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.repository.UsuarioRepository;
import br.com.reis_wedding.service.UsuarioCasamentoService;

@Configuration
@Profile("cadastro-teste")
public class CadastroUsuarioTeste {

    @Bean
    CommandLineRunner cadastrarAdministradorCasamento(
            UsuarioRepository usuarioRepository,
            UsuarioCasamentoService usuarioCasamentoService) {

        return args -> {

            // Dados do administrador de teste
            String nome = "Noivo Teste";
            String email = "noivo.teste@reiswedding.local";
            Long casamentoId = 1L;

            // Obtém a senha da variável de ambiente
            String senhaProvisoria = System.getenv(
                    "REIS_WEDDING_SENHA_TESTE"
            );

            // Valida a configuração da senha
            if (senhaProvisoria == null
                    || senhaProvisoria.isBlank()) {

                throw new IllegalStateException(
                        "Configure a variável REIS_WEDDING_SENHA_TESTE."
                );
            }

            // Verifica se o usuário já existe
            Usuario usuarioExistente = usuarioRepository
                    .findByEmail(email)
                    .orElse(null);

            if (usuarioExistente != null) {

                // Confirma se o usuário está vinculado
                // ao casamento correto
                boolean vinculado = usuarioCasamentoService
                        .usuarioPertenceAoCasamento(
                                usuarioExistente.getId(),
                                casamentoId
                        );

                if (!vinculado) {

                    throw new IllegalStateException(
                            "O usuário de teste já existe, "
                            + "mas não está vinculado ao casamento "
                            + casamentoId
                    );
                }

                System.out.println(
                        "Administrador de teste já cadastrado "
                        + "e vinculado ao casamento."
                );

                return;
            }

            // Cadastra o administrador e cria o vínculo
            // dentro de uma única transação
            usuarioCasamentoService
                    .cadastrarAdministradorDoCasamento(
                            nome,
                            email,
                            senhaProvisoria,
                            casamentoId
                    );

            System.out.println(
                    "Administrador do casamento cadastrado com sucesso!"
            );

            System.out.println(
                    "Casamento ID: " + casamentoId
            );

            System.out.println(
                    "E-mail: " + email
            );
        };
    }
}

// FIM DO ARQUIVO