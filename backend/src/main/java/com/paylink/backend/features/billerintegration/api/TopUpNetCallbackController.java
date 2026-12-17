package com.paylink.backend.features.billerintegration.api;

import com.paylink.backend.features.billerintegration.domain.BillerCallback;
import com.paylink.backend.features.billerintegration.infrastructure.adapter.TopUpNetAdapter;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/biller-callbacks/topupnet")
public class TopUpNetCallbackController {
    private final TopUpNetAdapter adapter;
    private final String callbackSecret;

    public TopUpNetCallbackController(TopUpNetAdapter adapter,
        @Value("${paylink.billers.topupnet.callback-secret:local-dev-topup-secret}") String callbackSecret) {
        this.adapter = adapter; this.callbackSecret = callbackSecret;
    }

    @PostMapping
    public void receive(@RequestHeader("X-Biller-Secret") String suppliedSecret,
                        @Valid @RequestBody TopUpNetCallbackRequest request) {
        if (!MessageDigest.isEqual(callbackSecret.getBytes(StandardCharsets.UTF_8),
            suppliedSecret.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid biller callback secret");
        adapter.handleCallback(new BillerCallback(request.paymentReference(), request.state(),
            request.occurredAt(), request.message()));
    }
}
