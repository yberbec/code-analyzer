package com.codeanalyzer;

/** A user-facing error: Main prints the message and exits with status 1. */
public class AnalyzerException extends RuntimeException {

    public AnalyzerException(String message) {
        super(message);
    }
}
