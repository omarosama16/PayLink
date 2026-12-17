package com.paylink.backend.features.billercatalog.infrastructure.persistence;

import com.paylink.backend.features.billercatalog.domain.ServiceCategory;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.*;

@Entity @Table(name="services")
public class ServiceEntity {
 @Id private UUID id;
 @Column(name="biller_id",nullable=false) private UUID billerId;
 @Column(nullable=false,length=150) private String name;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private ServiceCategory category;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="required_fields",columnDefinition="jsonb",nullable=false) private List<String> requiredFields=new ArrayList<>();
 @Column(name="min_amount",nullable=false,precision=19,scale=2) private BigDecimal minAmount;
 @Column(name="max_amount",nullable=false,precision=19,scale=2) private BigDecimal maxAmount;
 @Column(nullable=false) private boolean active;
 protected ServiceEntity() {}
 public ServiceEntity(UUID id,UUID billerId,String name,ServiceCategory category,List<String> fields,BigDecimal min,BigDecimal max,boolean active){this.id=id==null?UUID.randomUUID():id;this.billerId=billerId;update(name,category,fields,min,max,active);}
 public UUID getId(){return id;} public UUID getBillerId(){return billerId;} public String getName(){return name;} public ServiceCategory getCategory(){return category;} public List<String> getRequiredFields(){return List.copyOf(requiredFields);} public BigDecimal getMinAmount(){return minAmount;} public BigDecimal getMaxAmount(){return maxAmount;} public boolean isActive(){return active;}
 public void update(String n,ServiceCategory c,List<String> f,BigDecimal min,BigDecimal max,boolean a){name=n;category=c;requiredFields=new ArrayList<>(f==null?List.of():f);minAmount=min;maxAmount=max;active=a;} public void disable(){active=false;}
}
