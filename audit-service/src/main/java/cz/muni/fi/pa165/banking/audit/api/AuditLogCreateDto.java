package cz.muni.fi.pa165.banking.audit.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class AuditLogCreateDto {

	@NotBlank(message = "Entity type is required")
    @Pattern(
        regexp = "^(ACCOUNT|TRANSACTION|CURRENCY|SYSTEM|USER|CARD|LOAN|CUSTOMER)$", 
        message = "Entity type must be one of the supported types: ACCOUNT, TRANSACTION, CURRENCY, SYSTEM, USER, CARD, LOAN, CUSTOMER"
    )
    private String entityType;

    @NotNull
    private Long entityId;

    @NotBlank
    private String action;

    @NotBlank
    private String performedBy;

    private String details;

	public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public Long getEntityId() { return entityId; }
    public void setEntityId(Long entityId) { this.entityId = entityId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
}
