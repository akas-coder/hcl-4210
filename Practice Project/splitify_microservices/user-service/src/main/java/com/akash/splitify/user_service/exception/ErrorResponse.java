package com.akash.splitify.user_service.exception;

public class ErrorResponse {
    int status;
    String message;
    ErrorResponse(int status, String message) {
        this.status = status;
        this.message=message;
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
