package com.audi.store.shared.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Casos límite del completado de respuestas de error que la especificación real no presenta: una
 * API sin rutas ni componentes, listas vacías de seguridad o parámetros y errores 5xx declarados.
 */
class OpenApiConfigTest {

    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void sinComponentesNiRutasSoloRegistraElEsquemaDeError() {
        OpenAPI api = new OpenAPI();

        config.respuestasDeError().customise(api);

        assertThat(api.getComponents().getSchemas()).containsKey("ApiError");
        assertThat(api.getPaths()).isNull();
    }

    @Test
    void noReemplazaUnEsquemaApiErrorQueYaExiste() {
        var propio = new StringSchema().description("definido a mano");
        OpenAPI api = new OpenAPI().components(new Components().addSchemas("ApiError", propio));

        config.respuestasDeError().customise(api);

        assertThat(api.getComponents().getSchemas().get("ApiError")).isSameAs(propio);
    }

    @Test
    void listasVaciasNoCuentanComoRutaPrivadaNiComoDatosDeEntrada() {
        Operation operacion = new Operation()
                .security(List.of())
                .parameters(List.of())
                .responses(new ApiResponses()
                        .addApiResponse("500", new ApiResponse().description("Error"))
                        .addApiResponse("200", new ApiResponse().description("OK")));
        OpenAPI api = new OpenAPI().paths(new Paths().addPathItem("/x", new PathItem().get(operacion)));

        config.respuestasDeError().customise(api);

        ApiResponses respuestas = api.getPaths().get("/x").getGet().getResponses();
        assertThat(respuestas.keySet()).containsExactly("200", "500");
        assertThat(respuestas.get("500").getContent().get("application/json").getSchema().get$ref())
                .isEqualTo("#/components/schemas/ApiError");
        assertThat(respuestas.get("200").getContent()).isNull();
    }
}
