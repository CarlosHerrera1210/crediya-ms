package co.com.crediya.api.mapper;

import co.com.crediya.api.dto.LoanApplicationRequest;
import co.com.crediya.api.dto.LoanApplicationResponse;
import co.com.crediya.model.loanapplication.LoanApplication;
import co.com.crediya.model.loantype.LoanType;

public final class LoanApplicationDtoMapper {

    private LoanApplicationDtoMapper() {
    }

    public static LoanApplication toDomain(LoanApplicationRequest request) {
        return LoanApplication.builder()
                .documentNumber(request.documentNumber())
                .amount(request.amount())
                .termMonths(request.termMonths())
                .loanType(request.loanTypeId() == null ? null : LoanType.builder().id(request.loanTypeId()).build())
                .build();
    }

    public static LoanApplicationResponse toResponse(LoanApplication application) {
        return new LoanApplicationResponse(
                application.getId(),
                application.getDocumentNumber(),
                application.getAmount(),
                application.getTermMonths(),
                application.getLoanType() == null ? null : application.getLoanType().getId(),
                application.getLoanType() == null ? null : application.getLoanType().getName(),
                application.getStatus() == null ? null : application.getStatus().getName(),
                application.getCreatedAt());
    }
}
