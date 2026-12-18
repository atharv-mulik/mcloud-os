package com.mcloud.reference;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class ReferenceController {

    private final ReferenceItemRepository referenceItemRepository;
    private final SupplierRepository supplierRepository;

    public ReferenceController(ReferenceItemRepository referenceItemRepository,
                               SupplierRepository supplierRepository) {
        this.referenceItemRepository = referenceItemRepository;
        this.supplierRepository = supplierRepository;
    }

    @GetMapping("/reference/all")
    public Map<String, Object> getAllReferenceData() {
        Map<String, List<ReferenceItem>> byCategory = referenceItemRepository
                .findByActiveTrueOrderByCategoryAscSortOrderAsc()
                .stream()
                .collect(Collectors.groupingBy(ReferenceItem::getCategory, LinkedHashMap::new, Collectors.toList()));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("categories", byCategory);
        response.put("suppliers", supplierRepository.findByActiveTrueOrderByNameAsc());
        return response;
    }

    @PostMapping("/admin/reference")
    @PreAuthorize("hasRole('ADMIN')")
    public ReferenceItem upsertReferenceItem(@RequestBody ReferenceItem item) {
        return referenceItemRepository.save(item);
    }

    @PostMapping("/admin/suppliers")
    @PreAuthorize("hasRole('ADMIN')")
    public Supplier createSupplier(@RequestBody Supplier supplier) {
        return supplierRepository.save(supplier);
    }
}
