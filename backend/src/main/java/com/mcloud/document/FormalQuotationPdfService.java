package com.mcloud.document;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mcloud.quote.QuoteDtos;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

/**
 * FR-DOC-01..07: Generates the 3-page Formal Quotation PDF on PrintForm letterhead.
 */
@Service
public class FormalQuotationPdfService {

    public byte[] generatePdf(QuoteDtos.QuoteWorkspaceResponse ws, boolean previewOnly) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.LETTER, 36, 36, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD, new Color(15, 23, 42));
        Font h2Font = new Font(Font.HELVETICA, 11, Font.BOLD, new Color(30, 58, 138));
        Font bodyFont = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);
        Font boldFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.BLACK);
        Font watermarkFont = new Font(Font.HELVETICA, 12, Font.BOLD, new Color(185, 28, 28));

        // Page 1: Header, Tooling & Production Breaks, Totals
        if (previewOnly) {
            Paragraph wm = new Paragraph("PREVIEW ONLY · NOT ISSUED", watermarkFont);
            wm.setAlignment(Element.ALIGN_RIGHT);
            doc.add(wm);
        }
        doc.add(new Paragraph("PrintForm, LLC · 3423 Piedmont Rd NE, Atlanta, GA 30305 · (404) 999-4916", bodyFont));
        doc.add(new Paragraph("FORMAL QUOTATION — " + ws.quote().getQuoteNumber() + " (Rev " + ws.quote().getRevision() + ")", titleFont));
        doc.add(new Paragraph(" ", bodyFont));

        doc.add(new Paragraph(
                "Company: " + ws.companyName() + " | Contact: " + ws.customerName()
                        + " | Email: " + ws.customerEmail() + " | Phone: " + ws.customerPhone(), bodyFont));
        doc.add(new Paragraph(
                "Quote Date: " + ws.quote().getQuoteDate() + " | Valid Till: " + ws.quote().getValidTill()
                        + " | Incoterms: " + ws.quote().getIncoterms() + " | Payment Terms: " + ws.quote().getPaymentTerms(), bodyFont));
        doc.add(new Paragraph(" ", bodyFont));

        doc.add(new Paragraph("Tooling / Mold Costs", h2Font));
        PdfPTable toolingTable = new PdfPTable(new float[]{1f, 2f, 3f, 2f, 2f, 1.5f});
        toolingTable.setWidthPercentage(100);
        addHeaderCells(toolingTable, boldFont, "Line", "Process", "Description / File", "Material / Finish", "Tool Steel", "Tool Price");

        int idx = 1;
        for (var line : ws.lines()) {
            if (!line.includeOnPrintedQuote()) continue;
            toolingTable.addCell(new Phrase(String.valueOf(idx++), bodyFont));
            toolingTable.addCell(new Phrase(safe(line.process()), bodyFont));
            toolingTable.addCell(new Phrase(safe(line.designName()) + " (" + safe(line.fileName()) + ")", bodyFont));
            toolingTable.addCell(new Phrase(safe(line.material()) + " / " + safe(line.finish()), bodyFont));
            toolingTable.addCell(new Phrase(safe(line.toolSteel()), bodyFont));
            toolingTable.addCell(new Phrase("$" + line.customerToolPrice().toPlainString(), bodyFont));
        }
        doc.add(toolingTable);
        doc.add(new Paragraph(" ", bodyFont));

        doc.add(new Paragraph("Production Quantity Quotes", h2Font));
        for (var line : ws.lines()) {
            if (!line.includeOnPrintedQuote()) continue;
            doc.add(new Paragraph(
                    safe(line.designName()) + " (" + safe(line.partNumber()) + ") — Annual Vol: "
                            + line.annualVolume() + " | MOQ: " + line.moq() + " | Batch: " + line.batchSize(), boldFont));
            for (var brk : line.qtyBreaks()) {
                BigDecimal ext = brk.unitPrice().multiply(BigDecimal.valueOf(brk.qty()));
                doc.add(new Paragraph("   Qty " + brk.qty() + ": $" + brk.unitPrice() + " / unit (Line Total: $" + ext + ")", bodyFont));
            }
        }
        doc.add(new Paragraph(" ", bodyFont));
        doc.add(new Paragraph("Printed Subtotal: $" + ws.printedSubtotal(), boldFont));
        doc.add(new Paragraph("Duties / Taxes / Fees & Shipping: $" + ws.quote().getDutiesTaxesShipping(), bodyFont));
        doc.add(new Paragraph("Total Landed Cost: $" + ws.totalLandedCost(), boldFont));
        doc.add(new Paragraph("Disclaimer: " + safe(ws.quote().getDisclaimer()), bodyFont));

        // Page 2: Quote Notes
        doc.newPage();
        doc.add(new Paragraph("Quote Notes & Engineering Context", titleFont));
        doc.add(new Paragraph(" ", bodyFont));
        for (var line : ws.lines()) {
            doc.add(new Paragraph("Line " + line.sortOrder() + " (" + safe(line.fileName()) + "): " + safe(line.lineNotes()), bodyFont));
        }
        doc.add(new Paragraph(" ", bodyFont));
        doc.add(new Paragraph("Customer Notes: " + safe(ws.quote().getCustomerNotes()), bodyFont));
        doc.add(new Paragraph(" ", bodyFont));
        doc.add(new Paragraph("THANK YOU FOR THE OPPORTUNITY TO EARN YOUR BUSINESS!", h2Font));

        // Page 3: Terms & Conditions
        doc.newPage();
        doc.add(new Paragraph("Terms & Conditions", titleFont));
        doc.add(new Paragraph(" ", bodyFont));
        doc.add(new Paragraph(safe(ws.quote().getTermsConditions()), bodyFont));

        doc.close();
        return out.toByteArray();
    }

    private void addHeaderCells(PdfPTable table, Font font, String... headers) {
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, font));
            cell.setBackgroundColor(new Color(241, 245, 249));
            cell.setPadding(4);
            table.addCell(cell);
        }
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
