package com.mcloud.crm;

import com.mcloud.auth.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reorders")
@PreAuthorize("hasAnyRole('SALES_ENGINEER', 'PROJECT_MANAGER', 'CRM_USER', 'ADMIN')")
public class ReorderController {

    private final ReorderService reorderService;

    public ReorderController(ReorderService reorderService) {
        this.reorderService = reorderService;
    }

    @GetMapping("/history")
    public List<ReorderService.HistoricalLineDto> searchHistory(@RequestParam(defaultValue = "") String q) {
        return reorderService.searchHistoricalLines(q);
    }

    @GetMapping("/carts/active")
    public ReorderService.CartResponse getActiveCart() {
        return reorderService.getActiveCart(SecurityUtils.currentUser());
    }

    @PostMapping("/carts/lines")
    public ReorderService.CartResponse addLine(@RequestBody ReorderService.HistoricalLineDto line) {
        return reorderService.addLineToCart(SecurityUtils.currentUser(), line);
    }

    public record UpdateCartLineRequest(
            Boolean included,
            Integer qty,
            BigDecimal unitPrice,
            LocalDate requestedShipDate,
            String notes
    ) {}

    @PutMapping("/carts/lines/{lineId}")
    public ReorderService.CartResponse updateLine(@PathVariable UUID lineId,
                                                  @RequestBody UpdateCartLineRequest req) {
        return reorderService.updateCartLine(lineId, req.included(), req.qty(), req.unitPrice(),
                req.requestedShipDate(), req.notes());
    }

    @DeleteMapping("/carts/{cartId}")
    public void clearCart(@PathVariable UUID cartId) {
        reorderService.clearCart(cartId);
    }

    @PostMapping("/carts/{cartId}/finalize")
    public Map<String, Object> finalizeReorder(@PathVariable UUID cartId) {
        return reorderService.finalizeReorder(cartId, SecurityUtils.currentUser());
    }
}
