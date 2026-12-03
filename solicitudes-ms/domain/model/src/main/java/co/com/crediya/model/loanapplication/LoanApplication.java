package co.com.crediya.model.loanapplication;

import co.com.crediya.model.loantype.LoanType;
import co.com.crediya.model.status.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A client's request for a loan (solicitud de préstamo).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class LoanApplication {
    private Long id;
    private String documentNumber;
    private BigDecimal amount;
    /** Loan term in months. */
    private Integer termMonths;
    private LoanType loanType;
    private Status status;
    private LocalDateTime createdAt;
}
