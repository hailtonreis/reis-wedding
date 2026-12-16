
package br.com.reis_wedding.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${springdoc.swagger-ui.enabled:false}")
    private boolean swaggerEnabled;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter) {

        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    // =========================================================
    // CONFIGURAÇÃO DE SEGURANÇA
    // =========================================================

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .cors(cors -> cors.configurationSource(
                corsConfigurationSource()
            ))

            .csrf(csrf -> csrf.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .authorizeHttpRequests(auth -> {

                // =================================================
                // SWAGGER - HABILITAÇÃO CONTROLADA POR CONFIGURAÇÃO
                // =================================================

                if (swaggerEnabled) {

                    auth.requestMatchers(
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/v3/api-docs",
                        "/v3/api-docs/**"
                    ).permitAll();
                }

                auth

                    // =============================================
                    // LOGIN PÚBLICO
                    // =============================================

                    .requestMatchers("/auth/login")
                        .permitAll()

                     // =============================================
                     // CONSULTA PUBLICA DE CASAMENTO PELO SLUG
                     // =============================================

                     .requestMatchers(
                         HttpMethod.GET,
                         "/public/casamentos/*"
                     ).permitAll()

                    // =============================================
                    // RSVP PÚBLICO
                    // =============================================

                    .requestMatchers("/wedding/rsvp/**")
                        .permitAll()

                    // =============================================
                    // CONVITES - ENDPOINTS PÚBLICOS POR TOKEN
                    // =============================================

                    .requestMatchers(
                        HttpMethod.GET,
                        "/convites/token/*",
                        "/convites/token/*/metadados"
                    ).permitAll()

                    .requestMatchers(
                        HttpMethod.PUT,
                        "/convites/token/*/confirmar",
                        "/convites/token/*/recusar"
                    ).permitAll()

                    // =============================================
                    // PRESENTES - ENDPOINTS PÚBLICOS PIX
                    // =============================================

                    .requestMatchers(
                        HttpMethod.POST,
                        "/presentes/demo/pix",
                        "/presentes/convite/pix"
                    ).permitAll()

                    // Bloqueia demais rotas e métodos de presentes.

                    .requestMatchers(
                        "/presentes",
                        "/presentes/**"
                    ).denyAll()

                    // =============================================
                    // CONVITES - ENDPOINTS ADMINISTRATIVOS
                    // =============================================

                    .requestMatchers(
                        "/convites",
                        "/convites/**"
                    ).hasAnyRole(
                        "MASTER_ADMIN",
                        "CASAMENTO_ADMIN"
                    )

                    // =============================================
                    // GERENCIAMENTO GLOBAL DOS CASAMENTOS
                    // =============================================

                    .requestMatchers(
                        "/casamentos",
                        "/casamentos/**"
                    ).hasRole("MASTER_ADMIN")

                    // =============================================
                    // CONSULTA DO PRÓPRIO CASAMENTO
                    // =============================================

                    .requestMatchers(
                        HttpMethod.GET,
                        "/admin/casamento"
                    ).hasRole("CASAMENTO_ADMIN")

                    // =============================================
                    // CONFIGURAÇÕES DO PRÓPRIO CASAMENTO
                    // =============================================

                    .requestMatchers(
                        HttpMethod.GET,
                        "/admin/casamento/configuracoes"
                    ).hasRole("CASAMENTO_ADMIN")

                    .requestMatchers(
                        HttpMethod.PUT,
                        "/admin/casamento/configuracoes"
                    ).hasRole("CASAMENTO_ADMIN")

                    // =============================================
                    // CONFIGURAÇÕES PIX DO PRÓPRIO CASAMENTO
                    // =============================================

                    .requestMatchers(
                        HttpMethod.GET,
                        "/admin/casamento/configuracoes/pix"
                    ).hasRole("CASAMENTO_ADMIN")

                    .requestMatchers(
                        HttpMethod.PUT,
                        "/admin/casamento/configuracoes/pix"
                    ).hasRole("CASAMENTO_ADMIN")

                    // Bloqueia outros métodos HTTP na rota Pix.

                    .requestMatchers(
                        "/admin/casamento/configuracoes/pix",
                        "/admin/casamento/configuracoes/pix/**"
                    ).denyAll()

                    // =============================================
                    // DEMAIS ROTAS ADMINISTRATIVAS
                    // =============================================

                    .requestMatchers("/admin/**")
                        .hasAnyRole(
                            "MASTER_ADMIN",
                            "CASAMENTO_ADMIN"
                        )

                    // =============================================
                    // POLÍTICA DE SEGURANÇA POR PADRÃO
                    // =============================================

                    // Bloqueia endpoints sem autorização explícita.
                    // Inclui as antigas rotas de acompanhantes.

                    .anyRequest().denyAll();
            })

            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    // =========================================================
    // CONFIGURAÇÃO CORS
    // =========================================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(
            List.of(
                "http://localhost:4200",
                "http://localhost:4000"
            )
        );

        configuration.setAllowedMethods(
            List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
            )
        );

        configuration.setAllowedHeaders(
            List.of(
                "Authorization",
                "Content-Type",
                "Accept"
            )
        );

        configuration.setExposedHeaders(
            List.of("Authorization")
        );

        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
            "/**",
            configuration
        );

        return source;
    }

    // =========================================================
    // REGISTRO DO FILTRO JWT
    // =========================================================

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
            jwtFilterRegistration(
                JwtAuthenticationFilter jwtAuthenticationFilter) {

        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(jwtAuthenticationFilter);

        registration.setEnabled(false);

        return registration;
    }

    // =========================================================
    // CODIFICAÇÃO DE SENHAS
    // =========================================================

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    // =========================================================
    // GERENCIADOR DE AUTENTICAÇÃO
    // =========================================================

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration)
            throws Exception {

        return configuration.getAuthenticationManager();
    }

    // =========================================================
    // FIM DO ARQUIVO
    // SECURITYCONFIG.JAVA - REIS WEDDING
    // =========================================================
}
