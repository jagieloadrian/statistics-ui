package com.anjo.statisticsui.validation

import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.CHANNEL_TYPES
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.PUBSUB_CHANNEL
import com.anjo.statisticsui.model.Rule
import com.anjo.statisticsui.model.Source
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.platformJson
import kotlinx.serialization.SerializationException

typealias FieldErrors = Map<String, String>

private const val MIN_REFRESH_SECONDS = 5

private const val RESERVED_NAME = "ts"
private val ID = Regex("^[A-Za-z_][A-Za-z0-9_-]{0,62}$")
private val NAME = Regex("^[A-Za-z_][A-Za-z0-9_]{0,62}$")

fun idError(
    id: String,
    existingIds: Collection<String> = emptyList(),
): String? =
    when {
        id.isBlank() -> strings.required
        !ID.matches(id) -> strings.invalidId
        id in existingIds -> strings.alreadyExists
        else -> null
    }

fun jsonError(text: String): String? {
    if (text.isBlank()) return strings.required
    return try {
        platformJson.parseToJsonElement(text)
        null
    } catch (e: SerializationException) {
        strings.invalidJson(e.message)
    }
}

fun positiveWholeNumber(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it > 0 }

fun newDashboardErrors(
    id: String,
    existingIds: Collection<String>,
): FieldErrors = errorsOf("id" to idError(id.trim(), existingIds))

fun datasetErrors(
    dataset: Dataset,
    calculatedNames: List<String>,
    retention: String,
    existingIds: Collection<String>,
): FieldErrors {
    val names =
        buildList {
            dataset.measures.mapTo(this) { it.name }
            dataset.dimensions.mapTo(this) { it.name }
            addAll(calculatedNames)
        }
    return errorsOf(
        "id" to idError(dataset.id, existingIds),
        "names" to namesError(names),
        "retention" to strings.wholeNumberOrEmpty.takeIf { retention.isNotBlank() && positiveWholeNumber(retention) == null },
    )
}

fun sourceErrors(
    source: Source,
    rate: String,
    mappingJson: String,
    existingIds: Collection<String>,
): FieldErrors =
    errorsOf(
        "id" to idError(source.id, existingIds),
        "dataset" to strings.required.takeIf { source.dataset.isBlank() },
        "channel" to strings.oneOf(CHANNEL_TYPES.joinToString()).takeIf { source.channel.type !in CHANNEL_TYPES },
        "rate" to strings.wholeNumber.takeIf { positiveWholeNumber(rate) == null },
        "mapping" to mappingError(mappingJson, source.channel.type),
    )

fun dashboardErrors(dashboard: Dashboard): FieldErrors =
    errorsOf(
        "refresh" to
            strings.emptyOrAtLeast(MIN_REFRESH_SECONDS).takeIf {
                dashboard.refreshSeconds.let { it != null && it < MIN_REFRESH_SECONDS }
            },
        "variables" to variablesError(dashboard.variables),
        "widgets" to widgetsError(dashboard.widgets),
    )

private fun widgetsError(widgets: List<Widget>): String? =
    if (widgets.distinctBy { it.id }.size != widgets.size) {
        strings.uniqueWidgets
    } else {
        widgets.firstOrNull { it.query.measures.isEmpty() }?.let { strings.widgetWithoutMeasure(it.title.ifBlank { it.id }) }
    }

private fun variablesError(variables: List<Variable>): String? =
    when {
        variables.count { it.type == "timeRange" } > 1 -> strings.oneTimeRange
        variables.any { it.type == "dimension" && it.isIncomplete() } -> strings.incompleteFilter
        else -> null
    }

private fun Variable.isIncomplete() = name.isBlank() || dataset.isNullOrBlank() || dimension.isNullOrBlank()

private fun namesError(names: List<String>): String? {
    val invalid = names.firstOrNull { !NAME.matches(it) }
    val duplicate =
        names
            .groupBy { it }
            .entries
            .firstOrNull { it.value.size > 1 }
            ?.key
    return when {
        invalid != null -> strings.invalidName(invalid)
        duplicate != null -> strings.duplicateName(duplicate)
        RESERVED_NAME in names -> strings.reservedName(RESERVED_NAME)
        else -> null
    }
}

private fun mappingError(
    mappingJson: String,
    channel: String,
): String? {
    val rules =
        try {
            platformJson.decodeFromString<List<Rule>>(mappingJson)
        } catch (e: IllegalArgumentException) {
            return strings.invalidMapping(e.message)
        }
    val identityMissing = rules.isEmpty() || rules.any { it.identity.isEmpty() }
    return strings.identityNeeded.takeIf { channel == PUBSUB_CHANNEL && identityMissing }
}

private fun errorsOf(vararg fields: Pair<String, String?>): FieldErrors =
    fields.mapNotNull { (field, error) -> error?.let { field to it } }.toMap()
