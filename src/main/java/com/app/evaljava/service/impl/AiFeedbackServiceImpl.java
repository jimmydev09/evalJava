package com.app.evaljava.service.impl;

import com.app.evaljava.dto.AiFeedbackResponseDTO;
import com.app.evaljava.exception.AiUnavailableException;
import com.app.evaljava.model.Submission;
import com.app.evaljava.repository.SubmissionRepository;
import com.app.evaljava.service.interfaces.AiFeedbackService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AiFeedbackServiceImpl implements AiFeedbackService {

    private final SubmissionRepository submissionRepository;
    private final WebClient ollamaClient;
    private final ObjectMapper mapper = new ObjectMapper();

    private static final Pattern JSON_PATTERN = Pattern.compile("\\{.*\\}", Pattern.DOTALL);

    public AiFeedbackServiceImpl(
            SubmissionRepository submissionRepository,
            @Qualifier("ollamaClient") WebClient ollamaClient
    ) {
        this.submissionRepository = submissionRepository;
        this.ollamaClient = ollamaClient;
    }

    @Override
    public AiFeedbackResponseDTO suggestForSubmission(Long submissionId, String model) {
        Submission s = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Entrega no encontrada"));

        String titulo    = Objects.toString(s.getExam().getTitle(), "");
        String enunciado = Objects.toString(s.getExam().getDescription(), "");
        String codigo    = Objects.toString(s.getRespuesta(), "");
        String salida    = Objects.toString(s.getResultado(), "");


        enunciado = truncate(enunciado, 6000);
        codigo    = truncate(codigo,    8000);
        salida    = truncate(salida,    4000);

        String prompt = """
                Eres un profesor de programación. Recibirás:
                - Título del examen
                - Enunciado/Descripción
                - Código fuente del alumno
                - Salida/Resultado

                Debes devolver SOLO un JSON (una sola línea) con esta forma:
                {"nota": <número de 0 a 20>, "comentario": "<feedback conciso en español>"}

                Título: %s
                Enunciado: %s
                Código:
                %s

                Salida:
                %s
                """.formatted(titulo, enunciado, codigo, salida);

        String modelName = (model == null || model.isBlank()) ? "llama3.1:8b" : model;


        Map<String, Object> body = Map.of(
                "model", modelName,
                "prompt", prompt,
                "stream", false,
                "keep_alive", "30m",
                "options", Map.of(
                        "num_predict", 256,
                        "num_ctx", 4096,
                        "temperature", 0.2
                )
        );

        try {
            String json = ollamaClient.post()
                    .uri("/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> h.setAccept(List.of(MediaType.APPLICATION_JSON)))
                    .bodyValue(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, cr ->
                            cr.bodyToMono(String.class).defaultIfEmpty("")
                                    .flatMap(msg -> reactor.core.publisher.Mono.error(
                                            new AiUnavailableException("Ollama error " + cr.statusCode() + ": " + msg)
                                    )))
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(120))
                    .retryWhen(Retry.backoff(2, Duration.ofMillis(300))
                            .filter(t -> t instanceof WebClientRequestException))
                    .block();

            if (json == null) throw new AiUnavailableException("Respuesta vacía de Ollama");


            String raw = mapper.readTree(json).path("response").asText(null);
            if (raw == null) throw new AiUnavailableException("No se encontró el campo 'response' en la respuesta de Ollama");


            String jsonOnly = extractJson(raw);

            Double notaSugerida = null;
            String comentarioIA = "No hubo respuesta utilizable de la IA.";

            try {
                JsonNode node = mapper.readTree(jsonOnly);
                if (node.has("nota"))       notaSugerida = node.get("nota").asDouble();
                if (node.has("comentario")) comentarioIA = node.get("comentario").asText();
            } catch (Exception parseEx) {

                comentarioIA = truncate(raw, 1500);
            }

            AiFeedbackResponseDTO out = new AiFeedbackResponseDTO();
            out.setNotaSugerida(notaSugerida);
            out.setComentarioIA(comentarioIA);
            return out;

        } catch (WebClientRequestException e) {

            throw new AiUnavailableException("Ollama no disponible o conexión cerrada: " + e.getMessage());
        } catch (AiUnavailableException e) {
            throw e;
        } catch (Exception e) {
            throw new AiUnavailableException("Fallo generando feedback IA: " + e.getMessage());
        }
    }

    private static String extractJson(String raw) {
        Matcher m = JSON_PATTERN.matcher(raw);
        return m.find() ? m.group() : raw;
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
