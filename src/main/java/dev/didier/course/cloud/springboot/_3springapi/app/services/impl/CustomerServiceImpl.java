package dev.didier.course.cloud.springboot._3springapi.app.services.impl;

import dev.didier.course.cloud.springboot._3springapi.app.dto.CustomerDto;
import dev.didier.course.cloud.springboot._3springapi.app.exceptions.DuplicateResourceException;
import dev.didier.course.cloud.springboot._3springapi.app.exceptions.ResourceNotFoundException;
import dev.didier.course.cloud.springboot._3springapi.app.mappers.CustomerMapper;
import dev.didier.course.cloud.springboot._3springapi.app.models.Customer;
import dev.didier.course.cloud.springboot._3springapi.app.repositories.CustomerRepository;
import dev.didier.course.cloud.springboot._3springapi.app.services.CustomerService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository repository;
    private final CustomerMapper mapper;

    public CustomerServiceImpl(CustomerRepository repository, CustomerMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<CustomerDto> findAll() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    @Override
    public CustomerDto findById(Long id) {
        return mapper.toDto(getOrThrow(id));
    }

    @Override
    @Transactional
    public CustomerDto create(CustomerDto dto) {
        if (repository.existsByEmailIgnoreCase(dto.email())) {
            throw new DuplicateResourceException("Customer", "email", dto.email());
        }
        return mapper.toDto(repository.save(mapper.toEntity(dto)));
    }

    @Override
    @Transactional
    public CustomerDto update(Long id, CustomerDto dto) {
        Customer entity = getOrThrow(id);
        boolean emailChanged = !entity.getEmail().equalsIgnoreCase(dto.email());
        if (emailChanged && repository.existsByEmailIgnoreCase(dto.email())) {
            throw new DuplicateResourceException("Customer", "email", dto.email());
        }
        mapper.updateEntity(entity, dto);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private Customer getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }
}
