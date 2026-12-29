package dev.didier.course.cloud.springboot._3springapi.app.repositories;

import dev.didier.course.cloud.springboot._3springapi.app.models.Customer;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
