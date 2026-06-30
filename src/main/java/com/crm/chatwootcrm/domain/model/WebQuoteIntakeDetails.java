package com.crm.chatwootcrm.domain.model;

import java.math.BigDecimal;
import java.util.List;

public record WebQuoteIntakeDetails(
        String tipoSolicitud,
        String accion,
        String moneda,
        String tipoProyecto,
        String aplicacion,
        String nucleo,
        Integer espesorMm,
        String terminacionInterior,
        String departamento,
        BigDecimal distanciaEstimadaKm,
        String accesoLogistico,
        String urgencia,
        String instalacion,
        String alturaMontaje,
        BigDecimal largo,
        BigDecimal ancho,
        BigDecimal metrosCuadrados,
        BigDecimal metrosCuadradosConMerma,
        Integer panelesCantidadReferencia,
        BigDecimal precioMaterialBaseM2Usd,
        Breakdown desglose,
        List<String> supuestos
) {

    public record Breakdown(
            MinMax materiales,
            MinMax accesorios,
            MinMax manoDeObra,
            MinMax leyesSociales,
            MinMax flete,
            MinMax total
    ) {
    }

    public record MinMax(
            BigDecimal minimo,
            BigDecimal maximo
    ) {
    }
}
