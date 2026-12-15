package edu.cit.gabutan.report.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class SupabaseStorageService {

    private final String supabaseUrl;
    private final String serviceRoleKey;
    private final String bucketName;

    private final HttpClient httpClient;

    public SupabaseStorageService(
            @Value("${app.supabase.url}") String supabaseUrl,
            @Value("${app.supabase.service-role-key}") String serviceRoleKey,
            @Value("${app.supabase.storage.bucket}") String bucketName) {

        this.supabaseUrl = supabaseUrl.replaceAll("/+$", "");
        this.serviceRoleKey = serviceRoleKey;
        this.bucketName = bucketName;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String upload(
            String storagePath,
            byte[] fileBytes,
            String contentType) {

        String encodedPath = encodePath(storagePath);

        URI uri = URI.create(
                supabaseUrl
                + "/storage/v1/object/"
                + bucketName
                + "/"
                + encodedPath
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(30))
                .header("apikey", serviceRoleKey)
                .header("Authorization", "Bearer " + serviceRoleKey)
                .header("Content-Type", contentType)
                .header("x-upsert", "false")
                .POST(HttpRequest.BodyPublishers.ofByteArray(fileBytes))
                .build();

        try {
            HttpResponse<Void> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.discarding()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Supabase Storage upload failed. HTTP status: "
                        + response.statusCode()
                );
            }

            return storagePath;

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Storage upload was interrupted.", ex
            );

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Unable to communicate with Supabase Storage.", ex
            );
        }
    }

    public byte[] download(String storagePath) {

        String encodedPath = encodePath(storagePath);

        URI uri = URI.create(
                supabaseUrl
                + "/storage/v1/object/authenticated/"
                + bucketName
                + "/"
                + encodedPath
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(30))
                .header("apikey", serviceRoleKey)
                .header("Authorization", "Bearer " + serviceRoleKey)
                .GET()
                .build();

        try {
            HttpResponse<byte[]> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofByteArray()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Supabase Storage download failed. HTTP status: "
                        + response.statusCode()
                );
            }

            return response.body();

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Storage download was interrupted.", ex
            );

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Unable to retrieve the stored image.", ex
            );
        }
    }

    private String encodePath(String path) {

        return java.util.Arrays.stream(path.split("/"))
                .map(segment -> URLEncoder.encode(
                        segment,
                        StandardCharsets.UTF_8
                ).replace("+", "%20"))
                .collect(java.util.stream.Collectors.joining("/"));
    }
    public void delete(String storagePath) {

        String encodedPath = encodePath(storagePath);
    
        URI uri = URI.create(
                supabaseUrl
                + "/storage/v1/object/"
                + bucketName
                + "/"
                + encodedPath
        );
    
        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(30))
                .header("apikey", serviceRoleKey)
                .header("Authorization", "Bearer " + serviceRoleKey)
                .DELETE()
                .build();
    
        try {
            HttpResponse<Void> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.discarding()
            );
    
            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Supabase Storage deletion failed. HTTP status: "
                        + response.statusCode()
                );
            }
    
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Storage deletion was interrupted.", ex
            );
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Unable to delete the stored image.", ex
            );
        }
    }
}