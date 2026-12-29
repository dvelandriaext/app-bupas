package co.com.coexito.bupas.feature.certificate.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.com.coexito.bupas.R
import co.com.coexito.bupas.core.designsystem.components.BupasPrimaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasSecondaryButton
import co.com.coexito.bupas.core.designsystem.components.BupasSectionCard
import co.com.coexito.bupas.core.designsystem.components.SignaturePadWidget
import co.com.coexito.bupas.core.designsystem.theme.BupasTheme
import co.com.coexito.bupas.feature.certificate.domain.model.ActaRespel
import co.com.coexito.bupas.feature.certificate.domain.model.DatosGeneradorActa
import co.com.coexito.bupas.feature.certificate.domain.model.DatosTransporteOtmActa
import co.com.coexito.bupas.domain.shared.EstadoEnvioActa
import co.com.coexito.bupas.domain.shared.EstadoGeneracionActa
import co.com.coexito.bupas.feature.certificate.domain.model.ItemResiduoActa
import co.com.coexito.bupas.feature.certificate.domain.model.ProvenienteActa
import java.util.Locale

/**
 * Sección de trazabilidad, estado de generación/envío de correo y acciones (HU-007 CA 2 y CA 3).
 */
@Composable
fun ActaTraceabilitySection(
    acta: ActaRespel,
    requiresContingencyRetry: Boolean,
    isRetryingContingency: Boolean,
    onViewPdfClick: () -> Unit,
    onDownloadPdfClick: () -> Unit,
    onRetryContingencyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BupasSectionCard(
        title = stringResource(R.string.acta_traceability_title),
        subtitle = stringResource(
            R.string.acta_traceability_subtitle,
            acta.numeroSolicitud,
            acta.identificadorOm,
            acta.cedi
        ),
        modifier = modifier
    ) {
        ActaStatusBadgesRow(
            estadoGeneracion = acta.estadoGeneracion,
            estadoEnvio = acta.notificacionCorreo.estadoEnvio
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_acta_number_channel, acta.canal.label),
            value = acta.numeroActa
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_pdf_file),
            value = acta.nombreArchivoPdf
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_client),
            value = stringResource(
                R.string.provenientes_item_title,
                acta.datosGenerador.razonSocial,
                acta.datosGenerador.nit
            )
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_email_subject),
            value = acta.notificacionCorreo.asunto
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_dest_emails),
            value = acta.notificacionCorreo.correosDestino.joinToString(", ")
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_generation_datetime),
            value = acta.fechaHoraGeneracion
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_send_datetime),
            value = acta.notificacionCorreo.fechaHoraEnvio
                ?: stringResource(R.string.value_send_pending)
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_driver_vehicle),
            value = stringResource(
                R.string.value_driver_vehicle,
                acta.datosTransporteOtm.conductorResponsable,
                acta.datosTransporteOtm.cedulaCiudadania,
                acta.datosTransporteOtm.placaVehiculo
            )
        )
        ActaErrorAndRetryBanner(acta = acta)
        ActaTraceabilityActions(
            acta = acta,
            requiresContingencyRetry = requiresContingencyRetry,
            isRetryingContingency = isRetryingContingency,
            onViewPdfClick = onViewPdfClick,
            onDownloadPdfClick = onDownloadPdfClick,
            onRetryContingencyClick = onRetryContingencyClick
        )
    }
}

