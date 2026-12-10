package com.bancosabana.withdrawals.api;

import java.util.List;

public class ApiException extends RuntimeException {

    private final int status;
    private final String code;
    private final List<FieldIssue> fields;

    public ApiException(int status, String code, String message) {
        this(status, code, message, List.of());
    }

    public ApiException(int status, String code, String message, List<FieldIssue> fields) {
        super(message);
        this.status = status;
        this.code = code;
        this.fields = fields == null ? List.of() : List.copyOf(fields);
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    public List<FieldIssue> fields() {
        return fields;
    }
}
