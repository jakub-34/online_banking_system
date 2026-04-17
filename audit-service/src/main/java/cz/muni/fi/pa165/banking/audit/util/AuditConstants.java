package cz.muni.fi.pa165.banking.audit.util;

public final class AuditConstants {
    
    private AuditConstants() {
    }

    public static final String ENTITY_ACCOUNT = "ACCOUNT";
    public static final String ENTITY_TRANSACTION = "TRANSACTION";
    
    // We may move this value to application.yml in the future
    public static final int HIGH_VELOCITY_ACTIVITY_THRESHOLD = 3; 
}