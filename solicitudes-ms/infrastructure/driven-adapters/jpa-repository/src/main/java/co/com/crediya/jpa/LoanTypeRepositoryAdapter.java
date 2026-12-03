package co.com.crediya.jpa;

import co.com.crediya.jpa.entity.LoanTypeEntity;
import co.com.crediya.model.loantype.LoanType;
import co.com.crediya.model.loantype.gateways.LoanTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class LoanTypeRepositoryAdapter implements LoanTypeRepository {

    private final LoanTypeJpaRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Optional<LoanType> findById(Integer id) {
        return repository.findById(id).map(LoanTypeRepositoryAdapter::toDomain);
    }

    private static LoanType toDomain(LoanTypeEntity entity) {
        return LoanType.builder()
                .id(entity.getId())
                .name(entity.getName())
                .minAmount(entity.getMinAmount())
                .maxAmount(entity.getMaxAmount())
                .interestRate(entity.getInterestRate())
                .automaticValidation(entity.getAutomaticValidation())
                .build();
    }
}
