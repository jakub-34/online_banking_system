package cz.muni.fi.pa165.banking.currency.integration.dto;

public class AuditLogMessage {

    private String entityType;
    private Long entityId;
    private String action;
    private String performedBy;
    private String details;

    public AuditLogMessage() {}

    public AuditLogMessage(String entityType, Long entityId, String action,
                           String performedBy, String details) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.performedBy = performedBy;
        this.details = details;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public String getAction() {
        return action;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    public String getDetails() {
        return details;
    }
}
