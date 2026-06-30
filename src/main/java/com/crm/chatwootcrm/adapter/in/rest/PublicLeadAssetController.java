package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.port.out.PdfGeneratorPort;
import com.crm.chatwootcrm.domain.model.Lead;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/public/leads")
public class PublicLeadAssetController {

    private final LeadRepository leadRepository;
    private final PdfGeneratorPort pdfGeneratorPort;

    public PublicLeadAssetController(LeadRepository leadRepository, PdfGeneratorPort pdfGeneratorPort) {
        this.leadRepository = leadRepository;
        this.pdfGeneratorPort = pdfGeneratorPort;
    }

    @GetMapping("/{leadId}/pdf")
    public ResponseEntity<byte[]> publicPdf(@PathVariable UUID leadId) {
        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() -> new LeadNotFoundException(leadId));

        if (lead.pdfBytes() == null) {
            byte[] pdf = pdfGeneratorPort.generate(lead);
            lead.attachPdf("quote-" + lead.id() + ".pdf", pdf);
            leadRepository.save(lead);
        }

        return ResponseEntity.status(HttpStatus.OK)
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(lead.pdfFileName() == null ? "quote.pdf" : lead.pdfFileName())
                                .build()
                                .toString()
                )
                .body(lead.pdfBytes());
    }
}
