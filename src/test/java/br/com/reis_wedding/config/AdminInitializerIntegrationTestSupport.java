package br.com.reis_wedding.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import javax.sql.DataSource;

import org.junit.jupiter.api.Assertions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import com.zaxxer.hikari.HikariDataSource;

import br.com.reis_wedding.entity.Usuario;
import br.com.reis_wedding.repository.UsuarioRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;

@Import(AdminInitializerIntegrationTestSupport.H2SafetyConfiguration.class)
abstract class AdminInitializerIntegrationTestSupport {

    private static final String H2_URL_PREFIX =
            "jdbc:h2:mem:admin_initializer_";

    @Autowired
    protected DataSource dataSource;

    @Autowired
    protected ObjectProvider<AdminInitializer> initializerProvider;

    @Autowired
    protected UsuarioRepository usuarioRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    protected void assertH2Connection() {
        HikariDataSource hikariDataSource = requireH2Url(dataSource);

        try (Connection connection = hikariDataSource.getConnection()) {
            assertEquals(
                    "H2",
                    connection.getMetaData().getDatabaseProductName());
        } catch (SQLException exception) {
            Assertions.fail("Nao foi possivel validar a conexao H2.", exception);
        }
    }

    protected List<Usuario> findMasterAdmins() {
        return usuarioRepository.findAll().stream()
                .filter(usuario ->
                        "MASTER_ADMIN".equals(usuario.getRole())
                        || "ROLE_MASTER_ADMIN".equals(usuario.getRole()))
                .toList();
    }

    private static HikariDataSource requireH2Url(DataSource dataSource) {
        if (!(dataSource instanceof HikariDataSource hikariDataSource)) {
            throw new IllegalStateException(
                    "O teste exige um DataSource Hikari configurado para H2.");
        }

        String jdbcUrl = hikariDataSource.getJdbcUrl();

        if (jdbcUrl == null || !jdbcUrl.startsWith(H2_URL_PREFIX)) {
            throw new IllegalStateException(
                    "O teste exige um banco H2 em memoria isolado.");
        }

        return hikariDataSource;
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class H2SafetyConfiguration {

        @Bean
        static BeanPostProcessor h2DataSourceSafetyValidator() {
            return new BeanPostProcessor() {

                @Override
                public Object postProcessAfterInitialization(
                        Object bean,
                        String beanName) {

                    if (bean instanceof DataSource dataSource) {
                        HikariDataSource hikariDataSource =
                                requireH2Url(dataSource);

                        try (Connection connection =
                                hikariDataSource.getConnection()) {
                            if (!"H2".equals(
                                    connection.getMetaData()
                                            .getDatabaseProductName())) {
                                throw new IllegalStateException(
                                        "O DataSource do teste nao e H2.");
                            }
                        } catch (SQLException exception) {
                            throw new IllegalStateException(
                                    "Nao foi possivel validar a conexao H2.",
                                    exception);
                        }
                    }

                    return bean;
                }
            };
        }
    }
}
