
package br.com.reis_wedding.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.UUID;

import javax.sql.DataSource;

import org.aopalliance.intercept.MethodInterceptor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.reis_wedding.dto.AtualizacaoStatusCasamentoRequestDTO;
import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.repository.CasamentoRepository;
import br.com.reis_wedding.repository.UsuarioRepository;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:reis_wedding_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.admin.inicializar=false"
})
@ActiveProfiles("test")
@Import(CasamentoServiceIntegrationTest.ConfiguracaoTeste.class)
class CasamentoServiceIntegrationTest {

    private static final String FALHA_CONTROLADA =
            "FALHA_CONTROLADA_SEG_01";

    @Autowired
    private CasamentoService casamentoService;

    @Autowired
    private CasamentoRepository casamentoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private ControleFalha controleFalha;

    // =========================================================
    // LIMPAR CONTEXTO DO TESTE
    // =========================================================

    @AfterEach
    void limparContexto() {

        controleFalha.desarmar();
        SecurityContextHolder.clearContext();
    }

    // =========================================================
    // SEG-01 - VALIDAR ROLLBACK
    // =========================================================

    @Test
    void deveReverterStatusETokenVersionQuandoOcorrerFalha()
            throws Exception {

        // =====================================================
        // 1. GARANTIR BANCO DE TESTES ISOLADO
        // =====================================================

        try (var conexao = dataSource.getConnection()) {

            String url = conexao.getMetaData().getURL();

            assertTrue(
                    url.startsWith(
                            "jdbc:h2:mem:reis_wedding_test"),
                    "O teste deve utilizar exclusivamente o H2.");

            System.out.println("BANCO DE TESTE: " + url);
        }

        assertFalse(
                TransactionSynchronizationManager
                        .isActualTransactionActive());

        String identificador = UUID.randomUUID().toString();

        // =====================================================
        // 2. CRIAR CASAMENTO FICTICIO
        // =====================================================

        Casamento casamento = new Casamento();

        casamento.setNomeNoivo("Noivo Teste");
        casamento.setNomeNoiva("Noiva Teste");
        casamento.setSlug("rollback-" + identificador);
        casamento.setDataEvento(LocalDate.now().plusDays(90));
        casamento.setDataLimiteRsvp(LocalDate.now().plusDays(60));
        casamento.setAtivo(true);
        casamento.setPixHabilitado(false);

        casamento = casamentoRepository.saveAndFlush(casamento);

        Long casamentoId = casamento.getId();

        Long usuarioId = null;

        try {

            // =================================================
            // 3. CRIAR ADMINISTRADOR FICTICIO
            // =================================================

            Usuario usuario = new Usuario();

            usuario.setNome("Administrador Teste");
            usuario.setEmail(identificador + "@teste.local");
            usuario.setSenha(
                    passwordEncoder.encode("SenhaTeste123!"));

            usuario.setRole("CASAMENTO_ADMIN");
            usuario.setAtivo(true);
            usuario.setTokenVersion(0L);
            usuario.setCasamento(casamento);

            usuario = usuarioRepository.saveAndFlush(usuario);

            usuarioId = usuario.getId();

            Long usuarioIdTeste = usuarioId;

            // =================================================
            // 4. VALIDAR ESTADO INICIAL
            // =================================================

            assertEquals(
                    Boolean.TRUE,
                    consultarStatus(casamentoId));

            assertEquals(
                    0L,
                    consultarTokenVersion(usuarioIdTeste));

            System.out.println(
                    "ESTADO INICIAL: ativo=true, versao=0");

            // =================================================
            // 5. SIMULAR AUTENTICACAO MASTER_ADMIN
            // =================================================

            SecurityContextHolder.getContext()
                    .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                            "master-teste",
                            null,
                            AuthorityUtils.createAuthorityList(
                                "ROLE_MASTER_ADMIN")
                        )
                    );

            // =================================================
            // 6. CONFIGURAR FALHA CONTROLADA
            // =================================================

            controleFalha.armar(casamentoId, () -> {

                assertTrue(
                    TransactionSynchronizationManager
                        .isActualTransactionActive());

                assertEquals(
                        Boolean.FALSE,
                        consultarStatus(casamentoId));

                assertEquals(
                        1L,
                        consultarTokenVersion(usuarioIdTeste));

                System.out.println(
                    "ANTES DO ROLLBACK: ativo=false, versao=1");
            });

