package tn.esprit.medicare.gateway;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import java.util.Set;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyResponseBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.core.Ordered;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

/** La politique Bearer appartient aux routes de la passerelle. */
@Configuration
public class SwaggerSecurity implements GlobalFilter, Ordered {
    private static final Set<String> METHODS = Set.of("get","post","put","patch","delete");
    private static final Map<String,String> ERRORS = Map.of(
        "400","Invalid request", "404","Resource not found", "409","Business conflict",
        "503","Service unavailable");

    private final GatewayFilter filter;

    public SwaggerSecurity(ModifyResponseBodyGatewayFilterFactory factory) {
        this.filter = factory.apply(c -> c.setRewriteFunction(ObjectNode.class, ObjectNode.class,
            (exchange, doc) -> {
                if (doc == null) return Mono.empty();
                if (doc.has("paths")) describe(doc);
                return Mono.just(doc);
            }));
    }

    @Override public int getOrder() { return -2; }

    @Override public Mono<Void> filter(org.springframework.web.server.ServerWebExchange exchange,
                                      org.springframework.cloud.gateway.filter.GatewayFilterChain chain) {
        return exchange.getRequest().getPath().value().matches("/[a-z-]+-service/v3/api-docs")
            ? filter.filter(exchange, chain) : chain.filter(exchange);
    }

    private static void describe(ObjectNode doc) {
        var components = doc.withObject("/components");
        components.withObject("/securitySchemes").putObject("Keycloak")
            .put("type","http").put("scheme","bearer").put("bearerFormat","JWT")
            .put("description","Access token from POST /api/auth/login");
        var schema = components.withObject("/schemas").putObject("ApiError").put("type","object")
            .putObject("properties");
        schema.putObject("status").put("type","integer");
        for (var field : Set.of("message","error","timestamp","path","detail","title")) {
            schema.putObject(field).put("type","string");
        }
        doc.path("paths").fields().forEachRemaining(path ->
            path.getValue().fields().forEachRemaining(entry -> {
                if (!METHODS.contains(entry.getKey()) || !(entry.getValue() instanceof ObjectNode op)) return;
                var responses = op.withObject("/responses");
                if (!Set.of("/api/auth/signup","/api/auth/login").contains(path.getKey())) {
                    op.putArray("security").addObject().putArray("Keycloak");
                    responses.withObject("/401").put("description","Bearer token missing or invalid");
                    responses.withObject("/403").put("description","Insufficient realm role");
                }
                ERRORS.forEach((code, description) -> {
                    if (responses.has(code)) return;
                    if (code.equals("409") && entry.getKey().equals("get")) return;
                    var content = responses.putObject(code).put("description", description).putObject("content");
                    String mime = path.getKey().startsWith("/api/appointments") ?
                        "application/problem+json" : "application/json";
                    content.putObject(mime).putObject("schema").put("$ref","#/components/schemas/ApiError");
                });
            }));
    }
}
