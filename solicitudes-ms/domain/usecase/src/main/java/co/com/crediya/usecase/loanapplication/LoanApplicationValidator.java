package co.com.crediya.usecase.loanapplication;

import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.loanapplication.LoanApplication;
import co.com.crediya.model.loantype.LoanType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Validations applied to the client and loan data of a loan application.
 */
final class LoanApplicationValidator {

    static final int MAX_DOCUMENT_LENGTH = 20;

    private LoanApplicationValidator() {
    }

    /**
     * Required fields and basic formats, checked before touching any repository.
     */
    static void validateFields(LoanApplication application) {
        List<String> errors = new ArrayList<>();

        String document = application.getDocumentNumber();
        if (document == null || document.isBlank()) {
            errors.add("El campo documento_identidad es obligatorio");
        } else if (document.length() > MAX_DOCUMENT_LENGTH) {
            errors.add("El campo documento_identidad no puede tener más de " + MAX_DOCUMENT_LENGTH + " caracteres");
        }

        if (application.getAmount() == null) {
            errors.add("El campo monto es obligatorio");
        } else if (application.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("El campo monto debe ser mayor a 0");
        }

        if (application.getTermMonths() == null) {
            errors.add("El campo plazo es obligatorio");
        } else if (application.getTermMonths() <= 0) {
            errors.add("El campo plazo debe ser un número de meses mayor a 0");
        }

        if (application.getLoanType() == null || application.getLoanType().getId() == null) {
            errors.add("El campo id_tipo_prestamo es obligatorio");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    /**
     * The requested amount must be within the limits of the selected loan type.
     */
    static void validateAmountForLoanType(BigDecimal amount, LoanType loanType) {
        boolean belowMin = loanType.getMinAmount() != null && amount.compareTo(loanType.getMinAmount()) < 0;
        boolean aboveMax = loanType.getMaxAmount() != null && amount.compareTo(loanType.getMaxAmount()) > 0;
        if (belowMin || aboveMax) {
            throw new ValidationException(List.of(
                    "El campo monto debe estar entre " + loanType.getMinAmount().toPlainString()
                            + " y " + loanType.getMaxAmount().toPlainString()
                            + " para el tipo de préstamo " + loanType.getName()));
        }
    }
}
