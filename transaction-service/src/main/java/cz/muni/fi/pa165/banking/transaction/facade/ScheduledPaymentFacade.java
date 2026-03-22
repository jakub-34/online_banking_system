package cz.muni.fi.pa165.banking.transaction.facade;

import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentBasicViewDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentCreateDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.mappers.ScheduledPaymentMapper;
import cz.muni.fi.pa165.banking.transaction.service.ScheduledPaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ScheduledPaymentFacade {

    private final ScheduledPaymentService scheduledPaymentService;
    private final ScheduledPaymentMapper scheduledPaymentMapper;

    @Autowired
    public ScheduledPaymentFacade(ScheduledPaymentService scheduledPaymentService, ScheduledPaymentMapper scheduledPaymentMapper) {
        this.scheduledPaymentService = scheduledPaymentService;
        this.scheduledPaymentMapper = scheduledPaymentMapper;
    }

    public ScheduledPaymentDetailedViewDto create(ScheduledPaymentCreateDto dto) {
        ScheduledPayment scheduledPayment = scheduledPaymentMapper.mapToEntity(dto);
        ScheduledPayment created = scheduledPaymentService.createScheduledPayment(scheduledPayment);
        return scheduledPaymentMapper.mapToDetailedDto(created);
    }

    public ScheduledPaymentDetailedViewDto findById(Long id) {
        ScheduledPayment scheduledPayment = scheduledPaymentService.findById(id);
        return scheduledPaymentMapper.mapToDetailedDto(scheduledPayment);
    }

    public List<ScheduledPaymentBasicViewDto> findByAccountId(Long accountId) {
        List<ScheduledPayment> scheduledPayments = scheduledPaymentService.findByAccountId(accountId);
        return scheduledPaymentMapper.mapToBasicDtoList(scheduledPayments);
    }
}

