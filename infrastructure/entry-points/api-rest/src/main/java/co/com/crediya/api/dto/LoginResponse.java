package co.com.crediya.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LoginResponse(
        @JsonProperty("token") String token,
        @JsonProperty("tipo_token") String tokenType,
        @JsonProperty("expira_en_segundos") long expiresInSeconds,
        @JsonProperty("correo_electronico") String email,
        @JsonProperty("rol") String role
) {
}
