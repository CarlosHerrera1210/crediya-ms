package co.com.crediya.jpa;

import co.com.crediya.jpa.entity.LoanApplicationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanApplicationJpaRepository extends JpaRepository<LoanApplicationEntity, Long> {
}
