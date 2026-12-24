package br.com.reis_wedding.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import br.com.reis_wedding.entity.Usuario;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:admin_initializer_t03;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.admin.inicializar=true",
    "app.admin.nome=Administrador Ficticio T03",
    "app.admin.email=admin-t03@example.test",
    "app.admin.senha=Fake-Only-Password-T03!"
})
@ActiveProfiles({"test", "prod", "bootstrap-admin"})
class AdminInitializerBootstrapIntegrationTest
        extends AdminInitializerIntegrationTestSupport {

    @Test
    void deveCriarExatamenteUmMasterAdminComSenhaCodificada() {
        assertH2Connection();

        assertNotNull(initializerProvider.getIfAvailable());

        List<Usuario> administradores = findMasterAdmins();
        assertEquals(1, administradores.size());
        assertEquals(1, usuarioRepository.count());

        Usuario administrador = administradores.get(0);
        String senhaFicticia = "Fake-Only-Password-T03!";

        assertEquals("ROLE_MASTER_ADMIN", administrador.getRole());
        assertTrue(passwordEncoder.matches(
                senhaFicticia,
                administrador.getSenha()));
        assertNotEquals(senhaFicticia, administrador.getSenha());
    }
}
