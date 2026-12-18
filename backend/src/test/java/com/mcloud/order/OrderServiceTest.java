package com.mcloud.order;

import com.mcloud.audit.AuditService;
import com.mcloud.auth.AuthenticatedUser;
import com.mcloud.auth.Role;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.crm.CrmRecordRepository;
import com.mcloud.dfm.FinalDfm;
import com.mcloud.dfm.FinalDfmRepository;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.project.ProjectService;
import com.mcloud.quote.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private OrderLineRepository orderLineRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectService projectService;
    @Mock private QuoteRepository quoteRepository;
    @Mock private QuoteLineRepository quoteLineRepository;
    @Mock private QuoteQtyBreakRepository breakRepository;
    @Mock private FinalDfmRepository finalDfmRepository;
    @Mock private CrmRecordRepository crmRecordRepository;
    @Mock private SequenceGeneratorService sequenceGenerator;
    @Mock private AuditService auditService;

    @Test
    void submitOrderBlocksWhenFinalDfmNotAccepted() {
        OrderService service = new OrderService(
                orderRepository, orderLineRepository, addressRepository, projectRepository,
                projectService, quoteRepository, quoteLineRepository, breakRepository,
                finalDfmRepository, crmRecordRepository, sequenceGenerator, auditService
        );
        UUID projectId = UUID.randomUUID();
        Project p = new Project();
        p.setPurchasableStatus("Awaiting DFM Acceptance");
        Quote q = new Quote();
        FinalDfm unaccepted = new FinalDfm();
        unaccepted.setAccepted(false);

        when(projectService.getAuthorizedProject(projectId)).thenReturn(p);
        when(quoteRepository.findByProjectId(projectId)).thenReturn(Optional.of(q));
        when(finalDfmRepository.findByProjectId(projectId)).thenReturn(Optional.of(unaccepted));

        var user = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "c@acme.com", Role.CUSTOMER_EDITOR);
        var req = new OrderService.SubmitOrderRequest(
                List.of(UUID.randomUUID()), "PURCHASE_ORDER", "PO-1", null, null,
                Map.of(), Map.of(), "c@acme.com", "UPS", "", "DDP", true
        );

        ApiException ex = assertThrows(ApiException.class, () -> service.submitOrder(projectId, req, user));
        assertEquals("DFM_NOT_ACCEPTED", ex.getCode());
    }
}
