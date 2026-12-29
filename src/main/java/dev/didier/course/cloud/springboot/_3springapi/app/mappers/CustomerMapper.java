package dev.didier.course.cloud.springboot._3springapi.app.mappers;

import dev.didier.course.cloud.springboot._3springapi.app.dto.CustomerDto;
import dev.didier.course.cloud.springboot._3springapi.app.models.Customer;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {

    public CustomerDto toDto(Customer entity) {
        if (entity == null) {
            return null;
        }
        return new CustomerDto(entity.getId(), entity.getFirstName(), entity.getLastName(),
                entity.getEmail(), entity.getPhone(), entity.getAddress());
    }

    /** Nueva entidad a partir del DTO. El id no se copia: siempre lo asigna la base de datos. */
    public Customer toEntity(CustomerDto dto) {
        if (dto == null) {
            return null;
        }
        Customer entity = new Customer();
        updateEntity(entity, dto);
        return entity;
    }

    /** Copia los campos editables sobre una entidad existente (usado en update). */
    public void updateEntity(Customer entity, CustomerDto dto) {
        entity.setFirstName(dto.firstName());
        entity.setLastName(dto.lastName());
        entity.setEmail(dto.email());
        entity.setPhone(dto.phone());
        entity.setAddress(dto.address());
    }
}
