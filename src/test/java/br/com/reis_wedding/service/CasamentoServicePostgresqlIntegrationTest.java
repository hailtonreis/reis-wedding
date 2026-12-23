
package br.com.reis_wedding.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.*;

import javax.sql.DataSource;

import org.aopalliance.intercept.MethodInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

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

import br.com.reis_wedding.config.PostgresqlTestSafetyConfig;
import br.com.reis_wedding.dto.AtualizacaoStatusCasamentoRequestDTO;
import br.com.reis_wedding.entity.Casamento;
import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.repository.CasamentoRepository;
import br.com.reis_wedding.repository.UsuarioRepository;

@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.admin.inicializar=false"
})
@ActiveProfiles("test-postgresql")
@EnabledIfEnvironmentVariable(
    named = "REIS_WEDDING_TEST_DB_PASSWORD",
    matches = ".+"
)
@Import({
    PostgresqlTestSafetyConfig.class,
    CasamentoServicePostgresqlIntegrationTest.ConfiguracaoTeste.class
})
public class CasamentoServicePostgresqlIntegrationTest {

    private static final String FALHA_CONTROLADA =
            "FALHA_CONTROLADA_POSTGRESQL_SEG_01";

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
    private ControleTeste controle;

    private Long casamentoId;
    private Long usuarioId;

    // =====================================================
    // PREPARACAO DOS DADOS FICTICIOS
    // =====================================================

    @BeforeEach
    void preparar() throws Exception {

        try (var conexao = dataSource.getConnection()) {

            assertEquals(
                "PostgreSQL",
                conexao.getMetaData().getDatabaseProductName()
            );

            assertEquals(
                "jdbc:postgresql://127.0.0.1:5432/reis_wedding_test",
                conexao.getMetaData().getURL()
            );
        }

        assertEquals(
            "reis_wedding_test",
            jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class)
        );

        assertEquals(
            "reis_wedding_test_user",
            jdbcTemplate.queryForObject(
                "SELECT current_user", String.class)
        );

        assertFalse(
            TransactionSynchronizationManager
                .isActualTransactionActive()
        );

        String identificador = UUID.randomUUID().toString();

        Casamento casamento = new Casamento();

        casamento.setNomeNoivo("Noivo Teste");
        casamento.setNomeNoiva("Noiva Teste");
        casamento.setSlug("postgresql-" + identificador);
        casamento.setDataEvento(LocalDate.now().plusDays(90));
        casamento.setDataLimiteRsvp(LocalDate.now().plusDays(60));
        casamento.setAtivo(true);
        casamento.setPixHabilitado(false);

        casamento = casamentoRepository.saveAndFlush(casamento);

        casamentoId = casamento.getId();

        Usuario usuario = new Usuario();

        usuario.setNome("Administrador Teste");
        usuario.setEmail(identificador + "@teste.local");
        usuario.setSenha(
            passwordEncoder.encode("SenhaTeste123!")
        );
        usuario.setRole("CASAMENTO_ADMIN");
        usuario.setAtivo(true);
        usuario.setTokenVersion(0L);
        usuario.setCasamento(casamento);

        usuario = usuarioRepository.saveAndFlush(usuario);

        usuarioId = usuario.getId();

