package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.adapter.in.rest.dto.LeadResponse;
import com.crm.chatwootcrm.application.port.in.WebQuoteIntakeUseCase;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.WebQuoteIntakeDetails;
import org.springframework.util.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@RestController
@RequestMapping("/api/v1/intake")
public class WebQuoteIntakeController {

    private final WebQuoteIntakeUseCase webQuoteIntakeUseCase;

    public WebQuoteIntakeController(WebQuoteIntakeUseCase webQuoteIntakeUseCase) {
        this.webQuoteIntakeUseCase = webQuoteIntakeUseCase;
    }

    @PostMapping("/web-quote")
    @ResponseStatus(HttpStatus.CREATED)
    public LeadResponse intake(@RequestBody WebQuoteIntakeRequest request) {
        String customerName = firstNonBlank(
                request.customerName(),
                request.nombre(),
                request.contacto() == null ? null : request.contacto().nombre(),
                request.body() == null ? null : request.body().nombre()
        );
        String customerPhone = firstNonBlank(
                request.customerPhone(),
                request.telefono(),
                request.contacto() == null ? null : request.contacto().telefono(),
                request.body() == null ? null : request.body().telefono()
        );

        Integer squareMeters = firstNonNull(
                request.squareMeters(),
                toMetersInt(request.metrosCuadrados()),
                request.body() == null ? null : request.body().metrosCuadrados(),
                toMetersInt(request.metrosCuadradosConMerma()),
                toMetersInt(request.metrosCuadradosDecimal()),
                request.cotizacionManual() == null || request.cotizacionManual().superficie() == null
                        ? null
                        : toMetersInt(request.cotizacionManual().superficie().m2ConMerma()),
                request.cotizacionManual() == null || request.cotizacionManual().superficie() == null
                        ? null
                        : toMetersInt(request.cotizacionManual().superficie().m2())
        );

        String location = firstNonBlank(
                request.location(),
                request.ubicacion(),
                request.departamento(),
                request.body() == null ? null : request.body().ubicacion()
        );

        String urgency = firstNonBlank(
                request.urgency(),
                request.urgencia(),
                request.body() == null ? null : request.body().urgencia()
        );

        String installation = firstNonBlank(
                request.installation(),
                request.instalacion(),
                request.body() == null ? null : request.body().instalacion()
        );

        BigDecimal minimum = firstNonNull(
                request.estimatedMinimumUsd(),
                request.body() == null ? null : request.body().estimatedMinimumUsd(),
                request.total() == null ? null : request.total().minimo(),
                request.body() == null || request.body().total() == null ? null : request.body().total().minimo(),
                request.desglose() == null || request.desglose().total() == null ? null : request.desglose().total().minimo(),
                request.cotizacionManual() == null || request.cotizacionManual().total() == null ? null : request.cotizacionManual().total().minimo(),
                request.estimacionAsistida() == null || request.estimacionAsistida().total() == null ? null : request.estimacionAsistida().total().minimo(),
                request.estimacion() == null || request.estimacion().total() == null ? null : request.estimacion().total().minimo()
        );
        BigDecimal maximum = firstNonNull(
                request.estimatedMaximumUsd(),
                request.body() == null ? null : request.body().estimatedMaximumUsd(),
                request.total() == null ? null : request.total().maximo(),
                request.body() == null || request.body().total() == null ? null : request.body().total().maximo(),
                request.desglose() == null || request.desglose().total() == null ? null : request.desglose().total().maximo(),
                request.cotizacionManual() == null || request.cotizacionManual().total() == null ? null : request.cotizacionManual().total().maximo(),
                request.estimacionAsistida() == null || request.estimacionAsistida().total() == null ? null : request.estimacionAsistida().total().maximo(),
                request.estimacion() == null || request.estimacion().total() == null ? null : request.estimacion().total().maximo()
        );

        String message = firstNonBlank(
                request.message(),
                request.body() == null ? null : request.body().message(),
                request.resumenCotizacion(),
                request.estimacionAsistida() == null ? null : request.estimacionAsistida().resumen(),
                request.descripcionProyecto(),
                supuestosToMessage(request.supuestos()),
                buildIsopanelSummary(request)
        );

        if (!StringUtils.hasText(customerName)) {
            throw new IllegalArgumentException("Customer name is required");
        }
        if (!StringUtils.hasText(customerPhone)) {
            throw new IllegalArgumentException("Customer phone is required");
        }

        WebQuoteIntakeDetails details = buildDetails(request);

        Lead lead = webQuoteIntakeUseCase.intake(
                customerName,
                customerPhone,
                squareMeters,
                location,
                urgency,
                installation,
                minimum,
                maximum,
                message,
                details
        );
        return LeadMapper.toResponse(lead);
    }

