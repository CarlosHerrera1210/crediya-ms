package co.com.crediya.model.status.gateways;

import co.com.crediya.model.status.Status;

import java.util.Optional;

public interface StatusRepository {

    Optional<Status> findByName(String name);
}
