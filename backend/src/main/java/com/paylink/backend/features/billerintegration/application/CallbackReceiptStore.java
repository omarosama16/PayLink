package com.paylink.backend.features.billerintegration.application;

public interface CallbackReceiptStore {
    boolean exists(String billerCode, String paymentReference, String state);
    void record(String billerCode, String paymentReference, String state);
}