    public record WebQuoteIntakeRequest(
            String customerName,
            String customerPhone,
            Integer squareMeters,
            String location,
            String urgency,
            String installation,
            BigDecimal estimatedMinimumUsd,
            BigDecimal estimatedMaximumUsd,
            String message,
            String nombre,
            String telefono,
            BigDecimal metrosCuadrados,
            BigDecimal metrosCuadradosDecimal,
            BigDecimal metrosCuadradosConMerma,
            String ubicacion,
            String urgencia,
            String instalacion,
            TotalPayload total,
            WebFormPayload body,
            String origen,
            String pagina,
            String timestamp,
            String resumenCotizacion,
            String descripcionProyecto,
            String tipoSolicitud,
            String accion,
            String moneda,
            ContactoPayload contacto,
            String tipoProyecto,
            String aplicacion,
            String nucleo,
            Integer espesorMm,
            String terminacionInterior,
            String departamento,
            BigDecimal distanciaEstimadaKm,
            String accesoLogistico,
            String alturaMontaje,
            BigDecimal largo,
            BigDecimal ancho,
            Integer panelesCantidadReferencia,
            BigDecimal precioMaterialBaseM2Usd,
            DesglosePayload desglose,
            List<String> supuestos,
            FormularioPayload formulario,
            CotizacionManualPayload cotizacionManual,
            EstimacionAsistidaPayload estimacionAsistida,
            EstimacionPayload estimacion,
            ModuloDetallePayload moduloDetalle
    ) {
    }

    public record ContactoPayload(
            String nombre,
            String telefono
    ) {
    }

    public record MinMaxPayload(
            BigDecimal minimo,
            BigDecimal maximo
    ) {
    }

    public record DesglosePayload(
            MinMaxPayload materiales,
            MinMaxPayload accesorios,
            MinMaxPayload manoDeObra,
            MinMaxPayload leyesSociales,
            MinMaxPayload flete,
            MinMaxPayload total
    ) {
    }

    public record SuperficiePayload(
            BigDecimal ancho,
            BigDecimal largo,
            BigDecimal m2,
            BigDecimal m2ConMerma
    ) {
    }

    public record CotizacionManualPayload(
            SuperficiePayload superficie,
            Integer panelesCantidad,
            BigDecimal materialBaseM2Usd,
            BigDecimal distanciaEstimadaKm,
            MinMaxPayload costoMateriales,
            MinMaxPayload costoAccesorios,
            MinMaxPayload costoInstalacion,
            MinMaxPayload costoLeyesSociales,
            MinMaxPayload costoFlete,
            MinMaxPayload total,
            List<String> supuestos
    ) {
    }

    public record LabelValuePayload(
            String label,
            String value
    ) {
    }

    public record EstimacionAsistidaPayload(
            String resumen,
            List<LabelValuePayload> camposDetectados,
            List<String> camposFaltantes,
            List<String> supuestos,
            FormularioPayload camposFormulario,
            DesglosePayload desglose,
            TotalPayload total
    ) {
    }

    public record EstimacionPayload(
            MinMaxPayload modulo,
            MinMaxPayload flete,
            MinMaxPayload total
    ) {
    }

    public record ModuloDetallePayload(
            String slug,
            String titulo,
            String tamano,
            BigDecimal baseEstimateUyu,
            BigDecimal baseEstimateUsd,
            String descripcion,
            List<String> detalles,
            List<String> incluye,
            List<String> idealPara,
            String opcionales,
            String notaTransporte
    ) {
    }

