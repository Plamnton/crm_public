package com.crm.chatwootcrm.adapter.out.pdf;

import com.crm.chatwootcrm.application.port.out.PdfGeneratorPort;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.Quote;
import com.crm.chatwootcrm.domain.model.QuoteLineItem;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class OpenPdfQuoteGeneratorAdapter implements PdfGeneratorPort {

    private static final Color BRAND_BLUE = new Color(15, 76, 129);
    private static final Color BRAND_GREEN = new Color(22, 128, 61);
    private static final Color LIGHT_BLUE = new Color(230, 241, 250);
    private static final Color LIGHT_GRAY = new Color(240, 244, 247);
    private static final Color BORDER = new Color(216, 225, 231);

    private final QuoteBrandingProperties brandingProperties;

    public OpenPdfQuoteGeneratorAdapter(QuoteBrandingProperties brandingProperties) {
        this.brandingProperties = brandingProperties;
    }

    @Override
    public byte[] generate(Lead lead) {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4, 36, 36, 40, 42);
            PdfWriter.getInstance(document, outputStream);
            document.open();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, BRAND_BLUE);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, Color.WHITE);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BRAND_BLUE);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(90, 105, 120));
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(70, 80, 90));
            Font smallBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BRAND_BLUE);
            Font totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BRAND_GREEN);

            addHeader(document, lead, brandFont, titleFont, smallFont);
            addSpacing(document, 12);
            addSummaryBand(document, lead, labelFont, valueFont, smallBold);
            addSpacing(document, 12);
            addCustomerAndProjectBlock(document, lead, sectionFont, labelFont, valueFont);
            addSpacing(document, 12);
            addItemsTable(document, lead, sectionFont, smallBold, valueFont, totalFont);
            addSpacing(document, 12);
            addTermsBlock(document, lead, sectionFont, smallFont, smallBold);
            addSpacing(document, 10);
            addFooter(document, smallFont);

            document.close();
            return outputStream.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to generate PDF", ex);
        }
    }

    private void addHeader(
            Document document,
            Lead lead,
            Font brandFont,
            Font titleFont,
            Font smallFont
    ) throws DocumentException {
        PdfPTable header = new PdfPTable(new float[]{1.5f, 1f});
        header.setWidthPercentage(100);
        header.getDefaultCell().setBorder(Rectangle.NO_BORDER);

        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        left.addElement(new Paragraph(headerTitle(), brandFont));
        addOptionalLine(left, "RUT", brandingProperties.taxId(), smallFont);
        addOptionalLine(left, "Contacto", brandingProperties.contactPhone(), smallFont);
        addOptionalLine(left, null, brandingProperties.contactEmail(), smallFont);

        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.NO_BORDER);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        right.setBackgroundColor(BRAND_BLUE);
        right.setPadding(14);
        right.addElement(new Paragraph("Presupuesto", titleFont));
        right.addElement(new Paragraph("Cliente: " + safe(lead.quote().customerName()), whiteSmall()));
        right.addElement(new Paragraph("ID: " + lead.id(), whiteSmall()));
        right.addElement(new Paragraph("Validez: " + validityLabel(), whiteSmall()));

        header.addCell(left);
        header.addCell(right);
        document.add(header);
    }

    private void addSummaryBand(
            Document document,
            Lead lead,
            Font labelFont,
            Font valueFont,
            Font smallBold
    ) throws DocumentException {
        PdfPTable band = new PdfPTable(new float[]{1.2f, 1f, 0.9f});
        band.setWidthPercentage(100);

        band.addCell(summaryCell("Producto", safe(lead.quote().productName()), labelFont, valueFont));
        band.addCell(summaryCell("Ubicación", safe(lead.quote().location()), labelFont, valueFont));
        band.addCell(summaryCell("Validez", validityLabel(), labelFont, valueFont));

        document.add(band);
    }

    private void addCustomerAndProjectBlock(
            Document document,
            Lead lead,
            Font sectionFont,
            Font labelFont,
            Font valueFont
    ) throws DocumentException {
        PdfPTable section = new PdfPTable(new float[]{1f, 1f});
        section.setWidthPercentage(100);
        section.setSpacingBefore(2);

        PdfPCell customer = framedCell();
        customer.addElement(new Paragraph("Datos del cliente", sectionFont));
        customer.addElement(detailLine("Nombre", safe(lead.quote().customerName()), labelFont, valueFont));
        customer.addElement(detailLine("Teléfono", safe(lead.quote().customerPhone()), labelFont, valueFont));
        customer.addElement(detailLine("Email", safe(lead.quote().customerEmail()), labelFont, valueFont));

        PdfPCell project = framedCell();
        project.addElement(new Paragraph("Proyecto y alcance", sectionFont));
        if (hasMeaningfulValue(lead.quote().projectType())) {
            project.addElement(detailLine("Tipo de proyecto", safe(lead.quote().projectType()), labelFont, valueFont));
        }
        project.addElement(detailLine("Metros cuadrados", lead.quote().squareMeters() == null ? "-" : String.valueOf(lead.quote().squareMeters()), labelFont, valueFont));
        project.addElement(detailLine("Producto", safe(lead.quote().productName()), labelFont, valueFont));

        section.addCell(customer);
        section.addCell(project);
        document.add(section);
    }

    private void addItemsTable(
            Document document,
            Lead lead,
            Font sectionFont,
            Font smallBold,
            Font valueFont,
            Font totalFont
    ) throws DocumentException {
        document.add(new Paragraph("Detalle económico", sectionFont));

        PdfPTable table = new PdfPTable(new float[]{3.4f, 0.9f, 1.3f, 1.4f});
        table.setWidthPercentage(100);
        table.setSpacingBefore(8);

        table.addCell(tableHeader("Descripción", smallBold));
        table.addCell(tableHeader("Cant.", smallBold));
        table.addCell(tableHeader("Precio unit.", smallBold));
        table.addCell(tableHeader("Subtotal", smallBold));

        for (QuoteLineItem item : lead.quote().items()) {
            table.addCell(tableValue(item.description(), valueFont, Element.ALIGN_LEFT));
            table.addCell(tableValue(String.valueOf(item.quantity()), valueFont, Element.ALIGN_CENTER));
            table.addCell(tableValue(money(lead, item.unitPrice()), valueFont, Element.ALIGN_RIGHT));
            table.addCell(tableValue(money(lead, item.subtotal()), valueFont, Element.ALIGN_RIGHT));
        }

        document.add(table);

        PdfPTable totals = new PdfPTable(new float[]{2.5f, 1f});
        totals.setWidthPercentage(42);
        totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totals.setSpacingBefore(10);

        totals.addCell(totalLabel("Subtotal"));
        totals.addCell(totalValue(money(lead, lead.quote().subtotal()), valueFont));
        totals.addCell(totalLabel("Flete"));
        totals.addCell(totalValue(money(lead, lead.quote().freight()), valueFont));
        totals.addCell(totalLabel("Descuento"));
        totals.addCell(totalValue(money(lead, lead.quote().discount()), valueFont));
        totals.addCell(totalLabelStrong("Total"));
        totals.addCell(totalValue(money(lead, lead.quote().total()), totalFont));

        document.add(totals);
    }

    private void addTermsBlock(
            Document document,
            Lead lead,
            Font sectionFont,
            Font smallFont,
            Font smallBold
    ) throws DocumentException {
        PdfPTable terms = new PdfPTable(new float[]{1f, 1f});
        terms.setWidthPercentage(100);

        PdfPCell payment = framedCell();
        payment.addElement(new Paragraph("Condiciones de pago", sectionFont));
        payment.addElement(new Paragraph("Validez del presupuesto: " + validityLabel() + ".", smallFont));
        payment.addElement(new Paragraph("Las formas de pago se coordinan con tu asesor comercial.", smallFont));
        payment.addElement(new Paragraph("Materiales: 30% al momento de recibirlos en obra.", smallFont));

        PdfPCell delivery = framedCell();
        delivery.addElement(new Paragraph("Condiciones de entrega", sectionFont));
        delivery.addElement(new Paragraph("La entrega y la instalación se coordinan una vez confirmada la propuesta.", smallFont));
        delivery.addElement(new Paragraph("Ubicación de referencia: " + safe(lead.quote().location()), smallFont));
        delivery.addElement(new Paragraph("Moneda de referencia: " + safe(lead.quote().currency()), smallBold));

        terms.addCell(payment);
        terms.addCell(delivery);
        document.add(terms);

        String observations = buildObservations(lead.quote());
        if (!observations.isBlank()) {
            addSpacing(document, 10);
            PdfPCell notes = framedCell();
            notes.addElement(new Paragraph("Observaciones", sectionFont));
            notes.addElement(new Paragraph(observations, smallFont));
            PdfPTable notesWrap = new PdfPTable(1);
            notesWrap.setWidthPercentage(100);
            notesWrap.addCell(notes);
            document.add(notesWrap);
        }
    }

    private void addFooter(Document document, Font smallFont) throws DocumentException {
        Paragraph footer = new Paragraph(footerLine(), smallFont);
        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);
    }

    private String headerTitle() {
        if (hasMeaningfulValue(brandingProperties.companyName())) {
            return "PRESUPUESTO " + brandingProperties.companyName().trim().toUpperCase();
        }
        return "PRESUPUESTO";
    }

    private String footerLine() {
        if (hasMeaningfulValue(brandingProperties.footerLine())) {
            return brandingProperties.footerLine().trim();
        }
        return "Presupuesto generado por el sistema";
    }

    private String validityLabel() {
        int validityDays = brandingProperties.validityDays() <= 0 ? 30 : brandingProperties.validityDays();
        return validityDays + " días";
    }

    private void addOptionalLine(PdfPCell cell, String label, String value, Font font) {
        if (!hasMeaningfulValue(value)) {
            return;
        }
        if (hasMeaningfulValue(label)) {
            cell.addElement(new Paragraph(label + ": " + value.trim(), font));
        } else {
            cell.addElement(new Paragraph(value.trim(), font));
        }
    }

    private PdfPCell summaryCell(String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(LIGHT_BLUE);
        cell.setBorderColor(BORDER);
        cell.setPadding(10);
        cell.addElement(new Paragraph(label, labelFont));
        cell.addElement(new Paragraph(value, valueFont));
        return cell;
    }

    private Paragraph detailLine(String label, String value, Font labelFont, Font valueFont) {
        Paragraph line = new Paragraph();
        line.add(new Phrase(label + ": ", labelFont));
        line.add(new Phrase(value, valueFont));
        line.setSpacingAfter(5);
        return line;
    }

    private PdfPCell framedCell() {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(Color.WHITE);
        cell.setBorderColor(BORDER);
        cell.setPadding(14);
        return cell;
    }

    private PdfPCell tableHeader(String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(BRAND_BLUE);
        cell.setBorderColor(BRAND_BLUE);
        cell.setPadding(8);
        cell.setPhrase(new Phrase(value, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE)));
        return cell;
    }

    private PdfPCell tableValue(String value, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setHorizontalAlignment(align);
        cell.setBorderColor(BORDER);
        cell.setPadding(8);
        cell.setBackgroundColor(Color.WHITE);
        return cell;
    }

    private PdfPCell totalLabel(String label) {
        PdfPCell cell = new PdfPCell(new Phrase(label, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BRAND_BLUE)));
        cell.setPadding(7);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return cell;
    }

    private PdfPCell totalLabelStrong(String label) {
        PdfPCell cell = totalLabel(label);
        cell.setPhrase(new Phrase(label, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, BRAND_GREEN)));
        return cell;
    }

    private PdfPCell totalValue(String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setPadding(7);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return cell;
    }

    private void addSpacing(Document document, float size) throws DocumentException {
        Paragraph space = new Paragraph(" ");
        space.setSpacingAfter(size);
        document.add(space);
    }

    private Font whiteSmall() {
        return FontFactory.getFont(FontFactory.HELVETICA, 9, Color.WHITE);
    }

    private String buildObservations(Quote quote) {
        String notes = sanitizeCustomerFacingNotes(quote.notes());
        if (!notes.isBlank()) {
            return truncateNotes(notes);
        }

        return "Presupuesto generado con la información comercial confirmada para esta propuesta.";
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String truncateNotes(String value) {
        String normalized = value.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 500) {
            return normalized;
        }
        return normalized.substring(0, 497) + "...";
    }

    private String money(Lead lead, BigDecimal value) {
        return lead.quote().currency() + " " + value.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean hasMeaningfulValue(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.trim();
        return !normalized.equalsIgnoreCase("Formulario web")
                && !normalized.equalsIgnoreCase("Cotización web")
                && !normalized.equals("-");
    }

    private String sanitizeCustomerFacingNotes(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String normalized = value.trim();
        if (normalized.equalsIgnoreCase("Solicitud desde formulario web")) {
            return "";
        }
        if (normalized.contains("Detalle del formulario:")) {
            return "";
        }
        if (normalized.matches("(?is).*\\b(nombre|cliente|email|correo|telefono|tel|celular|producto|servicio|ubicacion|ubicación|metros cuadrados|m2|mts2|precio|price|urgencia|prioridad|detalle|moneda|descuento|flete)\\s*[:=-].*")) {
            return "";
        }

        return normalized;
    }
}
