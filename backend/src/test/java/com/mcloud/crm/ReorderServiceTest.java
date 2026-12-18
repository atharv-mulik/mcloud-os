package com.mcloud.crm;

import com.mcloud.auth.AuthenticatedUser;
import com.mcloud.auth.Role;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.dfm.FinalDfmRepository;
import com.mcloud.order.OrderLineRepository;
import com.mcloud.order.OrderRepository;
import com.mcloud.pm.PmProjectRepository;
import com.mcloud.project.ProjectRepository;
import com.mcloud.quote.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReorderServiceTest {

    @Mock private ReorderCartRepository cartRepository;
    @Mock private ReorderCartLineRepository cartLineRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderLineRepository orderLineRepository;
    @Mock private QuoteRepository quoteRepository;
    @Mock private QuoteLineRepository quoteLineRepository;
    @Mock private QuoteQtyBreakRepository breakRepository;
    @Mock private PmProjectRepository pmProjectRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private FinalDfmRepository finalDfmRepository;
    @Mock private CrmRecordRepository crmRecordRepository;
    @Mock private SequenceGeneratorService sequenceGenerator;

    @Test
    void blocksMixingAccountsInSingleReorderCart() {
        ReorderService service = new ReorderService(
                cartRepository, cartLineRepository, orderRepository, orderLineRepository,
                quoteRepository, quoteLineRepository, breakRepository, pmProjectRepository,
                projectRepository, finalDfmRepository, crmRecordRepository, sequenceGenerator
        );

        UUID userId = UUID.randomUUID();
        UUID accountA = UUID.randomUUID();
        UUID accountB = UUID.randomUUID();
        ReorderCart cart = new ReorderCart();
        cart.setAccountId(accountA);

        when(cartRepository.findFirstByCreatedByUserIdAndStatusOrderByCreatedAtDesc(userId, "ACTIVE"))
                .thenReturn(Optional.of(cart));

        var user = new AuthenticatedUser(userId, null, null, "pm@printform.com", Role.PROJECT_MANAGER);
        var lineFromB = new ReorderService.HistoricalLineDto(
                UUID.randomUUID(), accountB, UUID.randomUUID(), "PF-100", "P-1", "Part",
                "Rev A", "T1", "PO-1", "PFQ-1", "Hord", 1000, BigDecimal.valueOf(2.50)
        );

        ApiException ex = assertThrows(ApiException.class, () -> service.addLineToCart(user, lineFromB));
        assertEquals("MIXED_ACCOUNT_CART", ex.getCode());
    }
}