            // =================================================
            // 7. EXECUTAR SERVICO REAL
            // =================================================

            IllegalStateException exception = assertThrows(
                    IllegalStateException.class,
                    () -> casamentoService.atualizarStatus(
                            casamentoId,
                            new AtualizacaoStatusCasamentoRequestDTO(
                                    false)));

            assertEquals(
                    FALHA_CONTROLADA,
                    exception.getMessage());

            assertTrue(
                    controleFalha.isExecutada(),
                    "O interceptor deveria provocar a falha.");

            // =================================================
            // 8. VALIDAR ESTADO APOS O ROLLBACK
            // =================================================

            assertFalse(
                TransactionSynchronizationManager
                    .isActualTransactionActive());

            assertEquals(
                    Boolean.TRUE,
                    consultarStatus(casamentoId),
                    "O status deveria ser restaurado.");

            assertEquals(
                    0L,
                    consultarTokenVersion(usuarioIdTeste),
                    "O tokenVersion deveria ser restaurado.");

            System.out.println(
                    "APOS O ROLLBACK: ativo=true, versao=0");

            System.out.println(
                    "SEG-01: TESTE DE ROLLBACK APROVADO");

        } finally {

            // =================================================
            // 9. REMOVER REGISTROS FICTICIOS
            // =================================================

            controleFalha.desarmar();

            if (usuarioId != null) {

                usuarioRepository.deleteById(usuarioId);
            }

            casamentoRepository.deleteById(casamentoId);
        }
    }

    // =========================================================
    // CONSULTAS DIRETAS AO BANCO
    // =========================================================

    private Boolean consultarStatus(Long casamentoId) {

        return jdbcTemplate.queryForObject(
                "SELECT ativo FROM casamentos WHERE id = ?",
                Boolean.class,
                casamentoId);
    }

    private Long consultarTokenVersion(Long usuarioId) {

        return jdbcTemplate.queryForObject(
                "SELECT token_version FROM usuarios WHERE id = ?",
                Long.class,
                usuarioId);
    }

    // =========================================================
    // CONTROLE DA FALHA SIMULADA
    // =========================================================

    static class ControleFalha {

        private Long casamentoId;

        private Runnable validacao;

        private boolean executada;

        void armar(Long casamentoId, Runnable validacao) {

            this.casamentoId = casamentoId;
            this.validacao = validacao;
            this.executada = false;
        }

        void desarmar() {

            this.casamentoId = null;
            this.validacao = null;
            this.executada = false;
        }

        boolean deveFalhar(Long id) {

            return casamentoId != null
                    && casamentoId.equals(id);
        }

        boolean isExecutada() {

            return executada;
        }

        void provocarFalha() {

            validacao.run();

            executada = true;

            throw new IllegalStateException(FALHA_CONTROLADA);
        }
    }

    // =========================================================
    // CONFIGURACAO EXCLUSIVA DO TESTE
    // =========================================================

    @TestConfiguration(proxyBeanMethods = false)
    static class ConfiguracaoTeste {

        @Bean
        static ControleFalha controleFalha() {

            return new ControleFalha();
        }

        @Bean
        static BeanPostProcessor interceptorUsuarioRepository(
                ControleFalha controleFalha) {

            return new BeanPostProcessor() {

                @Override
                public Object postProcessAfterInitialization(
                        Object bean,
                        String beanName) {

                    if (!(bean instanceof UsuarioRepository)) {

                        return bean;
                    }

                    ProxyFactory proxyFactory =
                            new ProxyFactory(bean);

                    proxyFactory.addAdvice(
                        (MethodInterceptor) invocation -> {

                            // Executa primeiro o metodo real.

                            Object resultado = invocation.proceed();

                            if ("incrementarTokenVersionPorCasamento"
                                    .equals(
                                        invocation.getMethod()
                                            .getName())) {

                                Long casamentoId =
                                    (Long) invocation
                                        .getArguments()[0];

                                if (controleFalha
                                        .deveFalhar(casamentoId)) {

                                    assertEquals(1, resultado);

                                    controleFalha.provocarFalha();
                                }
                            }

                            return resultado;
                        }
                    );

                    return proxyFactory.getProxy();
                }
            };
        }
    }
}

// =============================================================
// FIM DO ARQUIVO
// CASAMENTOSERVICEINTEGRATIONTEST.JAVA - REIS WEDDING
// =============================================================
