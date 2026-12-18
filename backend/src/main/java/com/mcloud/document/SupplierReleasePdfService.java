package com.mcloud.document;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mcloud.pm.PmProject;
import com.mcloud.pm.PmReleaseLine;
import com.mcloud.quote.QuoteLine;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * FR-DOC-08..12: Supplier Work Order (COGS only), Packing Slip (ordered qty), and Release Package.
 */
@Service
public class SupplierReleasePdfService {

    public byte[] generateWorkOrder(String projectCode, PmProject pm, List<PmReleaseLine> releaseLines,
                                    Map<UUID, QuoteLine> quoteLinesById, String assignedPmName) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.LETTER, 36, 36, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();
        appendWorkOrder(doc, projectCode, pm, releaseLines, quoteLinesById, assignedPmName);
        doc.close();
        return out.toByteArray();
    }

    public byte[] generatePackingSlip(String projectCode, PmProject pm, List<PmReleaseLine> releaseLines,
                                      Map<UUID, QuoteLine> quoteLinesById, String shipToSummary) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.LETTER, 36, 36, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();
        appendPackingSlip(doc, projectCode, pm, releaseLines, quoteLinesById, shipToSummary);
        doc.close();
        return out.toByteArray();
    }

    public byte[] generateReleasePackage(String projectCode, PmProject pm, List<PmReleaseLine> releaseLines,
                                         Map<UUID, QuoteLine> quoteLinesById, String assignedPmName, String shipToSummary) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.LETTER, 36, 36, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font title = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(15, 23, 42));
        Font body = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.BLACK);
        doc.add(new Paragraph("MCLOUD / PrintForm — SUPPLIER RELEASE PACKAGE", title));
        doc.add(new Paragraph("Project: " + projectCode + " | Supplier: " + safe(pm.getCustomSupplierName()), body));
        doc.add(new Paragraph("Assigned PM: " + safe(assignedPmName), body));
        doc.add(new Paragraph("Includes: 1) Supplier Work Order (COGS Only)  2) Supplier Packing Slip", body));

        doc.newPage();
        appendWorkOrder(doc, projectCode, pm, releaseLines, quoteLinesById, assignedPmName);
        doc.newPage();
        appendPackingSlip(doc, projectCode, pm, releaseLines, quoteLinesById, shipToSummary);

        doc.close();
        return out.toByteArray();
    }

    private void appendWorkOrder(Document doc, String projectCode, PmProject pm, List<PmReleaseLine> releaseLines,
                                 Map<UUID, QuoteLine> quoteLinesById, String assignedPmName) {
        Font h1 = new Font(Font.HELVETICA, 14, Font.BOLD, new Color(15, 23, 42));
        Font body = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);

        doc.add(new Paragraph("SUPPLIER WORK ORDER — " + projectCode, h1));
        doc.add(new Paragraph("Bill To: PrintForm, LLC · bill@printform.com | Terms: Net 60", body));
        doc.add(new Paragraph("To Supplier: " + safe(pm.getCustomSupplierName()) + " | Shipping: " + safe(pm.getShippingMethod())
                + " | Account: " + safe(pm.getShippingAccount()), body));
        doc.add(new Paragraph("Start Date: " + pm.getStartDate() + " | Ship Date: " + pm.getShipDate()
                + " | PM: " + safe(assignedPmName), body));
        doc.add(new Paragraph(" ", body));

        PdfPTable table = new PdfPTable(new float[]{1f, 2f, 3f, 2f, 1.5f, 1.5f});
        table.setWidthPercentage(100);
        for (String h : List.of("Line", "Process", "File + Revision", "Material / Finish", "Qty", "Supplier COGS")) {
            table.addCell(new Phrase(h, body));
        }

        int i = 1;
        BigDecimal totalCogs = BigDecimal.ZERO;
        for (PmReleaseLine rl : releaseLines) {
            QuoteLine ql = quoteLinesById.get(rl.getQuoteLineId());
            table.addCell(new Phrase(String.valueOf(i++), body));
            table.addCell(new Phrase(ql != null ? safe(ql.getProcess()) : "", body));
            table.addCell(new Phrase(ql != null ? safe(ql.getFileName()) + " (" + safe(ql.getRevision()) + ")" : "", body));
            table.addCell(new Phrase(ql != null ? safe(ql.getMaterial()) + " / " + safe(ql.getFinish()) : "", body));
            table.addCell(new Phrase(String.valueOf(rl.getOrderedQty()), body));
            table.addCell(new Phrase("$" + rl.getToolingCogs().toPlainString(), body));
            totalCogs = totalCogs.add(rl.getToolingCogs());
        }
        doc.add(table);
        doc.add(new Paragraph(" ", body));
        doc.add(new Paragraph("Total Supplier COGS: $" + totalCogs.toPlainString(), body));
        doc.add(new Paragraph("PM Notes: " + safe(pm.getPmNotes()), body));
        doc.add(new Paragraph(" ", body));
        doc.add(new Paragraph("Supplier Acknowledgement Signature: _________________________   Date: ____________", body));
    }

    private void appendPackingSlip(Document doc, String projectCode, PmProject pm, List<PmReleaseLine> releaseLines,
                                   Map<UUID, QuoteLine> quoteLinesById, String shipToSummary) {
        Font h1 = new Font(Font.HELVETICA, 14, Font.BOLD, new Color(15, 23, 42));
        Font body = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);

        doc.add(new Paragraph("SUPPLIER PACKING SLIP — " + projectCode, h1));
        doc.add(new Paragraph("Ship To: " + safe(shipToSummary) + " (" + safe(pm.getShipToOption()) + ")", body));
        doc.add(new Paragraph("Carrier / Method: " + safe(pm.getShippingMethod()) + " | Terms: " + safe(pm.getDeliveryTerms()), body));
        doc.add(new Paragraph(" ", body));

        PdfPTable table = new PdfPTable(new float[]{1f, 1.2f, 2f, 3f, 2f, 1.5f});
        table.setWidthPercentage(100);
        for (String h : List.of("Line", "Qty Ordered", "Process", "Part / File + Rev", "Material / HS", "Qty Shipped")) {
            table.addCell(new Phrase(h, body));
        }

        int i = 1;
        for (PmReleaseLine rl : releaseLines) {
            QuoteLine ql = quoteLinesById.get(rl.getQuoteLineId());
            table.addCell(new Phrase(String.valueOf(i++), body));
            table.addCell(new Phrase(String.valueOf(rl.getOrderedQty()), body));
            table.addCell(new Phrase(ql != null ? safe(ql.getProcess()) : "", body));
            table.addCell(new Phrase(ql != null ? safe(ql.getPartNumber()) + " / " + safe(ql.getFileName()) + " (" + safe(ql.getRevision()) + ")" : "", body));
            table.addCell(new Phrase(ql != null ? safe(ql.getMaterial()) + " / " + safe(ql.getHsCode()) : "", body));
            table.addCell(new Phrase("________", body));
        }
        doc.add(table);
        doc.add(new Paragraph(" ", body));
        doc.add(new Paragraph("Certificate of Conformance (CoC): [ ] Included   Inspector: _________________", body));
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
