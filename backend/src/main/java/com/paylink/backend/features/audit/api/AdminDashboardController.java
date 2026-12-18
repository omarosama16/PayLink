package com.paylink.backend.features.audit.api;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.audit.infrastructure.persistence.AuditLogEntity;
import com.paylink.backend.features.audit.infrastructure.persistence.AuditLogJpaRepository;
import com.paylink.backend.shared.security.ActorIdentity;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {
    private static final UUID PLATFORM_CUSTOMER_ID = UUID.fromString("00000000-0000-0000-0000-000000000099");
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Cairo");
    private final JdbcTemplate jdbc;
    private final AuditRecorder audit;
    private final AuditLogJpaRepository auditLogs;

    public AdminDashboardController(JdbcTemplate jdbc, AuditRecorder audit, AuditLogJpaRepository auditLogs) {
        this.jdbc = jdbc; this.audit = audit; this.auditLogs = auditLogs;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public DashboardResponse dashboard(Authentication authentication) {
        LocalDate date = LocalDate.now(BUSINESS_ZONE);
        Instant from = date.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant until = date.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        audit.record(new AuditLog(UUID.randomUUID(), ActorIdentity.id(authentication), "ADMIN",
            "ADMIN_PLATFORM_DASHBOARD_VIEWED", "PlatformDashboard", null,
            "Viewed platform-wide operational metrics", Instant.now()));

        Map<String, Long> paymentStates = new LinkedHashMap<>();
        List<Map.Entry<String, Long>> paymentStateRows = jdbc.query(
            "select current_state, count(*) from payments where created_at >= ? and created_at < ? group by current_state order by current_state",
            (result, rowNumber) -> Map.entry(result.getString(1), result.getLong(2)),
            Timestamp.from(from), Timestamp.from(until));
        paymentStateRows.forEach(row -> paymentStates.put(row.getKey(), row.getValue()));

        Summary summary = new Summary(date,
            count("select count(*) from customers c where c.id <> ? and not exists (select 1 from agents a where a.customer_id = c.id)", PLATFORM_CUSTOMER_ID),
            count("select count(*) from agents"),
            count("select count(*) from agents where active = true"),
            count("select count(*) from billers where active = true"),
            count("select count(*) from services where active = true"),
            count("select count(*) from payments where created_at >= ? and created_at < ?", Timestamp.from(from), Timestamp.from(until)),
            count("select count(*) from payments where current_state = 'Completed' and created_at >= ? and created_at < ?", Timestamp.from(from), Timestamp.from(until)),
            decimal("select coalesce(sum(total_amount), 0) from payments where current_state = 'Completed' and created_at >= ? and created_at < ?", Timestamp.from(from), Timestamp.from(until)),
            count("select count(*) from payments where current_state in ('Initiated','FundsHeld','SentToBiller','Unknown')"),
            count("select count(*) from refunds where status = 'REQUESTED'"),
            decimal("select coalesce(sum(amount), 0) from ledger_entries where type = 'FEE_INCOME' and created_at >= ? and created_at < ?", Timestamp.from(from), Timestamp.from(until)),
            walletBalance("available"), walletBalance("held"), paymentStates);

        return new DashboardResponse(summary, recentPayments(), recentInquiries(), recentCustomers(), recentAuditLogs());
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public CustomerPage customers(@RequestParam(defaultValue = "") String search,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "25") int size,
                                  Authentication authentication) {
        String term = search == null ? "" : search.trim();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        String pattern = "%" + term.toLowerCase() + "%";
        long total = count("""
            select count(*) from customers c
             where c.id <> ? and not exists (select 1 from agents a where a.customer_id = c.id)
               and (? = '' or lower(c.name) like ? or lower(c.phone) like ? or cast(c.id as text) like ?)
            """, PLATFORM_CUSTOMER_ID, term, pattern, pattern, pattern);

        List<CustomerRow> rows = jdbc.query("""
            select c.id, c.name, c.phone, c.verification_level, c.blocked, c.blocked_until, c.created_at
              from customers c
             where c.id <> ? and not exists (select 1 from agents a where a.customer_id = c.id)
               and (? = '' or lower(c.name) like ? or lower(c.phone) like ? or cast(c.id as text) like ?)
             order by c.created_at desc limit ? offset ?
            """, (result, row) -> new CustomerRow(result.getObject("id", UUID.class), result.getString("name"),
                result.getString("phone"), result.getString("verification_level"), result.getBoolean("blocked"),
                result.getTimestamp("blocked_until") == null ? null : result.getTimestamp("blocked_until").toInstant(),
                result.getTimestamp("created_at").toInstant()),
            PLATFORM_CUSTOMER_ID, term, pattern, pattern, pattern, safeSize, (long) safePage * safeSize);

        audit.record(new AuditLog(UUID.randomUUID(), ActorIdentity.id(authentication), ActorIdentity.role(authentication),
            "ADMIN_CUSTOMER_DIRECTORY_VIEWED", "CustomerDirectory", null,
            "Searched customer directory; result count=" + total, Instant.now()));
        return new CustomerPage(rows, safePage, safeSize, total);
    }

    @GetMapping("/bill-inquiries")
    @PreAuthorize("hasRole('ADMIN')")
    public InquiryPage billInquiries(@RequestParam(defaultValue = "") String search,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "25") int size,
                                     Authentication authentication) {
        String term = search == null ? "" : search.trim();
        String pattern = "%" + term.toLowerCase() + "%";
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        long total = count("""
            select count(*) from bill_inquiries i join services s on s.id = i.service_id
              join billers b on b.id = s.biller_id
             where (? = '' or lower(i.bill_reference) like ? or lower(i.account_reference) like ?
                    or lower(coalesce(i.customer_name, '')) like ? or lower(i.requested_by) like ?
                    or lower(s.name) like ? or lower(b.name) like ?)
            """, term, pattern, pattern, pattern, pattern, pattern, pattern);
        List<RecentInquiry> rows = inquiryQuery("""
            where (? = '' or lower(i.bill_reference) like ? or lower(i.account_reference) like ?
                   or lower(coalesce(i.customer_name, '')) like ? or lower(i.requested_by) like ?
                   or lower(s.name) like ? or lower(b.name) like ?)
            order by i.created_at desc limit ? offset ?
            """, term, pattern, pattern, pattern, pattern, pattern, pattern, safeSize, (long) safePage * safeSize);
        audit.record(new AuditLog(UUID.randomUUID(), ActorIdentity.id(authentication), "ADMIN",
            "ADMIN_BILL_INQUIRY_HISTORY_VIEWED", "BillInquiryHistory", null,
            "Searched bill inquiry history; result count=" + total, Instant.now()));
        return new InquiryPage(rows, safePage, safeSize, total);
    }

    private List<RecentPayment> recentPayments() {
        return jdbc.query("""
            select p.id, p.reference, p.current_state, p.amount, p.fee, p.total_amount, p.created_at,
                   c.id customer_id, c.name customer_name, c.phone customer_phone,
                   s.name service_name, b.name biller_name
              from payments p join customers c on c.id = p.customer_id
              join services s on s.id = p.service_id join billers b on b.id = s.biller_id
             order by p.created_at desc limit 10
            """, (result, row) -> new RecentPayment(result.getObject("id", UUID.class), result.getString("reference"),
                result.getString("current_state"), result.getBigDecimal("amount"), result.getBigDecimal("fee"),
                result.getBigDecimal("total_amount"), result.getTimestamp("created_at").toInstant(),
                result.getObject("customer_id", UUID.class), result.getString("customer_name"),
                result.getString("customer_phone"), result.getString("biller_name"), result.getString("service_name")));
    }

    private List<RecentInquiry> recentInquiries() {
        return inquiryQuery("order by i.created_at desc limit 10");
    }

    private List<RecentInquiry> inquiryQuery(String suffix, Object... args) {
        return jdbc.query("""
            select i.id, i.bill_reference, i.account_reference, i.customer_name, i.amount, i.fee,
                   i.total_amount, i.requested_by, i.created_at, s.name service_name, b.name biller_name,
                   p.reference payment_reference, p.current_state payment_state
              from bill_inquiries i join services s on s.id = i.service_id
              join billers b on b.id = s.biller_id left join payments p on p.id = i.payment_id
            """ + (suffix.startsWith("where") ? suffix : " " + suffix), (result, row) -> new RecentInquiry(result.getObject("id", UUID.class),
                result.getString("bill_reference"), result.getString("account_reference"),
                result.getString("customer_name"), result.getBigDecimal("amount"), result.getBigDecimal("fee"),
                result.getBigDecimal("total_amount"), result.getString("requested_by"),
                result.getTimestamp("created_at").toInstant(), result.getString("biller_name"),
                result.getString("service_name"), result.getString("payment_reference"),
                result.getString("payment_state")), args);
    }

    private List<RecentCustomer> recentCustomers() {
        return jdbc.query("""
            select c.id, c.name, c.phone, c.verification_level, c.blocked, c.created_at
              from customers c
             where c.id <> ? and not exists (select 1 from agents a where a.customer_id = c.id)
             order by c.created_at desc limit 8
            """, (result, row) -> new RecentCustomer(result.getObject("id", UUID.class),
                result.getString("name"), result.getString("phone"), result.getString("verification_level"),
                result.getBoolean("blocked"), result.getTimestamp("created_at").toInstant()), PLATFORM_CUSTOMER_ID);
    }

    private List<AuditItem> recentAuditLogs() {
        return auditLogs.findTop100ByOrderByCreatedAtDesc().stream().limit(8)
            .map(row -> new AuditItem(row.getId(), row.getActorRole(), row.getAction(), row.getTargetEntity(),
                row.getTargetId(), row.getReason(), row.getCreatedAt())).toList();
    }

    private BigDecimal walletBalance(String kind) {
        String expression = kind.equals("held")
            ? "case le.type when 'HOLD' then le.amount when 'RELEASE_HOLD' then -le.amount when 'DEBIT' then -le.amount else 0 end"
            : "case le.type when 'TOP_UP' then le.amount when 'RELEASE_HOLD' then le.amount when 'REFUND' then le.amount when 'COMMISSION' then le.amount when 'FEE_INCOME' then le.amount when 'HOLD' then -le.amount else 0 end";
        return decimal("select coalesce(sum(" + expression + "), 0) from wallets w " +
            "left join ledger_entries le on le.wallet_id = w.id where w.customer_id <> ?", PLATFORM_CUSTOMER_ID);
    }

    private long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }

    private BigDecimal decimal(String sql, Object... args) {
        BigDecimal value = jdbc.queryForObject(sql, BigDecimal.class, args);
        return value == null ? BigDecimal.ZERO : value;
    }

    public record DashboardResponse(Summary summary, List<RecentPayment> recentPayments,
                                    List<RecentInquiry> recentBillInquiries, List<RecentCustomer> recentCustomers,
                                    List<AuditItem> recentAudit) {}
    public record Summary(LocalDate businessDate, long customerCount, long agentCount, long activeAgentCount,
                         long activeBillerCount, long activeServiceCount, long paymentsToday,
                         long completedPaymentsToday, BigDecimal completedVolumeToday, long pendingPayments,
                         long openRefunds, BigDecimal feesEarnedToday, BigDecimal availableWalletFunds,
                         BigDecimal heldWalletFunds, Map<String, Long> paymentStatesToday) {}
    public record RecentPayment(UUID id, String reference, String state, BigDecimal amount, BigDecimal fee,
                                BigDecimal totalAmount, Instant createdAt, UUID customerId, String customerName,
                                String customerPhone, String billerName, String serviceName) {}
    public record RecentInquiry(UUID id, String billReference, String accountReference, String customerName,
                                BigDecimal amount, BigDecimal fee, BigDecimal totalAmount, String requestedBy,
                                Instant createdAt, String billerName, String serviceName,
                                String paymentReference, String paymentState) {}
    public record RecentCustomer(UUID id, String name, String phone, String verificationLevel,
                                boolean blocked, Instant createdAt) {}
    public record CustomerRow(UUID id, String name, String phone, String verificationLevel, boolean blocked,
                              Instant blockedUntil, Instant createdAt) {}
    public record CustomerPage(List<CustomerRow> customers, int page, int size, long total) {}
    public record InquiryPage(List<RecentInquiry> inquiries, int page, int size, long total) {}
    public record AuditItem(UUID id, String actorRole, String action, String targetEntity, UUID targetId,
                            String reason, Instant createdAt) {}
}
