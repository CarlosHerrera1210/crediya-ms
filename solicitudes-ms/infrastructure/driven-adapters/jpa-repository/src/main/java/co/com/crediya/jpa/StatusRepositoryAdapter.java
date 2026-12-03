package co.com.crediya.jpa;

import co.com.crediya.jpa.entity.StatusEntity;
import co.com.crediya.model.status.Status;
import co.com.crediya.model.status.gateways.StatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class StatusRepositoryAdapter implements StatusRepository {

    private final StatusJpaRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Status> findByName(String name) {
        return repository.findByName(name).map(StatusRepositoryAdapter::toDomain);
    }

    private static Status toDomain(StatusEntity entity) {
        return Status.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .build();
    }
}
