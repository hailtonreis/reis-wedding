package br.com.reis_wedding.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:admin_initializer_t01;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.admin.inicializar=true",
    "app.admin.nome=Administrador Ficticio T01",
    "app.admin.email=admin-t01@example.test",
    "app.admin.senha=Fake-Only-Password-T01!"
})
@ActiveProfiles({"test", "prod"})
class AdminInitializerExcludedProfileIntegrationTest
        extends AdminInitializerIntegrationTestSupport {

    @Test
    void naoDeveDisponibilizarInitializerNoPerfilProdMesmoHabilitado() {
        assertH2Connection();

        assertNull(initializerProvider.getIfAvailable());
        assertEquals(0, usuarioRepository.count());
    }
}
