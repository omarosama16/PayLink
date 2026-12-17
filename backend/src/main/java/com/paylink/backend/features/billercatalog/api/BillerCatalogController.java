package com.paylink.backend.features.billercatalog.api;
import com.paylink.backend.features.billercatalog.application.BillerCatalogService; import com.paylink.backend.features.billercatalog.domain.*;
import jakarta.validation.Valid; import jakarta.validation.constraints.*; import org.springframework.web.bind.annotation.*; import java.math.BigDecimal; import java.util.*;
@RestController @RequestMapping("/api")
public class BillerCatalogController {
 private final BillerCatalogService catalog; public BillerCatalogController(BillerCatalogService c){catalog=c;}
 @GetMapping("/billers") public List<Biller> billers(){return catalog.listActiveBillers();}
 @GetMapping("/billers/{code}") public Biller biller(@PathVariable String code){return catalog.getBiller(code);}
 @GetMapping("/billers/{code}/services") public List<BillerService> services(@PathVariable String code){return catalog.getServices(catalog.getBiller(code).id());}
 @PostMapping("/admin/billers") public Biller create(@Valid @RequestBody BillerRequest r){return catalog.saveBiller(new Biller(null,r.code(),r.name(),r.protocol(),true));}
 @PutMapping("/admin/billers/{id}") public Biller update(@PathVariable UUID id,@Valid @RequestBody BillerRequest r){return catalog.saveBiller(new Biller(id,r.code(),r.name(),r.protocol(),r.active()==null||r.active()));}
 @DeleteMapping("/admin/billers/{id}") public void disable(@PathVariable UUID id){catalog.disableBiller(id);}
 @PostMapping("/admin/billers/{id}/services") public BillerService createService(@PathVariable UUID id,@Valid @RequestBody ServiceRequest r){return catalog.saveService(id,r.toDomain(null));}
 @PutMapping("/admin/billers/{id}/services/{serviceId}") public BillerService updateService(@PathVariable UUID id,@PathVariable UUID serviceId,@Valid @RequestBody ServiceRequest r){return catalog.saveService(id,r.toDomain(serviceId));}
 @DeleteMapping("/admin/services/{id}") public void disableService(@PathVariable UUID id){catalog.disableService(id);}
 public record BillerRequest(@NotBlank String code,@NotBlank String name,@NotBlank String protocol,Boolean active){}
 public record ServiceRequest(@NotBlank String name,@NotNull ServiceCategory category,List<String> requiredFields,@NotNull @DecimalMin("0.00") BigDecimal minAmount,@NotNull BigDecimal maxAmount,Boolean active){BillerService toDomain(UUID id){return new BillerService(id,name,category,requiredFields==null?List.of():requiredFields,minAmount,maxAmount,active==null||active);}}
}
