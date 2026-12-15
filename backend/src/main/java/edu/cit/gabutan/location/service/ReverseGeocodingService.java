package edu.cit.gabutan.location.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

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
            throw new IllegalStateException(
                    "Google Maps backend API key is not configured.");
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
                throw new IllegalStateException(
                        "Google Geocoding returned HTTP "
                                + response.statusCode() + "."
                );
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
                throw new IllegalStateException(
                        "Google returned no formatted address.");
            }

            return address;

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Address lookup was interrupted.", ex);

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Unable to communicate with Google Geocoding.", ex);
        }
    }
}