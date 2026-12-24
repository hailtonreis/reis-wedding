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
    "spring.datasource.url=jdbc:h2:mem:admin_initializer_t04;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.admin.inicializar=true",
    "app.admin.nome=Administrador Ficticio T04",
    "app.admin.email=admin-t04@example.test",
    "app.admin.senha=Fake-Only-Password-T04!"
})
@ActiveProfiles({"test", "prod", "bootstrap-admin"})
class AdminInitializerIdempotencyIntegrationTest
        extends AdminInitializerIntegrationTestSupport {

    @Test
    void devePreservarAdministradorExistenteAoExecutarNovamente() {
        assertH2Connection();

        var initializer = initializerProvider.getIfAvailable();
        assertNotNull(initializer);

        List<Usuario> antes = findMasterAdmins();
        assertEquals(1, antes.size());
        assertEquals(1, usuarioRepository.count());

        Usuario original = antes.get(0);
        Long idOriginal = original.getId();
        String nomeOriginal = original.getNome();
        String emailOriginal = original.getEmail();
        String roleOriginal = original.getRole();
        String senhaCodificadaOriginal = original.getSenha();

        initializer.run();

        List<Usuario> depois = findMasterAdmins();
        assertEquals(1, depois.size());
        assertEquals(1, usuarioRepository.count());

        Usuario existente = depois.get(0);
        assertEquals(idOriginal, existente.getId());
        assertEquals(nomeOriginal, existente.getNome());
        assertEquals(emailOriginal, existente.getEmail());
        assertEquals(roleOriginal, existente.getRole());
        assertEquals(senhaCodificadaOriginal, existente.getSenha());
        assertTrue(passwordEncoder.matches(
                "Fake-Only-Password-T04!",
                existente.getSenha()));
    }
}
