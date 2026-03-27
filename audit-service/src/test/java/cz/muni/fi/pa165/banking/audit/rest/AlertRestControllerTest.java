package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AlertBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AlertDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.facade.AlertFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertRestControllerTest {

    @Mock
    private AlertFacade alertFacade;

    @InjectMocks
    private AlertRestController alertRestController;

    @Test
    void getAllAlerts_shouldReturnOkWithList() {
        AlertBasicViewDto dto1 = new AlertBasicViewDto();
        dto1.setId(1L);
        dto1.setStatus(AlertStatus.OPEN);
        AlertBasicViewDto dto2 = new AlertBasicViewDto();
        dto2.setId(2L);
        dto2.setStatus(AlertStatus.RESOLVED);

        when(alertFacade.getAllAlerts()).thenReturn(List.of(dto1, dto2));

        ResponseEntity<List<AlertBasicViewDto>> response = alertRestController.getAllAlerts();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody()).containsExactly(dto1, dto2);
        verify(alertFacade).getAllAlerts();
    }

    @Test
    void getAlertsByStatus_shouldReturnOkWithFilteredList() {
        AlertBasicViewDto dto = new AlertBasicViewDto();
        dto.setId(3L);
        dto.setStatus(AlertStatus.OPEN);
        dto.setSeverity(AlertSeverity.HIGH);

        when(alertFacade.getAlertsByStatus(AlertStatus.OPEN)).thenReturn(List.of(dto));

        ResponseEntity<List<AlertBasicViewDto>> response = alertRestController.getAlertsByStatus(AlertStatus.OPEN);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).getStatus()).isEqualTo(AlertStatus.OPEN);
        verify(alertFacade).getAlertsByStatus(AlertStatus.OPEN);
    }

    @Test
    void resolveAlert_shouldReturnOkWithDetailedDto() {
        AlertDetailedViewDto detailedDto = new AlertDetailedViewDto();
        detailedDto.setId(5L);
        detailedDto.setStatus(AlertStatus.RESOLVED);
        detailedDto.setSeverity(AlertSeverity.LOW);
        detailedDto.setRuleType("NIGHT_TIME_ACTIVITY");

        when(alertFacade.resolveAlert(5L)).thenReturn(detailedDto);

        ResponseEntity<AlertDetailedViewDto> response = alertRestController.resolveAlert(5L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(5L);
        assertThat(response.getBody().getStatus()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(response.getBody().getRuleType()).isEqualTo("NIGHT_TIME_ACTIVITY");
        verify(alertFacade).resolveAlert(5L);
    }
}
