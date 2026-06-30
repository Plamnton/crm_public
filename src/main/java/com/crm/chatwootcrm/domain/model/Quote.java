package com.crm.chatwootcrm.domain.model;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Cotización editable asociada a un lead.
 *
 * <p>Aquí se guarda la información comercial que finalmente se muestra en el
 * panel y en el PDF: cliente, producto, ítems, descuentos, flete y moneda.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public final class Quote {

    private final String customerName;
    private final String customerPhone;
    private final String customerEmail;
    private final String productName;
    private final String projectType;
    private final String location;
    private final Integer squareMeters;
    private final BigDecimal freight;
    private final String notes;
    private final List<QuoteLineItem> items;
    private final BigDecimal discount;
    private final String currency;

    @JsonCreator
    public Quote(
            @JsonProperty("customerName") String customerName,
            @JsonProperty("customerPhone") String customerPhone,
            @JsonProperty("customerEmail") String customerEmail,
            @JsonProperty("productName") String productName,
            @JsonProperty("projectType") String projectType,
            @JsonProperty("location") String location,
            @JsonProperty("squareMeters") Integer squareMeters,
            @JsonProperty("freight") BigDecimal freight,
            @JsonProperty("notes") String notes,
            @JsonProperty("items") List<QuoteLineItem> items,
            @JsonProperty("discount") BigDecimal discount,
            @JsonProperty("currency") String currency
    ) {
        // Se asignan valores por defecto para que la cotización sea robusta aun
        // cuando lleguen campos incompletos desde formularios o integraciones.
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerEmail = customerEmail;
        this.productName = productName;
        this.projectType = projectType;
        this.location = location;
        this.squareMeters = squareMeters;
        this.freight = freight == null ? BigDecimal.ZERO : freight;
        this.notes = notes;
        this.items = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(items, "items is required")));
        this.discount = discount == null ? BigDecimal.ZERO : discount;
        this.currency = currency == null || currency.isBlank() ? "USD" : currency;
    }

    public String customerName() {
        return customerName;
    }

    public String customerPhone() {
        return customerPhone;
    }

    public String customerEmail() {
        return customerEmail;
    }

    public String productName() {
        return productName;
    }

    public String projectType() {
        return projectType;
    }

    public String location() {
        return location;
    }

    public Integer squareMeters() {
        return squareMeters;
    }

    public BigDecimal freight() {
        return freight;
    }

    public String notes() {
        return notes;
    }

    public List<QuoteLineItem> items() {
        return items;
    }

    public BigDecimal discount() {
        return discount;
    }

    public String currency() {
        return currency;
    }

    public BigDecimal subtotal() {
        // El subtotal sale únicamente de sumar los ítems, sin considerar flete
        // ni descuento.
        return items.stream()
                .map(QuoteLineItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal total() {
        // Fórmula comercial final: subtotal + flete - descuento.
        return subtotal().add(freight).subtract(discount);
    }
}
