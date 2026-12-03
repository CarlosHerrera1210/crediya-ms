package co.com.crediya.jpa;

import co.com.crediya.jpa.entity.LoanTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanTypeJpaRepository extends JpaRepository<LoanTypeEntity, Integer> {
}
