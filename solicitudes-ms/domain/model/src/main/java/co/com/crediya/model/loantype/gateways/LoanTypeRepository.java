package co.com.crediya.model.loantype.gateways;

import co.com.crediya.model.loantype.LoanType;

import java.util.Optional;

public interface LoanTypeRepository {

    Optional<LoanType> findById(Integer id);
}
