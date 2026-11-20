package com.ejemplo.backenduserapi.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Cliente de NVIDIA API Catalog (Chat Completions) para un modelo MiniMax. */
@Component
public class NvidiaMiniMaxClient {
    private static final Logger log = LoggerFactory.getLogger(NvidiaMiniMaxClient.class);
    private static final URI ENDPOINT = URI.create("https://integrate.api.nvidia.com/v1/chat/completions");

    private final String apiKey;
    private final String modelo;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public NvidiaMiniMaxClient(@Value("${nvidia.api.key:}") String apiKey,
                               @Value("${nvidia.api.modelo:}") String modelo) {
        this.apiKey = apiKey;
        this.modelo = modelo;
    }

    /** Si falta configuración o falla NVIDIA, deja que el chatbot use su respaldo existente. */
    public Optional<String> generarContenidoJson(String instrucciones, String consulta) {
        if (apiKey == null || apiKey.isBlank() || modelo == null || modelo.isBlank())
            return Optional.empty();
        // El identificador se copia del catálogo NVIDIA; nunca se acepta desde la petición del usuario.
        if (modelo.length() > 128 || !modelo.matches("[A-Za-z0-9._/-]+")) {
            log.warn("Modelo NVIDIA inválido; se usará el respaldo del chatbot.");
            return Optional.empty();
        }
        try {
            ObjectNode cuerpo = mapper.createObjectNode();
            cuerpo.put("model", modelo);
            cuerpo.put("temperature", 0.2);
            cuerpo.put("max_tokens", 512);
            ArrayNode mensajes = cuerpo.putArray("messages");
            mensajes.addObject().put("role", "system")
                    .put("content", instrucciones + "\nResponde exclusivamente con un objeto JSON válido, sin Markdown.");
            mensajes.addObject().put("role", "user").put("content", consulta);
            HttpRequest peticion = HttpRequest.newBuilder(ENDPOINT)
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(cuerpo), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            // No registrar el cuerpo: el proveedor puede devolver datos sensibles.
            if (respuesta.statusCode() / 100 != 2) {
                log.warn("NVIDIA MiniMax devolvió HTTP {}; se usará el respaldo del chatbot.", respuesta.statusCode());
                return Optional.empty();
            }
            JsonNode contenido = mapper.readTree(respuesta.body()).path("choices").path(0).path("message").path("content");
            if (!contenido.isTextual() || contenido.asText().isBlank()) return Optional.empty();
            String json = contenido.asText().trim();
            // No usar respuestas libres: la capa de servicio exige el esquema del chatbot.
            JsonNode objeto = mapper.readTree(json);
            if (!objeto.isObject() || !objeto.path("mensaje").isTextual()
                    || objeto.path("mensaje").asText().isBlank()
                    || !objeto.path("productosIds").isArray()) return Optional.empty();
            return Optional.of(json);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception ex) {
            log.warn("NVIDIA MiniMax no respondió con el formato esperado; se usará el respaldo del chatbot.");
            return Optional.empty();
        }
    }
}
