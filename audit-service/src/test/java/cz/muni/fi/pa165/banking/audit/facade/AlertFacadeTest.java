package cz.muni.fi.pa165.banking.audit.facade;

import cz.muni.fi.pa165.banking.audit.api.AlertBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AlertDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.audit.mappers.AlertMapper;
import cz.muni.fi.pa165.banking.audit.service.AlertService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertFacadeTest {

    @Mock
    private AlertService alertService;

    @Mock
    private AlertMapper alertMapper;

    @InjectMocks
    private AlertFacade alertFacade;

    @Test
    void getAllAlerts_shouldReturnMappedDtoList() {
        Alert alert1 = new Alert();
        alert1.setId(1L);
        Alert alert2 = new Alert();
        alert2.setId(2L);
        List<Alert> alerts = List.of(alert1, alert2);

        AlertBasicViewDto dto1 = new AlertBasicViewDto();
        dto1.setId(1L);
        AlertBasicViewDto dto2 = new AlertBasicViewDto();
        dto2.setId(2L);
        List<AlertBasicViewDto> dtos = List.of(dto1, dto2);

        when(alertService.findAllAlerts()).thenReturn(alerts);
        when(alertMapper.mapToBasicDtoList(alerts)).thenReturn(dtos);

        List<AlertBasicViewDto> result = alertFacade.getAllAlerts();

        assertThat(result).hasSize(2);
        assertThat(result).containsExactly(dto1, dto2);
        verify(alertService).findAllAlerts();
        verify(alertMapper).mapToBasicDtoList(alerts);
    }

    @Test
    void getAllAlerts_shouldReturnEmptyListWhenNoAlerts() {
        when(alertService.findAllAlerts()).thenReturn(Collections.emptyList());
        when(alertMapper.mapToBasicDtoList(Collections.emptyList())).thenReturn(Collections.emptyList());

        List<AlertBasicViewDto> result = alertFacade.getAllAlerts();

        assertThat(result).isEmpty();
        verify(alertService).findAllAlerts();
    }

    @Test
    void getAlertsByStatus_shouldReturnFilteredMappedDtos() {
        Alert openAlert = new Alert();
        openAlert.setId(1L);
        openAlert.setStatus(AlertStatus.OPEN);
        List<Alert> alerts = List.of(openAlert);

        AlertBasicViewDto dto = new AlertBasicViewDto();
        dto.setId(1L);
        dto.setStatus(AlertStatus.OPEN);
        List<AlertBasicViewDto> dtos = List.of(dto);

        when(alertService.findAlertsByStatus(AlertStatus.OPEN)).thenReturn(alerts);
        when(alertMapper.mapToBasicDtoList(alerts)).thenReturn(dtos);

        List<AlertBasicViewDto> result = alertFacade.getAlertsByStatus(AlertStatus.OPEN);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(AlertStatus.OPEN);
        verify(alertService).findAlertsByStatus(AlertStatus.OPEN);
        verify(alertMapper).mapToBasicDtoList(alerts);
    }

    @Test
    void resolveAlert_shouldReturnDetailedDtoAfterResolving() {
        Alert resolvedAlert = new Alert();
        resolvedAlert.setId(5L);
        resolvedAlert.setStatus(AlertStatus.RESOLVED);
        resolvedAlert.setSeverity(AlertSeverity.HIGH);
        resolvedAlert.setRuleType("HIGH_VELOCITY_ACTIVITY");

        AlertDetailedViewDto detailedDto = new AlertDetailedViewDto();
        detailedDto.setId(5L);
        detailedDto.setStatus(AlertStatus.RESOLVED);
        detailedDto.setSeverity(AlertSeverity.HIGH);
        detailedDto.setRuleType("HIGH_VELOCITY_ACTIVITY");

        when(alertService.resolveAlert(5L)).thenReturn(resolvedAlert);
        when(alertMapper.mapToDetailedDto(resolvedAlert)).thenReturn(detailedDto);

        AlertDetailedViewDto result = alertFacade.resolveAlert(5L);

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getStatus()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(result.getRuleType()).isEqualTo("HIGH_VELOCITY_ACTIVITY");
        verify(alertService).resolveAlert(5L);
        verify(alertMapper).mapToDetailedDto(resolvedAlert);
    }

    @Test
    void resolveAlert_shouldPropagateExceptionWhenNotFound() {
        when(alertService.resolveAlert(99L))
                .thenThrow(new ResourceNotFoundException("Alert with ID 99 not found"));

        assertThatThrownBy(() -> alertFacade.resolveAlert(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(alertMapper, never()).mapToDetailedDto(any());
    }
}
