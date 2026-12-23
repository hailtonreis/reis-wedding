
package br.com.reis_wedding.config;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanPostProcessor;

class PostgresqlTestSafetyConfigTest {

    @Test
    void deveRejeitarDataSourceQueNaoSejaPostgresql() {

        // Arrange: criar um banco H2 isolado em memoria.
        JdbcDataSource dataSource = new JdbcDataSource();

        dataSource.setURL(
                "jdbc:h2:mem:seg01_safety_" + UUID.randomUUID());

        dataSource.setUser("sa");
        dataSource.setPassword("");

        BeanPostProcessor validator =
                PostgresqlTestSafetyConfig
                        .postgresqlTestSafetyValidator();

        // Act: executar a protecao com um SGBD incorreto.
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> validator.postProcessAfterInitialization(
                        dataSource, "dataSource"));

        // Assert: confirmar o motivo exato da rejeicao.
        assertTrue(
                exception.getMessage().contains(
                        "SGBD esperado: PostgreSQL | encontrado: H2"),
                exception.getMessage());

        System.out.println("========================================");
        System.out.println("SEG-01 - TESTE NEGATIVO DE SEGURANCA");
        System.out.println("SGBD ESPERADO: PostgreSQL");
        System.out.println("SGBD INFORMADO: H2");
        System.out.println("REJEICAO: " + exception.getMessage());
        System.out.println("RESULTADO: APROVADO");
        System.out.println("========================================");
    }
}
