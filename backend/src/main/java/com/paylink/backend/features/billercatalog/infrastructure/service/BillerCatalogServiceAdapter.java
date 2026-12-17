package com.paylink.backend.features.billercatalog.infrastructure.service;

import com.paylink.backend.features.billercatalog.application.BillerCatalogService;

import com.paylink.backend.features.billercatalog.domain.*;
import com.paylink.backend.features.billercatalog.infrastructure.persistence.*;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import java.time.Instant;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.util.*;

@Service @Transactional
public class BillerCatalogServiceAdapter implements BillerCatalogService {
 private final BillerJpaRepository billers; private final ServiceJpaRepository services; private final AuditRecorder audit;
 public BillerCatalogServiceAdapter(BillerJpaRepository b,ServiceJpaRepository s,AuditRecorder audit){billers=b;services=s;this.audit=audit;}
 public List<Biller> listActiveBillers(){return billers.findByActiveTrueOrderByNameAsc().stream().map(this::toDomain).toList();}
 public Biller getBiller(String code){return toDomain(billers.findByCode(code).filter(BillerEntity::isActive).orElseThrow(()->new ResourceNotFoundException("Active biller not found: "+code)));}
 public List<BillerService> getServices(UUID id){BillerEntity b=billers.findById(id).filter(BillerEntity::isActive).orElseThrow(()->new ResourceNotFoundException("Active biller not found: "+id));return services.findByBillerIdAndActiveTrueOrderByNameAsc(id).stream().map(this::toDomain).toList();}
 public BillerService getActiveService(UUID serviceId){ServiceEntity s=services.findById(serviceId).filter(ServiceEntity::isActive).orElseThrow(()->new ResourceNotFoundException("Active service not found: "+serviceId));billers.findById(s.getBillerId()).filter(BillerEntity::isActive).orElseThrow(()->new ResourceNotFoundException("Parent biller is disabled: "+s.getBillerId()));return toDomain(s);}
 public Biller saveBiller(Biller b){if(b.code()==null||b.code().isBlank()||b.name()==null||b.name().isBlank()||b.protocol()==null||b.protocol().isBlank())throw new IllegalArgumentException("Biller code, name and protocol are required"); BillerEntity e=b.id()==null?new BillerEntity(null,b.code().trim(),b.name().trim(),b.protocol().trim().toUpperCase(Locale.ROOT),b.active()):billers.findById(b.id()).map(x->{x.update(b.code().trim(),b.name().trim(),b.protocol().trim().toUpperCase(Locale.ROOT),b.active());return x;}).orElseThrow(()->new ResourceNotFoundException("Biller not found: "+b.id())); BillerEntity saved=billers.save(e);audit.record(new AuditLog(null,null,"ADMIN",b.id()==null?"BILLER_CREATED":"BILLER_UPDATED","BILLER",saved.getId(),"Biller catalog administration",Instant.now()));return toDomain(saved);}
 public void disableBiller(UUID id){BillerEntity e=billers.findById(id).orElseThrow(()->new ResourceNotFoundException("Biller not found: "+id));e.disable();services.findByBillerId(id).forEach(ServiceEntity::disable);audit.record(new AuditLog(null,null,"ADMIN","BILLER_DISABLED","BILLER",id,"Biller disabled by administrator",Instant.now()));}
 public BillerService saveService(UUID billerId,BillerService s){if(s.name()==null||s.name().isBlank()||s.category()==null)throw new IllegalArgumentException("Service name and category are required");billers.findById(billerId).filter(BillerEntity::isActive).orElseThrow(()->new ResourceNotFoundException("Active biller not found: "+billerId));if(s.minAmount()==null||s.maxAmount()==null||s.minAmount().compareTo(BigDecimal.ZERO)<0||s.maxAmount().compareTo(s.minAmount())<0)throw new IllegalArgumentException("Invalid service amount bounds");ServiceEntity e=s.id()==null?new ServiceEntity(null,billerId,s.name(),s.category(),s.requiredFields(),s.minAmount(),s.maxAmount(),s.active()):services.findByIdAndBillerId(s.id(),billerId).map(x->{x.update(s.name(),s.category(),s.requiredFields(),s.minAmount(),s.maxAmount(),s.active());return x;}).orElseThrow(()->new ResourceNotFoundException("Service not found for biller: "+s.id()));ServiceEntity saved=services.save(e);audit.record(new AuditLog(null,null,"ADMIN",s.id()==null?"SERVICE_CREATED":"SERVICE_UPDATED","BILLER_SERVICE",saved.getId(),"Biller service administration",Instant.now()));return toDomain(saved);}
 public void disableService(UUID id){ServiceEntity e=services.findById(id).orElseThrow(()->new ResourceNotFoundException("Service not found: "+id));e.disable();audit.record(new AuditLog(null,null,"ADMIN","SERVICE_DISABLED","BILLER_SERVICE",id,"Biller service disabled by administrator",Instant.now()));}
 private Biller toDomain(BillerEntity e){return new Biller(e.getId(),e.getCode(),e.getName(),e.getProtocol(),e.isActive());}
 private BillerService toDomain(ServiceEntity e){return new BillerService(e.getId(),e.getName(),e.getCategory(),e.getRequiredFields(),e.getMinAmount(),e.getMaxAmount(),e.isActive());}
}
