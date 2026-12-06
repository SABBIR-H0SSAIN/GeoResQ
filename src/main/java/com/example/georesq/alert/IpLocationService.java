package com.example.georesq.alert;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class IpLocationService {
    private static final Duration TIMEOUT = Duration.ofSeconds(2);

    private final HttpClient http;
    private final JsonMapper json;

    public IpLocationService(JsonMapper json) {
        this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        this.json = json;
    }

    public Optional<Coordinates> locate(HttpServletRequest request) {
        String ip = extractClientIp(request);
        String url = isLoopbackOrPrivate(ip)
                ? "http://ip-api.com/json/?fields=status,lat,lon"
                : "http://ip-api.com/json/" + ip + "?fields=status,lat,lon";
        try {
            HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(url))
                    .timeout(TIMEOUT)
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return Optional.empty();
            }
            JsonNode root = json.readTree(response.body());
            if (!"success".equals(root.path("status").asString())) {
                return Optional.empty();
            }
            if (!root.hasNonNull("lat") || !root.hasNonNull("lon")) {
                return Optional.empty();
            }
            return Optional.of(new Coordinates(root.get("lat").asDouble(), root.get("lon").asDouble()));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].strip();
        }
        return request.getRemoteAddr();
    }

    private static boolean isLoopbackOrPrivate(String ip) {
        return ip == null || ip.isBlank()
                || "127.0.0.1".equals(ip)
                || "0:0:0:0:0:0:0:1".equals(ip)
                || "::1".equals(ip)
                || ip.startsWith("10.")
                || ip.startsWith("192.168.");
    }

    public record Coordinates(double latitude, double longitude) {
    }
}
