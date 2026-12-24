package br.com.reis_wedding.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:admin_initializer_t02;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.admin.inicializar=false"
})
@ActiveProfiles({"test", "prod", "bootstrap-admin"})
class AdminInitializerDisabledIntegrationTest
        extends AdminInitializerIntegrationTestSupport {

    @Test
    void deveDisponibilizarInitializerSemCriarAdminQuandoDesabilitado() {
        assertH2Connection();

        assertNotNull(initializerProvider.getIfAvailable());
        assertEquals(0, usuarioRepository.count());
        assertEquals(0, findMasterAdmins().size());
    }
}
