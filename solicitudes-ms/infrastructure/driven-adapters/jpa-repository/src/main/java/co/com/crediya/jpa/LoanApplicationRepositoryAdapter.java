package co.com.crediya.jpa;

import co.com.crediya.jpa.entity.LoanApplicationEntity;
import co.com.crediya.model.loanapplication.LoanApplication;
import co.com.crediya.model.loanapplication.gateways.LoanApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Repository
@RequiredArgsConstructor
public class LoanApplicationRepositoryAdapter implements LoanApplicationRepository {

    private final LoanApplicationJpaRepository repository;

    @Override
    @Transactional
    public LoanApplication save(LoanApplication application) {
        log.debug("Persistiendo solicitud para el documento {}", application.getDocumentNumber());
        LoanApplicationEntity saved = repository.saveAndFlush(toEntity(application));
        log.debug("Solicitud persistida con id {}", saved.getId());
        return application.toBuilder()
                .id(saved.getId())
                .createdAt(saved.getCreatedAt())
                .build();
    }

    private static LoanApplicationEntity toEntity(LoanApplication application) {
        return LoanApplicationEntity.builder()
                .id(application.getId())
                .documentNumber(application.getDocumentNumber())
                .amount(application.getAmount())
                .termMonths(application.getTermMonths())
                .loanTypeId(application.getLoanType().getId())
                .statusId(application.getStatus().getId())
                .build();
    }
}
