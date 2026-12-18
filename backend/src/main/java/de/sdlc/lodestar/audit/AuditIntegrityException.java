package de.sdlc.lodestar.audit;

public class AuditIntegrityException extends RuntimeException {
    public AuditIntegrityException() {
        super("Audit hash chain verification failed");
    }
}
