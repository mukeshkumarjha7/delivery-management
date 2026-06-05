package io.github.mukesh.deliverymanagement.common.exception;

public class ForbiddenException extends RuntimeException {

    public ForbiddenException() {
        super("Admin access required");
    }
}
