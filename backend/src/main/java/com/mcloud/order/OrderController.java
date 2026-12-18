package com.mcloud.order;

import com.mcloud.auth.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/projects/{projectId}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderService.OrderReceiptResponse submitOrder(@PathVariable UUID projectId,
                                                         @RequestBody OrderService.SubmitOrderRequest req) {
        return orderService.submitOrder(projectId, req, SecurityUtils.currentUser());
    }

    @GetMapping("/projects/{projectId}/orders/receipt")
    public OrderService.OrderReceiptResponse getReceipt(@PathVariable UUID projectId) {
        return orderService.getReceipt(projectId);
    }

    @GetMapping("/accounts/{accountId}/addresses")
    public List<Address> listAddresses(@PathVariable UUID accountId) {
        return orderService.listAddresses(accountId);
    }

    @PostMapping("/accounts/{accountId}/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public Address addAddress(@PathVariable UUID accountId, @RequestBody Address address) {
        return orderService.addAddress(accountId, address);
    }
}
