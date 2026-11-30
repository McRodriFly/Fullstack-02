package com.audi.store.shared.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLIntegrityConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

/**
 * Casos del manejador de errores que las pruebas de controladores no alcanzan a provocar: fallos de
 * la base de datos, errores no previstos y errores de Spring MVC con o sin detalle.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler manejador = new GlobalExceptionHandler();
    private final WebRequest request = new ServletWebRequest(new MockHttpServletRequest("POST", "/api/v1/auth/registro"));

    @Test
    void unaViolacionDeIntegridadResponde409SinExponerElDetalle() {
        var causa = new SQLIntegrityConstraintViolationException("Duplicate entry 'x@x.cl' for key 'uk_usuarios_correo'");

        ResponseEntity<ApiError> respuesta = manejador.integridadDeDatos(
                new DataIntegrityViolationException("could not execute statement", causa), request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody().mensaje()).isEqualTo("La operación choca con datos ya existentes");
        assertThat(respuesta.getBody().mensaje()).doesNotContain("uk_usuarios_correo");
        assertThat(respuesta.getBody().ruta()).isEqualTo("/api/v1/auth/registro");
    }

    @Test
    void unErrorNoPrevistoResponde500ConUnMensajeGenerico() {
        ResponseEntity<ApiError> respuesta = manejador.inesperado(new IllegalStateException("detalle interno"), request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(respuesta.getBody().estado()).isEqualTo(500);
        assertThat(respuesta.getBody().mensaje()).isEqualTo("Ocurrió un error inesperado");
        assertThat(respuesta.getBody().detalles()).isEmpty();
    }

    @Test
    void unErrorDeSpringConDetalleConservaElDetalle() {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED, "Método DELETE no soportado");

        ApiError error = cuerpo(manejador.handleExceptionInternal(
                new Exception(), problema, new HttpHeaders(), HttpStatus.METHOD_NOT_ALLOWED, request));

        assertThat(error.estado()).isEqualTo(405);
        assertThat(error.mensaje()).isEqualTo("Método DELETE no soportado");
    }

    @Test
    void unErrorDeSpringSinDetalleUsaLaDescripcionDelCodigo() {
        ProblemDetail sinDetalle = ProblemDetail.forStatus(HttpStatus.NOT_ACCEPTABLE);

        ApiError conProblema = cuerpo(manejador.handleExceptionInternal(
                new Exception(), sinDetalle, new HttpHeaders(), HttpStatus.NOT_ACCEPTABLE, request));
        ApiError sinCuerpo = cuerpo(manejador.handleExceptionInternal(
                new Exception(), null, new HttpHeaders(), HttpStatus.NOT_FOUND, request));

        assertThat(conProblema.mensaje()).isEqualTo("Not Acceptable");
        assertThat(sinCuerpo.estado()).isEqualTo(404);
        assertThat(sinCuerpo.mensaje()).isEqualTo("Not Found");
    }

    private static ApiError cuerpo(ResponseEntity<Object> respuesta) {
        return (ApiError) respuesta.getBody();
    }
}
