package co.com.crediya.model.loanapplication.gateways;

import co.com.crediya.model.loanapplication.LoanApplication;

public interface LoanApplicationRepository {

    LoanApplication save(LoanApplication loanApplication);
}
