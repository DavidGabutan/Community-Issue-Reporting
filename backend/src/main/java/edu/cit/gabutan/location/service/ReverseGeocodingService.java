package edu.cit.gabutan.location.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import edu.cit.gabutan.common.error.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class ReverseGeocodingService {

    private static final Logger log = LoggerFactory.getLogger(ReverseGeocodingService.class);

    @Value("${GOOGLE_MAPS_API_KEY:}")
    private String googleMapsApiKey;

    private final HttpClient httpClient;
    private final JsonMapper objectMapper;

    public ReverseGeocodingService(JsonMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String reverseGeocode(
            BigDecimal latitude,
            BigDecimal longitude) {

        if (googleMapsApiKey == null || googleMapsApiKey.isBlank()) {
            log.error("Google Geocoding API key is not configured.");
            throw new ExternalServiceException(
                    "Address lookup is not configured on the server.");
        }

        if (latitude == null
                || latitude.compareTo(BigDecimal.valueOf(-90)) < 0
                || latitude.compareTo(BigDecimal.valueOf(90)) > 0) {
            throw new IllegalArgumentException("Invalid latitude.");
        }

        if (longitude == null
                || longitude.compareTo(BigDecimal.valueOf(-180)) < 0
                || longitude.compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new IllegalArgumentException("Invalid longitude.");
        }

        String coordinates = latitude.stripTrailingZeros().toPlainString()
                + ","
                + longitude.stripTrailingZeros().toPlainString();

        String url = "https://geocode.googleapis.com/v4/geocode/location/"
                + coordinates
                + "?key="
                + URLEncoder.encode(
                        googleMapsApiKey,
                        StandardCharsets.UTF_8
                );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                log.warn("Google Geocoding returned HTTP {}.", response.statusCode());
                throw new ExternalServiceException("Google Geocoding request failed.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode results = root.path("results");

            if (!results.isArray() || results.isEmpty()) {
                throw new IllegalArgumentException(
                        "No address was found for the selected coordinates.");
            }

            String address = results.get(0)
                    .path("formattedAddress")
                    .stringValue("");

            if (address.isBlank()) {
                log.warn("Google Geocoding returned a result without a formatted address.");
                throw new ExternalServiceException("Google Geocoding returned an incomplete response.");
            }

            return address;

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Google Geocoding request was interrupted.", ex);
            throw new ExternalServiceException(
                    "Address lookup is temporarily unavailable.", ex);

        } catch (IOException ex) {
            log.warn("Google Geocoding request failed or timed out.", ex);
            throw new ExternalServiceException(
                    "Address lookup is temporarily unavailable.", ex);
        }
    }
}