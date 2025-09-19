package com.docgen.docgen_cli.exception;

public class DocGenException extends Exception {
    public DocGenException(String message) {
        super(message);
    }

    public DocGenException(String message, Throwable cause) {
        super(message, cause);
    }
}
