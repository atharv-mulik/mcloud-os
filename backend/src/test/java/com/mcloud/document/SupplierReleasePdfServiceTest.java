package com.mcloud.document;

import com.mcloud.pm.PmProject;
import com.mcloud.pm.PmReleaseLine;
import com.mcloud.quote.QuoteLine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SupplierReleasePdfServiceTest {

    @Test
    void generatesWorkOrderPackingSlipAndReleasePackagePdfs() {
        SupplierReleasePdfService service = new SupplierReleasePdfService();
        PmProject pm = new PmProject();
        pm.setCustomSupplierName("Hord");
        pm.setShippingMethod("UPS Worldwide Express");
        pm.setStartDate(LocalDate.now());
        pm.setShipDate(LocalDate.now().plusDays(28));

        UUID qlId = UUID.randomUUID();
        QuoteLine ql = new QuoteLine();
        ql.setProcess("Injection Molding");
        ql.setFileName("ACM-44102_Housing_RevA.step");
        ql.setRevision("Rev A");
        ql.setMaterial("PC/ABS");
        ql.setFinish("SPI-B2");
        ql.setHsCode("3926.90");
        ql.setCustomerToolPrice(new BigDecimal("18500.00"));

        PmReleaseLine rl = new PmReleaseLine();
        rl.setQuoteLineId(qlId);
        rl.setToolingCogs(new BigDecimal("9200.00"));
        rl.setOrderedQty(2500);

        byte[] wo = service.generateWorkOrder("PF-107198", pm, List.of(rl), Map.of(qlId, ql), "Greg Howard");
        byte[] ps = service.generatePackingSlip("PF-107198", pm, List.of(rl), Map.of(qlId, ql), "Acme Medical");
        byte[] pkg = service.generateReleasePackage("PF-107198", pm, List.of(rl), Map.of(qlId, ql), "Greg Howard", "Acme Medical");

        assertTrue(wo.length > 500);
        assertTrue(ps.length > 500);
        assertTrue(pkg.length > wo.length);
    }
}
