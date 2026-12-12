package com.paylink.backend.shared.exception;

public class FeatureNotImplementedException extends RuntimeException {
    public FeatureNotImplementedException(String feature) {
        super(feature + " is not implemented yet");
    }
}