@Composable
private fun ActaStatusBadgesRow(
    estadoGeneracion: EstadoGeneracionActa,
    estadoEnvio: EstadoEnvioActa
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BupasTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActaSemanticChip(
            label = stringResource(R.string.label_acta_state, estadoGeneracion.displayName),
            isSuccess = estadoGeneracion == EstadoGeneracionActa.GENERADA,
            modifier = Modifier.weight(1f)
        )
        ActaSemanticChip(
            label = stringResource(R.string.label_send_state, estadoEnvio.displayName),
            isSuccess = estadoEnvio == EstadoEnvioActa.ENVIADA,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActaSemanticChip(
    label: String,
    isSuccess: Boolean,
    modifier: Modifier = Modifier
) {
    val pair = if (isSuccess) {
        BupasTheme.extendedColors.recoleccionRealizada
    } else {
        BupasTheme.extendedColors.noRecolectada
    }
    Surface(
        modifier = modifier,
        color = pair.containerColor,
        contentColor = pair.contentColor,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(
                horizontal = BupasTheme.spacing.sm,
                vertical = BupasTheme.spacing.xs
            )
        )
    }
}

@Composable
private fun ActaErrorAndRetryBanner(acta: ActaRespel) {
    val errorText = acta.detalleErrorGeneracion ?: acta.notificacionCorreo.detalleErrorEnvio
    if (errorText.isNullOrBlank()) return

    val horas = acta.notificacionCorreo.planReintento.horasProgramadas
        .joinToString(", ") { "${it}h" }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, BupasTheme.extendedColors.errorBorderLighter)
    ) {
        Column(
            modifier = Modifier.padding(BupasTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xxs)
        ) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = stringResource(
                    R.string.acta_retry_plan,
                    acta.notificacionCorreo.planReintento.maxReintentos,
                    horas
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun ActaTraceabilityActions(
    acta: ActaRespel,
    requiresContingencyRetry: Boolean,
    isRetryingContingency: Boolean,
    onViewPdfClick: () -> Unit,
    onDownloadPdfClick: () -> Unit,
    onRetryContingencyClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
    ) {
        BupasPrimaryButton(
            text = stringResource(R.string.action_view_acta_file, acta.nombreArchivoPdf),
            onClick = onViewPdfClick,
            enabled = acta.canViewPdf
        )
        if (acta.canViewPdf) {
            BupasSecondaryButton(
                text = stringResource(R.string.action_download_pdf, acta.nombreArchivoPdf),
                onClick = onDownloadPdfClick
            )
        }
        if (requiresContingencyRetry) {
            BupasSecondaryButton(
                text = stringResource(R.string.action_retry_contingency),
                onClick = onRetryContingencyClick,
                enabled = !isRetryingContingency
            )
        }
    }
}

/**
 * Representación visual íntegra de las 9 secciones del Modelo Oficial del Acta Respel (`[NumeroActa].pdf`).
 */
@Composable
fun ActaOfficialPdfDocumentCard(
    acta: ActaRespel,
    modifier: Modifier = Modifier
) {
    BupasSectionCard(
        title = stringResource(R.string.official_doc_title, acta.nombreArchivoPdf),
        subtitle = stringResource(
            R.string.official_doc_subtitle,
            acta.fechaGeneracionDdMmYyyy,
            acta.numeroActa
        ),
        modifier = modifier
    ) {
        ActaHeaderBannerSection(acta = acta)
        ActaGeneratorDataSection(generador = acta.datosGenerador)
        ActaLegalResponsibilitySection(textoLegal = acta.textoResponsabilidadLegal)
        ActaWasteItemsGridSection(
            items = acta.itemsResiduos,
            totalCantidad = acta.totalCantidadRecolectada,
            totalPesoKg = acta.totalPesoKg
        )
        ActaProvenientesDocumentSection(
            aplicaProvenientes = acta.aplicaProvenientes,
            provenientes = acta.provenientes
        )
        ActaObservationsAndClassificationSection(
            observaciones = acta.observacionesRecoleccion,
            clasificacionRespel = acta.clasificacionRespel
        )
        ActaOtmTransportSection(transporte = acta.datosTransporteOtm)
        ActaPreliminaryDisclaimerSection(notaPreliminar = acta.notaAclaratoriaPreliminar)
    }
}

@Composable
private fun ActaHeaderBannerSection(acta: ActaRespel) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(BupasTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
        ) {
            Text(
                text = acta.tituloEncabezado,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(
                    R.string.doc_datetime_channel,
                    acta.fechaGeneracionDdMmYyyy,
                    acta.canal.label,
                    acta.numeroActa
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun ActaGeneratorDataSection(generador: DatosGeneradorActa) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
    ) {
        ActaSubsectionHeading(stringResource(R.string.heading_generator_data))
        ActaKeyValueLine(
            label = stringResource(R.string.label_razon_nit),
            value = stringResource(R.string.value_razon_nit, generador.razonSocial, generador.nit)
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_dept_city),
            value = stringResource(R.string.value_dept_city, generador.departamento, generador.municipio)
        )
        ActaKeyValueLine(label = stringResource(R.string.label_address), value = generador.direccion)
        ActaKeyValueLine(
            label = stringResource(R.string.label_phone_email),
            value = stringResource(
                R.string.value_phone_email,
                generador.telefono,
                generador.correoElectronico
            )
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_delivered_by),
            value = generador.entregadoPorResumen
        )
    }
}

