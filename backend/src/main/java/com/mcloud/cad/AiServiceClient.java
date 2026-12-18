package com.mcloud.cad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class AiServiceClient {

    private final RestClient restClient;
    private final String sharedSecret;

    public AiServiceClient(
            @Value("${mcloud.ai.service-url:http://localhost:8000}") String aiServiceUrl,
            @Value("${mcloud.ai.shared-secret:dev-ai-shared-secret}") String sharedSecret) {
        this.restClient = RestClient.builder().baseUrl(aiServiceUrl).build();
        this.sharedSecret = sharedSecret;
    }

    public CadAnalysisResult analyzeCad(String fileName, String s3Key) {
        try {
            var res = restClient.post()
                    .uri("/api/ai/cad/analyze")
                    .header("X-AI-Secret", sharedSecret)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("file_name", fileName, "s3_key", s3Key))
                    .retrieve()
                    .body(CadAnalysisResult.class);
            if (res != null) return res;
        } catch (Exception ignored) {
            // Fallback when Python AI service is not running locally
        }
        return new CadAnalysisResult("88.9 x 63.5 x 31.8 mm", "3.50 x 2.50 x 1.25 in", "fallback", null);
    }

    public DrawingExtractionResult extractDrawing(String fileName, String s3Key, String rawTextHint) {
        try {
            var res = restClient.post()
                    .uri("/api/ai/drawing/extract")
                    .header("X-AI-Secret", sharedSecret)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "file_name", fileName,
                            "s3_key", s3Key,
                            "raw_text_hint", rawTextHint != null ? rawTextHint : ""
                    ))
                    .retrieve()
                    .body(DrawingExtractionResult.class);
            if (res != null) return res;
        } catch (Exception ignored) {
            // Fallback when Python AI service is not running locally
        }
        return new DrawingExtractionResult(
                "ABS", "SPI-B2", "Standard", "Dimensional to Drawing",
                BigDecimal.valueOf(0.50), Map.of("mode", "offline-fallback"), "mock"
        );
    }

    public record CadAnalysisResult(String dims_mm, String dims_in, String processor_mode, String thumbnail_s3_key) {}

    public record DrawingExtractionResult(
            String material,
            String finish,
            String tolerance,
            String inspection,
            BigDecimal confidence,
            Map<String, Object> evidence,
            String mode
    ) {}
}
