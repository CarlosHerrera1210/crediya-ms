package co.com.crediya.jpa;

import co.com.crediya.jpa.entity.StatusEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StatusJpaRepository extends JpaRepository<StatusEntity, Integer> {

    Optional<StatusEntity> findByName(String name);
}
