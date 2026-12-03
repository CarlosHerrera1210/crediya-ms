package co.com.crediya.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record LoanApplicationRequest(
        @JsonProperty("documento_identidad") String documentNumber,
        @JsonProperty("monto") BigDecimal amount,
        @JsonProperty("plazo") Integer termMonths,
        @JsonProperty("id_tipo_prestamo") Integer loanTypeId
) {
}
