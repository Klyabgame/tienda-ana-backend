package com.tiendaana.domain.exception;

public class ImageStorageException extends DomainException {

    public enum Reason {
        NOT_CONFIGURED,
        UNAUTHORIZED,
        QUOTA_EXCEEDED,
        UNAVAILABLE
    }

    private final Reason reason;

    public ImageStorageException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
