package br.com.reis_wedding.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.entity.UsuarioCasamento;

import br.com.reis_wedding.repository.CasamentoRepository;
import br.com.reis_wedding.repository.UsuarioRepository;
import br.com.reis_wedding.repository.UsuarioCasamentoRepository;

@Service
public class UsuarioCasamentoService {

    private final UsuarioCasamentoRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final CasamentoRepository casamentoRepository;
    private final PasswordEncoder passwordEncoder;

    // Construtor
    public UsuarioCasamentoService(
            UsuarioCasamentoRepository repository,
            UsuarioRepository usuarioRepository,
            CasamentoRepository casamentoRepository,
            PasswordEncoder passwordEncoder) {

        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
        this.casamentoRepository = casamentoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Busca os casamentos vinculados a um usuário
    @Transactional(readOnly = true)
    public List<UsuarioCasamento> buscarPorUsuario(Long usuarioId) {

        return repository.findByUsuarioId(usuarioId);
    }

    // Busca os usuários vinculados a um casamento
    @Transactional(readOnly = true)
    public List<UsuarioCasamento> buscarPorCasamento(Long casamentoId) {

        return repository.findByCasamentoId(casamentoId);
    }

    // Verifica se o usuário pertence ao casamento
    @Transactional(readOnly = true)
    public boolean usuarioPertenceAoCasamento(
            Long usuarioId,
            Long casamentoId) {

        return repository.existsByUsuarioIdAndCasamentoId(
                usuarioId,
                casamentoId
        );
    }

    // Vincula um usuário existente a um casamento
    @Transactional
    public UsuarioCasamento vincularUsuarioAoCasamento(
            Long usuarioId,
            Long casamentoId) {

        if (usuarioId == null || casamentoId == null) {
            throw new IllegalArgumentException(
                    "Usuário e casamento devem ser informados."
            );
        }

        // Verifica se o usuário existe
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Usuário não encontrado."
                        )
                );

        // Verifica se o casamento existe
        Casamento casamento = casamentoRepository.findById(casamentoId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Casamento não encontrado."
                        )
                );

        // Impede vínculo duplicado
        if (repository.existsByUsuarioIdAndCasamentoId(
                usuarioId,
                casamentoId)) {

            throw new IllegalStateException(
                    "Este usuário já está vinculado ao casamento."
            );
        }

        // Regra inicial: um administrador por casamento
        if (!repository.findByCasamentoId(casamentoId).isEmpty()) {

            throw new IllegalStateException(
                    "Este casamento já possui um administrador."
            );
        }

        // Cria o vínculo
        UsuarioCasamento vinculo = new UsuarioCasamento();

        vinculo.setUsuario(usuario);
        vinculo.setCasamento(casamento);

        return repository.save(vinculo);
    }

    // Cadastra o administrador e cria seu vínculo
    // dentro de uma única transação
    @Transactional
    public UsuarioCasamento cadastrarAdministradorDoCasamento(
            String nome,
            String email,
            String senhaProvisoria,
            Long casamentoId) {

        // Valida os dados obrigatórios
        if (nome == null || nome.isBlank()
                || email == null || email.isBlank()
                || senhaProvisoria == null || senhaProvisoria.isBlank()
                || casamentoId == null) {

            throw new IllegalArgumentException(
                    "Informe nome, e-mail, senha e casamento."
            );
        }

        // Impede duplicidade de e-mail
        if (usuarioRepository.findByEmail(email).isPresent()) {

            throw new IllegalStateException(
                    "Já existe um usuário com este e-mail."
            );
        }

        // Verifica se o casamento existe
        Casamento casamento = casamentoRepository.findById(casamentoId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Casamento não encontrado."
                        )
                );

        // Regra inicial: um administrador por casamento
        if (!repository.findByCasamentoId(casamentoId).isEmpty()) {

            throw new IllegalStateException(
                    "Este casamento já possui um administrador."
            );
        }

        // Cria o administrador
        Usuario usuario = new Usuario();

        usuario.setNome(nome);
        usuario.setEmail(email);

        // Criptografa a senha
        usuario.setSenha(
                passwordEncoder.encode(senhaProvisoria)
        );

        usuario.setRole("ROLE_CASAMENTO_ADMIN");

        // Salva o usuário
        usuario = usuarioRepository.save(usuario);

        // Cria o vínculo com o casamento
        UsuarioCasamento vinculo = new UsuarioCasamento();

        vinculo.setUsuario(usuario);
        vinculo.setCasamento(casamento);

        // Salva o vínculo na mesma transação
        return repository.save(vinculo);
    }
}

// FIM DO ARQUIVO