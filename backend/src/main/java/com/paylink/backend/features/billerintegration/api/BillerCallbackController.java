package com.paylink.backend.features.billerintegration.api;

import com.paylink.backend.features.billerintegration.application.BillerCallbackApplicationService;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/biller-callbacks")
public class BillerCallbackController {
    private final BillerCallbackApplicationService callbacks;
    public BillerCallbackController(BillerCallbackApplicationService callbacks) { this.callbacks=callbacks; }

    @PostMapping("/{billerCode}")
    public CallbackResponse callback(@PathVariable String billerCode,
            @RequestHeader(name="X-TopUpNet-Signature", required=false) String signature,
            @Valid @RequestBody CallbackRequest request) {
        var result = callbacks.handle(billerCode, signature, request.paymentReference(), request.state());
        return new CallbackResponse(result.state(), result.duplicate());
    }
    public record CallbackRequest(@NotBlank String paymentReference, @NotNull PaymentState state) {}
    public record CallbackResponse(String state, boolean duplicate) {}
}
