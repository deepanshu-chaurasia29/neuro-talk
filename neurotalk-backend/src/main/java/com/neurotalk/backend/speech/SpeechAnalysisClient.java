package com.neurotalk.backend.speech;

import com.google.gson.Gson;
import com.neurotalk.backend.common.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class SpeechAnalysisClient {
    private final RestClient restClient;
    private final Gson gson = new Gson();

    public SpeechAnalysisClient(
            @Value("${neurotalk.speech.base-url:http://localhost:8000}") String baseUrl,
            @Value("${neurotalk.speech.connect-timeout-seconds:5}") long connectTimeout,
            @Value("${neurotalk.speech.read-timeout-seconds:180}") long readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(connectTimeout)).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(readTimeout));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    public SpeechAnalysisData analyze(byte[] audioBytes, String filename, String contentType) {
        try {
            MultipartBodyBuilder multipart = new MultipartBodyBuilder();
            MediaType mediaType;
            try { mediaType = MediaType.parseMediaType(contentType == null ? "audio/webm" : contentType); }
            catch (RuntimeException ignored) { mediaType = MediaType.APPLICATION_OCTET_STREAM; }
            ByteArrayResource resource = new ByteArrayResource(audioBytes) {
                @Override public String getFilename() { return filename; }
            };
            multipart.part("file", resource).filename(filename).contentType(mediaType);
            String json = restClient.post()
                    .uri("/analyze")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(multipart.build())
                    .retrieve()
                    .body(String.class);
            SpeechAnalysisData result = gson.fromJson(json, SpeechAnalysisData.class);
            if (result == null || result.transcript() == null || result.transcript().isBlank()) {
                throw new IllegalStateException("The speech service returned an empty transcript.");
            }
            return result;
        } catch (Exception exception) {
            throw DomainException.badGateway("SPEECH_SERVICE_UNAVAILABLE",
                    "Audio analysis failed. Start the NeuroTalk speech-service and try again.");
        }
    }
}
