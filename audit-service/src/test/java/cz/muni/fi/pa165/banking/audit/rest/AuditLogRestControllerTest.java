package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AuditLogBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.facade.AuditLogFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogRestControllerTest {

    @Mock
    private AuditLogFacade auditLogFacade;

    @InjectMocks
    private AuditLogRestController auditLogRestController;

    @Test
    void createLog_shouldReturnCreatedWithDetailedDto() {
        AuditLogCreateDto createDto = new AuditLogCreateDto();
        createDto.setEntityType("TRANSACTION");
        createDto.setEntityId(1L);
        createDto.setAction("TRANSFER");
        createDto.setPerformedBy("user1");

        AuditLogDetailedViewDto detailedDto = new AuditLogDetailedViewDto();
        detailedDto.setId(10L);
        detailedDto.setEntityType("TRANSACTION");
        detailedDto.setEntityId(1L);
        detailedDto.setAction("TRANSFER");
        detailedDto.setPerformedBy("user1");
        detailedDto.setTimestamp(LocalDateTime.now());

        when(auditLogFacade.createAuditLog(createDto)).thenReturn(detailedDto);

        ResponseEntity<AuditLogDetailedViewDto> response = auditLogRestController.createLog(createDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(10L);
        assertThat(response.getBody().getEntityType()).isEqualTo("TRANSACTION");
        assertThat(response.getBody().getAction()).isEqualTo("TRANSFER");
        verify(auditLogFacade).createAuditLog(createDto);
    }

    @Test
    void getAllLogs_shouldReturnOkWithPage() {
        Pageable pageable = PageRequest.of(0, 50);

        AuditLogBasicViewDto dto1 = new AuditLogBasicViewDto();
        dto1.setId(1L);
        dto1.setEntityType("ACCOUNT");
        AuditLogBasicViewDto dto2 = new AuditLogBasicViewDto();
        dto2.setId(2L);
        dto2.setEntityType("TRANSACTION");

        Page<AuditLogBasicViewDto> page = new PageImpl<>(List.of(dto1, dto2), pageable, 2);

        when(auditLogFacade.getAllLogs(pageable)).thenReturn(page);

        ResponseEntity<Page<AuditLogBasicViewDto>> response = auditLogRestController.getAllLogs(pageable);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent()).containsExactly(dto1, dto2);
        assertThat(response.getBody().getTotalElements()).isEqualTo(2);
        verify(auditLogFacade).getAllLogs(pageable);
    }

    @Test
    void getLogById_shouldReturnOkWithDetailedDto() {
        AuditLogDetailedViewDto detailedDto = new AuditLogDetailedViewDto();
        detailedDto.setId(7L);
        detailedDto.setEntityType("ACCOUNT");
        detailedDto.setPerformedBy("admin");

        when(auditLogFacade.getLogById(7L)).thenReturn(detailedDto);

        ResponseEntity<AuditLogDetailedViewDto> response = auditLogRestController.getLogById(7L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(7L);
        assertThat(response.getBody().getPerformedBy()).isEqualTo("admin");
        verify(auditLogFacade).getLogById(7L);
    }

    @Test
    void getLogsByEntity_shouldReturnOkWithList() {
        AuditLogBasicViewDto dto = new AuditLogBasicViewDto();
        dto.setId(1L);
        dto.setEntityType("ACCOUNT");
        dto.setEntityId(42L);

        when(auditLogFacade.getLogsByEntity(42L, "ACCOUNT")).thenReturn(List.of(dto));

        ResponseEntity<List<AuditLogBasicViewDto>> response = auditLogRestController.getLogsByEntity("ACCOUNT", 42L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).getEntityId()).isEqualTo(42L);
        assertThat(response.getBody().get(0).getEntityType()).isEqualTo("ACCOUNT");
        // controller passes (entityType, entityId) but facade receives (entityId, entityType) — verify correct arg order
        verify(auditLogFacade).getLogsByEntity(42L, "ACCOUNT");
    }
}
