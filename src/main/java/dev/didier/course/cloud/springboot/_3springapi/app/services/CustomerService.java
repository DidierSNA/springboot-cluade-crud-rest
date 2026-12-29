package dev.didier.course.cloud.springboot._3springapi.app.services;

import dev.didier.course.cloud.springboot._3springapi.app.dto.CustomerDto;
import java.util.List;

public interface CustomerService {

    List<CustomerDto> findAll();

    CustomerDto findById(Long id);

    CustomerDto create(CustomerDto dto);

    CustomerDto update(Long id, CustomerDto dto);

    void delete(Long id);
}
