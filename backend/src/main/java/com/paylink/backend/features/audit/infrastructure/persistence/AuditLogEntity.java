package com.paylink.backend.features.audit.infrastructure.persistence;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="audit_logs") public class AuditLogEntity {
 @Id private UUID id; @Column(name="actor_id") private UUID actorId; @Column(name="actor_role",nullable=false) private String actorRole; @Column(nullable=false) private String action; @Column(name="target_entity",nullable=false) private String targetEntity; @Column(name="target_id") private UUID targetId; @Column(nullable=false,length=500) private String reason; @Column(name="created_at",nullable=false) private Instant createdAt;
 protected AuditLogEntity(){} public AuditLogEntity(UUID id,UUID actorId,String role,String action,String target,UUID targetId,String reason,Instant at){this.id=id;this.actorId=actorId;this.actorRole=role;this.action=action;this.targetEntity=target;this.targetId=targetId;this.reason=reason;this.createdAt=at;}
}
