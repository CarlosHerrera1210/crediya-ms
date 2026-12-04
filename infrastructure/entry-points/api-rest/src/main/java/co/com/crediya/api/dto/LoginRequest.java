package co.com.crediya.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LoginRequest(
        @JsonProperty("correo_electronico") String email,
        @JsonProperty("clave") String password
) {
    @Override
    public String toString() {
        // Never log the password.
        return "LoginRequest[email=" + email + "]";
    }
}
