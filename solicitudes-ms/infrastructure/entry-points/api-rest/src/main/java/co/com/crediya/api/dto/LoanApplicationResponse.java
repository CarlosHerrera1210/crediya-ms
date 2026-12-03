package co.com.crediya.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LoanApplicationResponse(
        @JsonProperty("id_solicitud") Long id,
        @JsonProperty("documento_identidad") String documentNumber,
        @JsonProperty("monto") BigDecimal amount,
        @JsonProperty("plazo") Integer termMonths,
        @JsonProperty("id_tipo_prestamo") Integer loanTypeId,
        @JsonProperty("tipo_prestamo") String loanTypeName,
        @JsonProperty("estado") String status,
        @JsonProperty("fecha_creacion") LocalDateTime createdAt
) {
}
