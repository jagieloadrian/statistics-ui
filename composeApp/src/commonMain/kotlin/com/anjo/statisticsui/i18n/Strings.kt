package com.anjo.statisticsui.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.anjo.statisticsui.ui.dashboard.humanize

const val SYSTEM_LANGUAGE = "system"
private const val POLISH = "pl"
private const val ENGLISH = "en"
val LANGUAGES = listOf(SYSTEM_LANGUAGE, POLISH, ENGLISH)

var strings: Strings by mutableStateOf(English)

fun stringsFor(
    language: String,
    system: String,
): Strings = if ((if (language == SYSTEM_LANGUAGE) system else language) == POLISH) Polish else English

fun languageName(language: String) =
    when (language) {
        POLISH -> "Polski"
        ENGLISH -> "English"
        else -> strings.systemLanguage
    }

fun optionName(option: String) = strings.optionNames[option] ?: humanize(option)

interface Strings {
    val decimalSeparator: String
    val systemLanguage: String
    val optionNames: Map<String, String>
    val serverErrors: Map<String, String>
    val home: String
    val sources: String
    val datasets: String
    val account: String
    val dashboards: String
    val back: String
    val cancel: String
    val undo: String
    val delete: String
    val remove: String
    val copy: String
    val close: String
    val refresh: String
    val search: String
    val notSet: String
    val tryAgain: String
    val required: String
    val invalidId: String
    val alreadyExists: String
    val wholeNumberOrEmpty: String
    val wholeNumber: String
    val oneTimeRange: String
    val incompleteFilter: String
    val uniqueWidgets: String
    val identityNeeded: String
    val allPoints: String
    val widgetError: String
    val truncated: String
    val noData: String
    val missingDefinition: String
    val homeScreen: String
    val name: String
    val email: String
    val role: String
    val teams: String
    val managePeople: String
    val signOut: String
    val profile: String
    val appearance: String
    val data: String
    val theme: String
    val units: String
    val startScreen: String
    val timeZone: String
    val timeZoneHelp: String
    val saved: String
    val saveDashboard: String
    val variables: String
    val addVariable: String
    val widgets: String
    val addWidget: String
    val title: String
    val defaultRange: String
    val refreshEvery: String
    val emptyTurnsOff: String
    val visibleTo: String
    val noTeams: String
    val sharedWith: String
    val type: String
    val dataset: String
    val dimension: String
    val multipleValues: String
    val options: String
    val resolutionsHelp: String
    val defaultValue: String
    val moveUp: String
    val moveDown: String
    val variableHelp: String
    val width: String
    val height: String
    val resolution: String
    val maxPoints: String
    val maxPointsHelp: String
    val measures: String
    val addMeasure: String
    val field: String
    val aggregation: String
    val byMeasure: String
    val alias: String
    val filter: String
    val addFilter: String
    val values: String
    val fromList: String
    val valuesHelp: String
    val groupBy: String
    val xAxis: String
    val unit: String
    val decimals: String
    val min: String
    val max: String
    val colors: String
    val addColor: String
    val seriesOrMeasure: String
    val color: String
    val thresholds: String
    val addThreshold: String
    val fromValue: String
    val saveAnyway: String
    val deleteAnyway: String
    val all: String
    val editDashboard: String
    val noWidgets: String
    val newDashboard: String
    val id: String
    val idHelp: String
    val createDashboard: String
    val noAccess: String
    val signIn: String
    val askAdmin: String
    val waitingForBrowser: String
    val signInWithAuthentik: String
    val newDataset: String
    val allDatasets: String
    val label: String
    val dimensions: String
    val addDimension: String
    val calculatedMeasures: String
    val addCalculatedMeasure: String
    val expression: String
    val expressionHelp: String
    val retention: String
    val retentionHelp: String
    val saveDataset: String
    val move: String
    val showWholeRange: String
    val resize: String
    val deleteDashboard: String
    val deleteDashboardHelp: String
    val deleteDataset: String
    val deleteDatasetHelp: String
    val discardQuestion: String
    val discardHelp: String
    val keepEditing: String
    val discard: String
    val exportImport: String
    val details: String
    val editSource: String
    val noSources: String
    val noDatasets: String
    val newSource: String
    val allSources: String
    val channel: String
    val rateLimit: String
    val mapping: String
    val addField: String
    val mappingJson: String
    val applyJson: String
    val editAsJson: String
    val saveSource: String
    val deleteSource: String
    val target: String
    val path: String
    val status: String
    val paused: String
    val token: String
    val newToken: String
    val newTokenHelp: String
    val createToken: String
    val copyToken: String
    val testMapping: String
    val samplePayload: String
    val bundleJson: String
    val exportBundle: String
    val importBundle: String
    val favourite: String
    val noDashboardsEditor: String
    val noDashboardsViewer: String
    val serverUnreachable: String
    val providerUnreachable: String
    val noProvider: String
    val noBrowserAnswer: String
    val signInExpired: String
    val notSignInAnswer: String
    val signInDone: String
    val noBroker: String
    val language: String
    val hour1: String
    val hours24: String
    val days7: String
    val days30: String
    val never: String

    fun date(
        month: String,
        day: String,
    ): String

    fun invalidJson(reason: String?): String

    fun oneOf(allowed: String): String

    fun emptyOrAtLeast(min: Int): String

    fun invalidName(name: String): String

    fun duplicateName(name: String): String

    fun reservedName(name: String): String

    fun invalidMapping(reason: String?): String

    fun unsupportedWidget(type: String): String

    fun unknownVariable(name: String): String

    fun optional(label: String): String

    fun every(period: String): String

    fun colorIs(color: String): String

    fun deleteDashboardQuestion(title: String): String

    fun widgetWithoutMeasure(title: String): String

    fun deleted(name: String): String

    fun deletedSource(id: String): String

    fun named(name: String): String

    fun mappedFrom(
        target: String,
        path: String,
    ): String

    fun more(count: Int): String

    fun lastSeen(time: String): String

    fun pushAddress(path: String): String

    fun kafkaAddress(
        topic: String,
        key: String,
    ): String

    fun jetStreamAddress(subject: String): String

    fun lastRecord(time: String): String

    fun accepted(
        hour: Long,
        day: Long,
    ): String

    fun rejected(
        hour: Long,
        day: Long,
    ): String

    fun records(count: Int): String

    fun imported(
        created: Int,
        updated: Int,
    ): String

    fun nothingImported(errors: Int): String

    fun wrongProvider(
        actual: String,
        expected: String,
    ): String

    fun providerStatus(status: String): String
}
