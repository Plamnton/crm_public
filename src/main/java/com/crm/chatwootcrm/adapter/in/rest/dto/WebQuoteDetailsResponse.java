package com.crm.chatwootcrm.adapter.in.rest.dto;

import com.crm.chatwootcrm.domain.model.WebQuoteIntakeDetails;

import java.math.BigDecimal;
import java.util.List;

public record WebQuoteDetailsResponse(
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
        BreakdownResponse desglose,
        List<String> supuestos
) {

    public static WebQuoteDetailsResponse from(WebQuoteIntakeDetails details) {
        if (details == null) {
            return null;
        }
        return new WebQuoteDetailsResponse(
                details.tipoSolicitud(),
                details.accion(),
                details.moneda(),
                details.tipoProyecto(),
                details.aplicacion(),
                details.nucleo(),
                details.espesorMm(),
                details.terminacionInterior(),
                details.departamento(),
                details.distanciaEstimadaKm(),
                details.accesoLogistico(),
                details.urgencia(),
                details.instalacion(),
                details.alturaMontaje(),
                details.largo(),
                details.ancho(),
                details.metrosCuadrados(),
                details.metrosCuadradosConMerma(),
                details.panelesCantidadReferencia(),
                details.precioMaterialBaseM2Usd(),
                BreakdownResponse.from(details.desglose()),
                details.supuestos()
        );
    }

    public record BreakdownResponse(
            MinMaxResponse materiales,
            MinMaxResponse accesorios,
            MinMaxResponse manoDeObra,
            MinMaxResponse leyesSociales,
            MinMaxResponse flete,
            MinMaxResponse total
    ) {
        public static BreakdownResponse from(WebQuoteIntakeDetails.Breakdown breakdown) {
            if (breakdown == null) {
                return null;
            }
            return new BreakdownResponse(
                    MinMaxResponse.from(breakdown.materiales()),
                    MinMaxResponse.from(breakdown.accesorios()),
                    MinMaxResponse.from(breakdown.manoDeObra()),
                    MinMaxResponse.from(breakdown.leyesSociales()),
                    MinMaxResponse.from(breakdown.flete()),
                    MinMaxResponse.from(breakdown.total())
            );
        }
    }

    public record MinMaxResponse(
            BigDecimal minimo,
            BigDecimal maximo
    ) {
        public static MinMaxResponse from(WebQuoteIntakeDetails.MinMax minMax) {
            if (minMax == null) {
                return null;
            }
            return new MinMaxResponse(minMax.minimo(), minMax.maximo());
        }
    }
}