@Composable
private fun ActaLegalResponsibilitySection(textoLegal: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = BupasTheme.extendedColors.readOnlySurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, BupasTheme.extendedColors.borderDisabled)
    ) {
        Text(
            text = textoLegal,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(BupasTheme.spacing.sm)
        )
    }
}

@Composable
private fun ActaWasteItemsGridSection(
    items: List<ItemResiduoActa>,
    totalCantidad: Int,
    totalPesoKg: Double
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
    ) {
        ActaSubsectionHeading(stringResource(R.string.heading_waste_detail))
        items.forEach { item ->
            ActaWasteItemRow(item = item)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.label_totals_acta),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(
                    R.string.value_units_weight,
                    totalCantidad,
                    String.format(Locale.US, "%.1f", totalPesoKg)
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ActaWasteItemRow(item: ItemResiduoActa) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BupasTheme.spacing.xxs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.descripcion,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.label_ref, item.referencia),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(
                R.string.value_units_weight,
                item.cantidad,
                String.format(Locale.US, "%.1f", item.pesoTotalKg)
            ),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ActaProvenientesDocumentSection(
    aplicaProvenientes: Boolean,
    provenientes: List<ProvenienteActa>
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
    ) {
        ActaSubsectionHeading(stringResource(R.string.heading_third_parties))
        if (!aplicaProvenientes || provenientes.isEmpty()) {
            Text(
                text = stringResource(R.string.no_third_parties),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            provenientes.forEach { prov ->
                ActaKeyValueLine(
                    label = stringResource(
                        R.string.provenientes_item_title,
                        prov.razonSocial,
                        prov.nit
                    ),
                    value = stringResource(
                        R.string.third_party_line,
                        prov.tipoBateria,
                        prov.cantidad,
                        prov.telefono,
                        prov.correoElectronico
                    )
                )
            }
        }
    }
}

@Composable
private fun ActaObservationsAndClassificationSection(
    observaciones: String,
    clasificacionRespel: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
    ) {
        ActaSubsectionHeading(stringResource(R.string.heading_observations))
        ActaKeyValueLine(
            label = stringResource(R.string.label_collection_observations),
            value = observaciones.ifBlank { stringResource(R.string.no_observations) }
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_respel_classification),
            value = clasificacionRespel
        )
    }
}

@Composable
private fun ActaOtmTransportSection(transporte: DatosTransporteOtmActa) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BupasTheme.spacing.xs)
    ) {
        ActaSubsectionHeading(stringResource(R.string.heading_transport_signature))
        ActaKeyValueLine(
            label = stringResource(R.string.label_driver_responsible),
            value = transporte.conductorResponsable
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_citizenship_id),
            value = transporte.cedulaCiudadania
        )
        ActaKeyValueLine(
            label = stringResource(R.string.label_vehicle_plate),
            value = transporte.placaVehiculo
        )
        Spacer(modifier = Modifier.height(BupasTheme.spacing.xxs))
        SignaturePadWidget(
            firmaDigitalBase64 = transporte.firmaDigitalBase64,
            onSignatureCaptured = {},
            onSignatureCleared = {},
            label = stringResource(R.string.label_signature_registered),
            isRequired = false,
            readOnly = true
        )
    }
}

@Composable
private fun ActaPreliminaryDisclaimerSection(notaPreliminar: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = BupasTheme.extendedColors.readOnlySurface,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = notaPreliminar,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(BupasTheme.spacing.sm)
        )
    }
}

@Composable
private fun ActaSubsectionHeading(title: String) {
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun ActaKeyValueLine(
    label: String,
    value: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
