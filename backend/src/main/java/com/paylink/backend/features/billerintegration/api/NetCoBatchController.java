package com.paylink.backend.features.billerintegration.api;

import com.paylink.backend.features.billerintegration.application.NetCoBatchService;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/biller-batches/netco")
public class NetCoBatchController {
    private final NetCoBatchService batches;

    public NetCoBatchController(NetCoBatchService batches) {
        this.batches = batches;
    }

    @GetMapping(produces = "text/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> export(@RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate batchDate = date == null ? LocalDate.now(ZoneId.of("Africa/Cairo")) : date;
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=netco-" + batchDate + ".csv")
            .contentType(new MediaType("text", "csv"))
            .body(batches.exportCsv(batchDate));
    }
}
