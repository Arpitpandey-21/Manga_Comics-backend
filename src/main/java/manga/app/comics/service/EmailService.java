package manga.app.comics.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    private static final String BREVO_EMAIL_API_URL = "https://api.brevo.com/v3/smtp/email";
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(10);

    private final RestClient restClient;
    private final String brevoApiKey;
    private final String senderEmail;
    private final String senderName;

    public EmailService(
            @Value("${brevo.api.key:}") String brevoApiKey,
            @Value("${brevo.sender.email:arpitpandit892855@gmail.com}") String senderEmail,
            @Value("${brevo.sender.name:${APP_MAIL_FROM_NAME:FlipLeaf}}") String senderName) {
        this.brevoApiKey = brevoApiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(HTTP_TIMEOUT);
        requestFactory.setReadTimeout(HTTP_TIMEOUT);

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public void sendSimpleMail(String toMail, String subject, String body) {
        if (brevoApiKey == null || brevoApiKey.isBlank()) {
            logger.error("Brevo API key is blank; cannot send email to {}", toMail);
            throw new IllegalStateException("Brevo API key is not configured");
        }
        if (senderEmail == null || senderEmail.isBlank()) {
            logger.error("Brevo sender email is blank; cannot send email to {}", toMail);
            throw new IllegalStateException("Brevo sender email is not configured");
        }

        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", senderName, "email", senderEmail),
                "to", List.of(Map.of("email", toMail)),
                "subject", subject,
                "textContent", body);

        try {
            restClient.post()
                    .uri(BREVO_EMAIL_API_URL)
                    .header("api-key", brevoApiKey)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .exchange((request, response) -> {
                        if (response.getStatusCode().isError()) {
                            String responseBody = new String(
                                    response.getBody().readAllBytes(), StandardCharsets.UTF_8);
                            int statusCode = response.getStatusCode().value();
                            logger.error(
                                    "Brevo API request failed for {} with HTTP status {} and body: {}",
                                    toMail, statusCode, responseBody);
                            throw new IllegalStateException(
                                    "Failed to send email via Brevo (HTTP " + statusCode + "): " + responseBody);
                        }
                        return null;
                    });
            logger.info("Email successfully sent via Brevo to {}", toMail);
        } catch (RestClientException e) {
            logger.error("Failed to call Brevo API for {}", toMail, e);
            throw new IllegalStateException("Failed to send email via Brevo: " + e.getMessage(), e);
        }
    }
}