    public record FormularioPayload(
            String tipoProyecto,
            String aplicacion,
            String largo,
            String ancho,
            String espesor,
            String nucleo,
            String terminacionInterior,
            String departamento,
            String accesoLogistico,
            String urgencia,
            String instalacion,
            String alturaMontaje
    ) {
    }

    public record TotalPayload(
            BigDecimal minimo,
            BigDecimal maximo
    ) {
    }

    public record WebFormPayload(
            String nombre,
            String telefono,
            Integer metrosCuadrados,
            String ubicacion,
            String urgencia,
            String instalacion,
            BigDecimal estimatedMinimumUsd,
            BigDecimal estimatedMaximumUsd,
            String message,
            TotalPayload total
    ) {
    }

    @SafeVarargs
    private static <T> T firstNonNull(T... values) {
        for (T value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static Integer toMetersInt(BigDecimal value) {
        if (value == null) {
            return null;
        }
        return value.setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private static String supuestosToMessage(List<String> supuestos) {
        if (supuestos == null || supuestos.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder("Supuestos:");
        for (String supuesto : supuestos) {
            if (StringUtils.hasText(supuesto)) {
                builder.append("\n- ").append(supuesto.trim());
            }
        }
        return builder.length() == "Supuestos:".length() ? null : builder.toString();
    }

    private static WebQuoteIntakeDetails buildDetails(WebQuoteIntakeRequest request) {
        if (request == null) {
            return null;
        }

        WebQuoteIntakeDetails.Breakdown breakdown = null;
        DesglosePayload preferredBreakdown = firstNonNull(
                request.desglose(),
                request.cotizacionManual() == null ? null : toDesglosePayload(request.cotizacionManual()),
                request.estimacionAsistida() == null ? null : request.estimacionAsistida().desglose()
        );
        if (preferredBreakdown != null) {
            breakdown = new WebQuoteIntakeDetails.Breakdown(
                    toMinMax(preferredBreakdown.materiales()),
                    toMinMax(preferredBreakdown.accesorios()),
                    toMinMax(preferredBreakdown.manoDeObra()),
                    toMinMax(preferredBreakdown.leyesSociales()),
                    toMinMax(preferredBreakdown.flete()),
                    toMinMax(preferredBreakdown.total())
            );
        }

        FormularioPayload preferredForm = firstNonNull(
                request.formulario(),
                request.estimacionAsistida() == null ? null : request.estimacionAsistida().camposFormulario()
        );

        List<String> preferredSupuestos = firstNonEmptyList(
                request.supuestos(),
                request.cotizacionManual() == null ? null : request.cotizacionManual().supuestos(),
                request.estimacionAsistida() == null ? null : request.estimacionAsistida().supuestos()
        );

        boolean hasAny = StringUtils.hasText(request.tipoSolicitud())
                || StringUtils.hasText(request.accion())
                || StringUtils.hasText(request.moneda())
                || StringUtils.hasText(request.tipoProyecto())
                || StringUtils.hasText(request.aplicacion())
                || StringUtils.hasText(request.nucleo())
                || request.espesorMm() != null
                || StringUtils.hasText(request.terminacionInterior())
                || StringUtils.hasText(request.departamento())
                || request.distanciaEstimadaKm() != null
                || StringUtils.hasText(request.accesoLogistico())
                || StringUtils.hasText(request.urgencia())
                || StringUtils.hasText(request.instalacion())
                || StringUtils.hasText(request.alturaMontaje())
                || request.largo() != null
                || request.ancho() != null
                || request.metrosCuadrados() != null
                || request.metrosCuadradosConMerma() != null
                || request.panelesCantidadReferencia() != null
                || request.precioMaterialBaseM2Usd() != null
                || breakdown != null
                || (preferredSupuestos != null && !preferredSupuestos.isEmpty())
                || preferredForm != null
                || request.cotizacionManual() != null
                || request.estimacionAsistida() != null
                || request.estimacion() != null
                || request.moduloDetalle() != null;

        if (!hasAny) {
            return null;
        }

        return new WebQuoteIntakeDetails(
                request.tipoSolicitud(),
                request.accion(),
                request.moneda(),
                firstNonBlank(request.tipoProyecto(), preferredForm == null ? null : preferredForm.tipoProyecto()),
                firstNonBlank(request.aplicacion(), preferredForm == null ? null : preferredForm.aplicacion()),
                firstNonBlank(request.nucleo(), preferredForm == null ? null : preferredForm.nucleo()),
                request.espesorMm(),
                firstNonBlank(request.terminacionInterior(), preferredForm == null ? null : preferredForm.terminacionInterior()),
                firstNonBlank(request.departamento(), preferredForm == null ? null : preferredForm.departamento()),
                firstNonNull(request.distanciaEstimadaKm(), request.cotizacionManual() == null ? null : request.cotizacionManual().distanciaEstimadaKm()),
                firstNonBlank(request.accesoLogistico(), preferredForm == null ? null : preferredForm.accesoLogistico()),
                request.urgencia(),
                request.instalacion(),
                firstNonBlank(request.alturaMontaje(), preferredForm == null ? null : preferredForm.alturaMontaje()),
                firstNonNull(request.largo(), request.cotizacionManual() == null || request.cotizacionManual().superficie() == null ? null : request.cotizacionManual().superficie().largo()),
                firstNonNull(request.ancho(), request.cotizacionManual() == null || request.cotizacionManual().superficie() == null ? null : request.cotizacionManual().superficie().ancho()),
                firstNonNull(request.metrosCuadrados(), request.cotizacionManual() == null || request.cotizacionManual().superficie() == null ? null : request.cotizacionManual().superficie().m2()),
                firstNonNull(request.metrosCuadradosConMerma(), request.cotizacionManual() == null || request.cotizacionManual().superficie() == null ? null : request.cotizacionManual().superficie().m2ConMerma()),
                firstNonNull(request.panelesCantidadReferencia(), request.cotizacionManual() == null ? null : request.cotizacionManual().panelesCantidad()),
                firstNonNull(request.precioMaterialBaseM2Usd(), request.cotizacionManual() == null ? null : request.cotizacionManual().materialBaseM2Usd()),
                breakdown,
                preferredSupuestos
        );
    }

    @SafeVarargs
    private static <T> List<T> firstNonEmptyList(List<T>... values) {
        for (List<T> value : values) {
            if (value != null && !value.isEmpty()) {
                return value;
            }
        }
        return null;
    }

    private static WebQuoteIntakeDetails.MinMax toMinMax(MinMaxPayload payload) {
        if (payload == null) {
            return null;
        }
        return new WebQuoteIntakeDetails.MinMax(payload.minimo(), payload.maximo());
    }

    private static DesglosePayload toDesglosePayload(CotizacionManualPayload payload) {
        if (payload == null) {
            return null;
        }
        return new DesglosePayload(
                payload.costoMateriales(),
                payload.costoAccesorios(),
                payload.costoInstalacion(),
                payload.costoLeyesSociales(),
                payload.costoFlete(),
                payload.total()
        );
    }

    private static String buildIsopanelSummary(WebQuoteIntakeRequest request) {
        if (request == null) {
            return null;
        }
        boolean hasSignal = StringUtils.hasText(request.tipoSolicitud())
                || StringUtils.hasText(request.tipoProyecto())
                || StringUtils.hasText(request.aplicacion())
                || request.desglose() != null
                || request.formulario() != null
                || request.cotizacionManual() != null
                || request.estimacionAsistida() != null
                || request.estimacion() != null
                || request.moduloDetalle() != null
                || StringUtils.hasText(request.resumenCotizacion())
                || StringUtils.hasText(request.descripcionProyecto());
        if (!hasSignal) {
            return null;
        }

        FormularioPayload preferredForm = firstNonNull(
                request.formulario(),
                request.estimacionAsistida() == null ? null : request.estimacionAsistida().camposFormulario()
        );
        DesglosePayload preferredBreakdown = firstNonNull(
                request.desglose(),
                request.cotizacionManual() == null ? null : toDesglosePayload(request.cotizacionManual()),
                request.estimacionAsistida() == null ? null : request.estimacionAsistida().desglose()
        );
        List<String> preferredSupuestos = firstNonEmptyList(
                request.supuestos(),
                request.cotizacionManual() == null ? null : request.cotizacionManual().supuestos(),
                request.estimacionAsistida() == null ? null : request.estimacionAsistida().supuestos()
        );

        StringBuilder builder = new StringBuilder();
        if (StringUtils.hasText(request.origen())) {
            builder.append("Origen: ").append(request.origen().trim()).append("\n");
        }
        if (StringUtils.hasText(request.pagina())) {
            builder.append("Página: ").append(request.pagina().trim()).append("\n");
        }
        if (StringUtils.hasText(request.tipoSolicitud())) {
            builder.append("Tipo de solicitud: ").append(request.tipoSolicitud().trim()).append("\n");
        }
        if (StringUtils.hasText(request.accion())) {
            builder.append("Acción: ").append(request.accion().trim()).append("\n");
        }
        if (StringUtils.hasText(request.moneda())) {
            builder.append("Moneda: ").append(request.moneda().trim()).append("\n");
        }
        if (StringUtils.hasText(request.resumenCotizacion())) {
            builder.append("Resumen de cotización: ").append(request.resumenCotizacion().trim()).append("\n");
        }
        if (StringUtils.hasText(request.descripcionProyecto())) {
            builder.append("Descripción del proyecto: ").append(request.descripcionProyecto().trim()).append("\n");
        }
        if (request.estimacionAsistida() != null && StringUtils.hasText(request.estimacionAsistida().resumen())) {
            builder.append("Resumen IA: ").append(request.estimacionAsistida().resumen().trim()).append("\n");
        }
        if (request.moduloDetalle() != null && StringUtils.hasText(request.moduloDetalle().titulo())) {
            builder.append("Módulo: ").append(request.moduloDetalle().titulo().trim()).append("\n");
        }
        if (request.moduloDetalle() != null && StringUtils.hasText(request.moduloDetalle().tamano())) {
            builder.append("Tamaño del módulo: ").append(request.moduloDetalle().tamano().trim()).append("\n");
        }
        String tipoProyecto = firstNonBlank(request.tipoProyecto(), preferredForm == null ? null : preferredForm.tipoProyecto());
        if (StringUtils.hasText(tipoProyecto)) {
            builder.append("Tipo de proyecto: ").append(tipoProyecto.trim()).append("\n");
        }
        String aplicacion = firstNonBlank(request.aplicacion(), preferredForm == null ? null : preferredForm.aplicacion());
        if (StringUtils.hasText(aplicacion)) {
            builder.append("Aplicación: ").append(aplicacion.trim()).append("\n");
        }
        String nucleo = firstNonBlank(request.nucleo(), preferredForm == null ? null : preferredForm.nucleo());
        if (StringUtils.hasText(nucleo)) {
            builder.append("Núcleo: ").append(nucleo.trim()).append("\n");
        }
        if (request.espesorMm() != null) {
            builder.append("Espesor: ").append(request.espesorMm()).append(" mm\n");
        }
        String terminacionInterior = firstNonBlank(
                request.terminacionInterior(),
                preferredForm == null ? null : preferredForm.terminacionInterior()
        );
        if (StringUtils.hasText(terminacionInterior)) {
            builder.append("Terminación interior: ").append(terminacionInterior.trim()).append("\n");
        }
        String departamento = firstNonBlank(request.departamento(), preferredForm == null ? null : preferredForm.departamento());
        if (StringUtils.hasText(departamento)) {
            builder.append("Departamento: ").append(departamento.trim()).append("\n");
        }
        BigDecimal distanciaEstimadaKm = firstNonNull(
                request.distanciaEstimadaKm(),
                request.cotizacionManual() == null ? null : request.cotizacionManual().distanciaEstimadaKm()
        );
        if (distanciaEstimadaKm != null) {
            builder.append("Distancia estimada: ").append(distanciaEstimadaKm).append(" km\n");
        }
        String accesoLogistico = firstNonBlank(request.accesoLogistico(), preferredForm == null ? null : preferredForm.accesoLogistico());
        if (StringUtils.hasText(accesoLogistico)) {
            builder.append("Acceso logístico: ").append(accesoLogistico.trim()).append("\n");
        }
        String alturaMontaje = firstNonBlank(request.alturaMontaje(), preferredForm == null ? null : preferredForm.alturaMontaje());
        if (StringUtils.hasText(alturaMontaje)) {
            builder.append("Altura de montaje: ").append(alturaMontaje.trim()).append("\n");
        }
        BigDecimal largo = firstNonNull(
                request.largo(),
                request.cotizacionManual() == null || request.cotizacionManual().superficie() == null ? null : request.cotizacionManual().superficie().largo()
        );
        BigDecimal ancho = firstNonNull(
                request.ancho(),
                request.cotizacionManual() == null || request.cotizacionManual().superficie() == null ? null : request.cotizacionManual().superficie().ancho()
        );
        if (largo != null && ancho != null) {
            builder.append("Medidas: ").append(largo).append(" x ").append(ancho).append("\n");
        }
        BigDecimal metrosCuadradosConMerma = firstNonNull(
                request.metrosCuadradosConMerma(),
                request.cotizacionManual() == null || request.cotizacionManual().superficie() == null ? null : request.cotizacionManual().superficie().m2ConMerma()
        );
        BigDecimal metrosCuadrados = firstNonNull(
                request.metrosCuadrados(),
                request.cotizacionManual() == null || request.cotizacionManual().superficie() == null ? null : request.cotizacionManual().superficie().m2()
        );
        if (metrosCuadradosConMerma != null) {
            builder.append("Metros cuadrados (con merma): ").append(metrosCuadradosConMerma).append("\n");
        } else if (metrosCuadrados != null) {
            builder.append("Metros cuadrados: ").append(metrosCuadrados).append("\n");
        } else if (request.metrosCuadradosDecimal() != null) {
            builder.append("Metros cuadrados: ").append(request.metrosCuadradosDecimal()).append("\n");
        }
        Integer panelesCantidad = firstNonNull(
                request.panelesCantidadReferencia(),
                request.cotizacionManual() == null ? null : request.cotizacionManual().panelesCantidad()
        );
        if (panelesCantidad != null) {
            builder.append("Paneles (referencia): ").append(panelesCantidad).append("\n");
        }
        BigDecimal materialBase = firstNonNull(
                request.precioMaterialBaseM2Usd(),
                request.cotizacionManual() == null ? null : request.cotizacionManual().materialBaseM2Usd()
        );
        if (materialBase != null) {
            builder.append("Precio material base (USD/m²): ").append(materialBase).append("\n");
        }

        if (preferredBreakdown != null) {
            builder.append("\nDesglose (USD, rango mínimo/máximo):\n");
            appendMinMax(builder, "Materiales", preferredBreakdown.materiales());
            appendMinMax(builder, "Accesorios", preferredBreakdown.accesorios());
            appendMinMax(builder, "Mano de obra", preferredBreakdown.manoDeObra());
            appendMinMax(builder, "Leyes sociales", preferredBreakdown.leyesSociales());
            appendMinMax(builder, "Flete", preferredBreakdown.flete());
            appendMinMax(builder, "Total", preferredBreakdown.total());
        }

        if (preferredSupuestos != null && !preferredSupuestos.isEmpty()) {
            builder.append("\nSupuestos:\n");
            for (String supuesto : preferredSupuestos) {
                if (StringUtils.hasText(supuesto)) {
                    builder.append("- ").append(supuesto.trim()).append("\n");
                }
            }
        }

        return builder.toString().trim();
    }

    private static void appendMinMax(StringBuilder builder, String label, MinMaxPayload payload) {
        if (payload == null || (payload.minimo() == null && payload.maximo() == null)) {
            return;
        }
        builder.append("- ").append(label).append(": ");
        builder.append(payload.minimo() == null ? "-" : payload.minimo());
        builder.append(" / ");
        builder.append(payload.maximo() == null ? "-" : payload.maximo());
        builder.append("\n");
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return null;
    }
}
