package cz.muni.fi.pa165.banking.transaction.mappers;

import cz.muni.fi.pa165.banking.transaction.api.*;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TransactionMapper {

    TransactionBasicViewDto mapToBasicDto(Transaction transaction);

    TransactionDetailedViewDto mapToDetailedDto(Transaction transaction);

    List<TransactionBasicViewDto> mapToBasicDtoList(List<Transaction> transactions);
}