        assertEquals(Boolean.TRUE, consultarStatus());
        assertEquals(0L, consultarTokenVersion());
    }

    // =====================================================
    // LIMPEZA
    // =====================================================

    @AfterEach
    void limpar() {

        controle.acao = null;

        SecurityContextHolder.clearContext();

        if (usuarioId != null) {
            usuarioRepository.deleteById(usuarioId);
        }

        if (casamentoId != null) {
            casamentoRepository.deleteById(casamentoId);
        }
    }

    // =====================================================
    // TESTE 1 - ROLLBACK REAL NO POSTGRESQL
    // =====================================================

    @Test
    void deveReverterStatusETokenVersion() {

        autenticarMaster();

        controle.acao = () -> {

            assertTrue(
                TransactionSynchronizationManager
                    .isActualTransactionActive()
            );

            assertEquals(Boolean.FALSE, consultarStatus());
            assertEquals(1L, consultarTokenVersion());

            System.out.println(
                "ANTES DO ROLLBACK: ativo=false, versao=1"
            );

            throw new IllegalStateException(FALHA_CONTROLADA);
        };

        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> casamentoService.atualizarStatus(
                casamentoId,
                new AtualizacaoStatusCasamentoRequestDTO(false)
            )
        );

        assertEquals(
            FALHA_CONTROLADA,
            exception.getMessage()
        );

        assertFalse(
            TransactionSynchronizationManager
                .isActualTransactionActive()
        );

        assertEquals(Boolean.TRUE, consultarStatus());
        assertEquals(0L, consultarTokenVersion());

        System.out.println(
            "APOS O ROLLBACK: ativo=true, versao=0"
        );

        System.out.println(
            "SEG-01 POSTGRESQL: ROLLBACK APROVADO"
        );
    }

    // =====================================================
    // TESTE 2 - CONCORRENCIA CONTROLADA
    // =====================================================

    @Test
    void deveIncrementarTokenVersionUmaUnicaVez()
            throws Exception {

        CountDownLatch primeiraTransacao =
                new CountDownLatch(1);

        CountDownLatch liberarPrimeira =
                new CountDownLatch(1);

        CompletableFuture<Integer> pidPrimeira =
                new CompletableFuture<>();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        controle.acao = () -> {

            assertTrue(
                TransactionSynchronizationManager
                    .isActualTransactionActive()
            );

            Integer pid = jdbcTemplate.queryForObject(
                "SELECT pg_backend_pid()",
                Integer.class
            );

            pidPrimeira.complete(pid);

            primeiraTransacao.countDown();

            aguardar(liberarPrimeira, 30);
        };

        try {

            Future<?> primeira = executor.submit(
                this::desativarComoMaster
            );

            assertTrue(
                primeiraTransacao.await(15, TimeUnit.SECONDS),
                "A primeira transacao nao chegou ao ponto de controle."
            );

            Integer pid = pidPrimeira.get(
                5, TimeUnit.SECONDS
            );

            Future<?> segunda = executor.submit(
                this::desativarComoMaster
            );

            boolean bloqueioConfirmado = false;

            long limite = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(10);

            while (System.nanoTime() < limite) {

                Boolean bloqueada = jdbcTemplate.queryForObject(
                    """
                    SELECT EXISTS (
                        SELECT 1
                        FROM pg_stat_activity a
                        WHERE a.datname = current_database()
                          AND a.usename = current_user
                          AND ? = ANY(pg_blocking_pids(a.pid))
                    )
                    """,
                    Boolean.class,
                    pid
                );

                if (Boolean.TRUE.equals(bloqueada)) {
                    bloqueioConfirmado = true;
                    break;
                }

                Thread.sleep(100);
            }

            assertTrue(
                bloqueioConfirmado,
                "O PostgreSQL deveria confirmar o bloqueio concorrente."
            );

            System.out.println(
                "POSTGRESQL: BLOQUEIO CONCORRENTE CONFIRMADO"
            );

            assertFalse(segunda.isDone());

            liberarPrimeira.countDown();

            primeira.get(15, TimeUnit.SECONDS);
            segunda.get(15, TimeUnit.SECONDS);

            assertEquals(Boolean.FALSE, consultarStatus());
            assertEquals(1L, consultarTokenVersion());

            System.out.println(
                "ESTADO FINAL: ativo=false, versao=1"
            );

            System.out.println(
                "SEG-01 POSTGRESQL: CONCORRENCIA APROVADA"
            );

        } finally {

            liberarPrimeira.countDown();

            executor.shutdown();

            if (!executor.awaitTermination(
                    30, TimeUnit.SECONDS)) {

                executor.shutdownNow();

                assertTrue(
                    executor.awaitTermination(
                        15, TimeUnit.SECONDS),
                    "As tarefas concorrentes nao terminaram."
                );
            }
        }
    }

    // =====================================================
    // METODOS AUXILIARES
    // =====================================================

    private void desativarComoMaster() {

        autenticarMaster();

        try {

            casamentoService.atualizarStatus(
                casamentoId,
                new AtualizacaoStatusCasamentoRequestDTO(false)
            );

        } finally {

            SecurityContextHolder.clearContext();
        }
    }

    private static void autenticarMaster() {

        SecurityContextHolder.getContext()
            .setAuthentication(
                new UsernamePasswordAuthenticationToken(
                    "master-teste",
                    null,
                    AuthorityUtils.createAuthorityList(
                        "ROLE_MASTER_ADMIN"
                    )
                )
            );
    }

    private Boolean consultarStatus() {

        return jdbcTemplate.queryForObject(
            "SELECT ativo FROM casamentos WHERE id = ?",
            Boolean.class,
            casamentoId
        );
    }

    private Long consultarTokenVersion() {

        return jdbcTemplate.queryForObject(
            "SELECT token_version FROM usuarios WHERE id = ?",
            Long.class,
            usuarioId
        );
    }

    private static void aguardar(
            CountDownLatch latch, long segundos) {

        try {

            assertTrue(
                latch.await(segundos, TimeUnit.SECONDS),
                "Tempo limite de espera excedido."
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(exception);
        }
    }

    // =====================================================
    // CONTROLE EXCLUSIVO DOS TESTES
    // =====================================================

    static class ControleTeste {

        volatile Runnable acao;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ConfiguracaoTeste {

        @Bean
        static ControleTeste controleTeste() {

            return new ControleTeste();
        }

        @Bean
        static BeanPostProcessor interceptorUsuarioRepository(
                ControleTeste controle) {

            return new BeanPostProcessor() {

                @Override
                public Object postProcessAfterInitialization(
                        Object bean, String beanName) {

                    if (!(bean instanceof UsuarioRepository)) {
                        return bean;
                    }

                    ProxyFactory factory =
                            new ProxyFactory(bean);

                    factory.addAdvice(
                        (MethodInterceptor) invocation -> {

                            Object resultado =
                                    invocation.proceed();

                            if ("incrementarTokenVersionPorCasamento"
                                    .equals(invocation.getMethod()
                                        .getName())) {

                                Runnable acao = controle.acao;

                                if (acao != null) {

                                    assertEquals(1, resultado);

                                    acao.run();
                                }
                            }

                            return resultado;
                        }
                    );

                    return factory.getProxy();
                }
            };
        }
    }
}
