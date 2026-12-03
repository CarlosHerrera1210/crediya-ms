package co.com.crediya.model.loantype;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * A loan product offered by CrediYa (tipo de préstamo).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class LoanType {
    private Integer id;
    private String name;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    /** Annual interest rate, as a percentage. */
    private BigDecimal interestRate;
    private Boolean automaticValidation;
}
