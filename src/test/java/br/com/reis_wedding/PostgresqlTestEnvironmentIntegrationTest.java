
package br.com.reis_wedding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import br.com.reis_wedding.config.PostgresqlTestSafetyConfig;

@SpringBootTest
@ActiveProfiles("test-postgresql")
@Import(PostgresqlTestSafetyConfig.class)
class PostgresqlTestEnvironmentIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void deveValidarAmbientePostgresqlDeTestes() throws Exception {

        assertNotNull(dataSource);

        try (var connection = dataSource.getConnection()) {

            assertEquals(
                    "PostgreSQL",
                    connection.getMetaData().getDatabaseProductName());

            assertEquals(
                    "jdbc:postgresql://127.0.0.1:5432/reis_wedding_test",
                    connection.getMetaData().getURL());
        }

        String banco = jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class);

        String usuario = jdbcTemplate.queryForObject(
                "SELECT current_user", String.class);

        String endereco = jdbcTemplate.queryForObject(
                "SELECT host(inet_server_addr())", String.class);

        Integer porta = jdbcTemplate.queryForObject(
                "SELECT inet_server_port()", Integer.class);

        assertEquals("reis_wedding_test", banco);
        assertEquals("reis_wedding_test_user", usuario);
        assertEquals("127.0.0.1", endereco);
        assertEquals(Integer.valueOf(5432), porta);

        System.out.println("========================================");
        System.out.println("SEG-01 - AMBIENTE POSTGRESQL");
        System.out.println("BANCO: " + banco);
        System.out.println("USUARIO: " + usuario);
        System.out.println("ENDERECO: " + endereco);
        System.out.println("PORTA: " + porta);
        System.out.println("RESULTADO: APROVADO");
        System.out.println("========================================");
    }
}
