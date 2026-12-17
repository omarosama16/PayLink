package com.paylink.backend.features.billercatalog.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="billers")
public class BillerEntity {
 @Id private UUID id;
 @Column(nullable=false,unique=true,length=50) private String code;
 @Column(nullable=false,length=150) private String name;
 @Column(nullable=false,length=50) private String protocol;
 @Column(nullable=false) private boolean active;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 protected BillerEntity() {}
 public BillerEntity(UUID id,String code,String name,String protocol,boolean active){this.id=id==null?UUID.randomUUID():id;this.code=code;this.name=name;this.protocol=protocol;this.active=active;this.createdAt=Instant.now();}
 public UUID getId(){return id;} public String getCode(){return code;} public String getName(){return name;} public String getProtocol(){return protocol;} public boolean isActive(){return active;} public void update(String code,String name,String protocol,boolean active){this.code=code;this.name=name;this.protocol=protocol;this.active=active;} public void disable(){this.active=false;}
}
