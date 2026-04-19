package cz.muni.fi.pa165.banking.account.mappers;

import cz.muni.fi.pa165.banking.account.api.BankAccountBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountCreateDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountDetailedViewDto;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface BankAccountMapper {

    BankAccountBasicViewDto mapToBasicDto(BankAccount bankAccount);

    @Mapping(source = "customer.id", target = "customerId")
    BankAccountDetailedViewDto mapToDetailedDto(BankAccount bankAccount);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "accountNumber", ignore = true)
    @Mapping(target = "balance", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "customer", ignore = true)
    BankAccount mapToEntity(BankAccountCreateDto dto);

    List<BankAccountBasicViewDto> mapToBasicDtoList(List<BankAccount> bankAccounts);
}
