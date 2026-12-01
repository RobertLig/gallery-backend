package com.robert.gallery.api.error;

import jakarta.ws.rs.core.Response;

public class DomainException extends RuntimeException {

    private final Response.Status status;
    private final String messageKey;
    private final String detail;

    public DomainException(Response.Status status, String messageKey) {
        this(status, messageKey, null);
    }

    public DomainException(Response.Status status, String messageKey, String detail) {
        super(messageKey);
        this.status = status;
        this.messageKey = messageKey;
        this.detail = detail;
    }

    public Response.Status getStatus() {
        return status;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getDetail() {
        return detail;
    }
}
