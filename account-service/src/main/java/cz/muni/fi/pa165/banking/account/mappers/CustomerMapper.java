package cz.muni.fi.pa165.banking.account.mappers;

import cz.muni.fi.pa165.banking.account.api.CustomerBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.CustomerCreateDto;
import cz.muni.fi.pa165.banking.account.api.CustomerDetailedViewDto;
import cz.muni.fi.pa165.banking.account.data.model.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = BankAccountMapper.class)
public interface CustomerMapper {

    CustomerBasicViewDto mapToBasicDto(Customer customer);

    CustomerDetailedViewDto mapToDetailedDto(Customer customer);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "accounts", ignore = true)
    Customer mapToEntity(CustomerCreateDto dto);

    List<CustomerBasicViewDto> mapToBasicDtoList(List<Customer> customers);
}
