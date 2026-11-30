package com.audi.store.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthFilterTest {

    private final JwtService jwt = new JwtService(
            new JwtProperties(Base64.getEncoder().encodeToString(new byte[32]), Duration.ofMinutes(15), Duration.ofDays(7)),
            Clock.systemUTC());
    private final JwtAuthFilter filtro = new JwtAuthFilter(jwt);

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void aceptaElPrefijoBearerSinImportarMayusculas() throws Exception {
        String token = jwt.emitir(new UsuarioAutenticado(3L, "cliente@gmail.com", "ROLE_CLIENTE")).acceso();

        filtrar("bearer " + token);

        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal())
                .isEqualTo(new UsuarioAutenticado(3L, "cliente@gmail.com", "ROLE_CLIENTE"));
    }

    @Test
    void ignoraOtrosEsquemasDeAutorizacion() throws Exception {
        MockHttpServletRequest request = filtrar("Basic YWRtaW46MTIzNA==");

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(request.getAttribute(JwtAuthFilter.ATRIBUTO_ERROR)).isNull();
    }

    @Test
    void unTokenInvalidoDejaElErrorEnLaSolicitudYSigueSinSesion() throws Exception {
        MockHttpServletRequest request = filtrar("Bearer no-es-un-token");

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(request.getAttribute(JwtAuthFilter.ATRIBUTO_ERROR)).isNotNull();
    }

    private MockHttpServletRequest filtrar(String encabezado) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/boletas");
        request.addHeader(HttpHeaders.AUTHORIZATION, encabezado);
        filtro.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        return request;
    }
}
