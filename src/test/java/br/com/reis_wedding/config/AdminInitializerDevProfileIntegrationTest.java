package br.com.reis_wedding.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import br.com.reis_wedding.entity.Usuario;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:admin_initializer_t05;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.admin.inicializar=true",
    "app.admin.nome=Administrador Ficticio T05",
    "app.admin.email=admin-t05@example.test",
    "app.admin.senha=Fake-Only-Password-T05!"
})
@ActiveProfiles({"test", "dev"})
class AdminInitializerDevProfileIntegrationTest
        extends AdminInitializerIntegrationTestSupport {

    @Test
    void deveInicializarMasterAdminNoPerfilDeDesenvolvimento() {
        assertH2Connection();

        assertNotNull(initializerProvider.getIfAvailable());

        List<Usuario> administradores = findMasterAdmins();
        assertEquals(1, administradores.size());
        assertEquals(1, usuarioRepository.count());
        assertTrue(passwordEncoder.matches(
                "Fake-Only-Password-T05!",
                administradores.get(0).getSenha()));
    }
}
