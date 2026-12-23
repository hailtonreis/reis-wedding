
package br.com.reis_wedding.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.sql.DataSource;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@TestConfiguration(proxyBeanMethods = false)
@Profile("test-postgresql")
public class PostgresqlTestSafetyConfig {

    private static final String URL_ESPERADA =
            "jdbc:postgresql://127.0.0.1:5432/reis_wedding_test";

    private static final String BANCO_ESPERADO =
            "reis_wedding_test";

    private static final String USUARIO_ESPERADO =
            "reis_wedding_test_user";

    private static final String ENDERECO_ESPERADO =
            "127.0.0.1";

    private static final int PORTA_ESPERADA = 5432;

    @Bean
    public static BeanPostProcessor postgresqlTestSafetyValidator() {

        return new BeanPostProcessor() {

            @Override
            public Object postProcessAfterInitialization(
                    Object bean, String beanName) {

                if (bean instanceof DataSource dataSource) {
                    validarDataSource(dataSource);
                }

                return bean;
            }
        };
    }

    private static void validarDataSource(DataSource dataSource) {

        try (Connection connection = dataSource.getConnection()) {

            String produto =
                    connection.getMetaData().getDatabaseProductName();

            String url =
                    connection.getMetaData().getURL();

            validar("SGBD", "PostgreSQL", produto);
            validar("URL JDBC", URL_ESPERADA, url);

            String sql = """
                    SELECT
                        current_database() AS banco,
                        current_user AS usuario,
                        host(inet_server_addr()) AS endereco,
                        inet_server_port() AS porta
                    """;

            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {

                if (!resultSet.next()) {
                    throw new IllegalStateException(
                            "Nao foi possivel identificar o banco de testes.");
                }

                validar("Banco", BANCO_ESPERADO,
                        resultSet.getString("banco"));

                validar("Usuario", USUARIO_ESPERADO,
                        resultSet.getString("usuario"));

                validar("Endereco", ENDERECO_ESPERADO,
                        resultSet.getString("endereco"));

                if (resultSet.getInt("porta") != PORTA_ESPERADA) {
                    throw new IllegalStateException(
                            "SEG-01: Porta do banco de testes invalida.");
                }
            }

            System.out.println(
                    "SEG-01: AMBIENTE POSTGRESQL DE TESTES VALIDADO");

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "SEG-01: Falha na validacao do banco de testes.",
                    exception);
        }
    }

    private static void validar(
            String campo, String esperado, String encontrado) {

        if (!esperado.equals(encontrado)) {

            throw new IllegalStateException(
                    "SEG-01: Ambiente de testes invalido. "
                    + campo
                    + " esperado: " + esperado
                    + " | encontrado: " + encontrado);
        }
    }
}
