package com.anjo.statisticsui.ui.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.anjo.statisticsui.api.PlatformApi
import com.anjo.statisticsui.api.runSuspendCatching
import com.anjo.statisticsui.auth.Session
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.DimensionValue
import com.anjo.statisticsui.model.Kind
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.TimeRange
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.VariableValue
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetView
import com.anjo.statisticsui.ui.common.ShownErrors
import com.anjo.statisticsui.ui.common.attempt
import com.anjo.statisticsui.ui.common.reporting
import com.anjo.statisticsui.validation.FieldErrors
import com.anjo.statisticsui.validation.dashboardErrors
import com.anjo.statisticsui.validation.newDashboardErrors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

const val GROUPS_VISIBILITY = "groups"
private const val MAX_OPTIONS = 200
private val SEARCH_DEBOUNCE = 250.milliseconds

class DashboardState(
    private val id: String,
    private val api: PlatformApi,
    private val session: Session,
    private val scope: CoroutineScope,
) {
    var dashboard by mutableStateOf<Dashboard?>(null)
        private set
    var range by mutableStateOf(1.days)
        private set
    var values by mutableStateOf(emptyMap<String, VariableValue>())
        private set
    var editing by mutableStateOf(false)
    var confirmingDelete by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
        private set
    val results = mutableStateMapOf<String, Result<QueryResult>>()
    var shownRange by mutableStateOf<TimeRange?>(null)
        private set
    private val views = mutableStateMapOf<String, WidgetView>()
    val datasets = mutableStateMapOf<String, Dataset>()
    var stale by mutableStateOf(false)
        private set

    suspend fun load() =
        reporting({ error = it }) {
            val loaded = api.dashboard(id)
            values = initialValues(loaded, api)
            range = initialDuration(loaded)
            dashboard = loaded
            loadLabels(loaded)
        }

    private suspend fun loadLabels(current: Dashboard) =
        current.datasetIds().filter { it !in datasets }.forEach { id ->
            runSuspendCatching { api.dataset(id) }.onSuccess { datasets[id] = it }
        }

    suspend fun runQueries() {
        val current = dashboard?.takeUnless { editing } ?: return
        stale = true
        while (true) {
            val timeRange = TimeRange.last(range)
            coroutineScope {
                current.widgets.forEach { widget -> launch { runQuery(widget, timeRange) } }
            }
            shownRange = timeRange
            stale = false
            delay((current.refreshSeconds ?: break).seconds)
        }
    }

    private suspend fun runQuery(
        widget: Widget,
        timeRange: TimeRange,
    ) {
        val view = viewOf(widget.id)
        val query = widget.query.copy(bucket = view.bucket ?: widget.query.bucket)
        val result = runSuspendCatching { api.query(resolve(query, values, view.zoom ?: timeRange)) }
        if (view == viewOf(widget.id)) results[widget.id] = result
    }

    fun viewOf(widgetId: String): WidgetView = views[widgetId] ?: WidgetView()

    fun look(
        widget: Widget,
        view: WidgetView,
    ) {
        views[widget.id] = view
        scope.launch { runQuery(widget, TimeRange.last(range)) }
    }

    fun showLast(duration: Duration) {
        range = duration
        dashboard?.widgets.orEmpty().forEach { widget ->
            val view = viewOf(widget.id)
            if (view.zoom != null) look(widget, view.copy(zoom = null))
        }
    }

    fun select(
        variable: String,
        value: VariableValue,
    ) {
        values = values + (variable to value)
    }

    suspend fun save(saved: Dashboard) {
        api.putDashboard(saved)
        val unchanged = saved.variables.intersect(dashboard?.variables.orEmpty().toSet()).map { it.name }
        val stillDeclared = values.filterKeys { it in unchanged }
        values = initialValues(saved, api) + stillDeclared
        dashboard = saved
        views.clear()
        editing = false
        loadLabels(saved)
    }

    fun resize(
        widgetId: String,
        size: WidgetSize,
    ) {
        arrange { widgets -> widgets.map { if (it.id == widgetId) it.copy(w = size.columns, h = size.rows) else it } }
    }

    fun move(
        widgetId: String,
        targetId: String,
    ) {
        arrange { it.movedTo(widgetId, targetId) }
    }

    private fun arrange(change: (List<Widget>) -> List<Widget>) {
        val current = dashboard ?: return
        val arranged = current.copy(widgets = change(current.widgets))
        dashboard = arranged
        if (arranged.canEdit) scope.attempt({ error = it }) { api.putDashboard(arranged) }
    }

    fun delete(onDeleted: () -> Unit) {
        confirmingDelete = false
        scope.attempt({ error = it }) {
            api.delete(Kind.DASHBOARDS, id)
            session.user?.prefs?.takeIf { it.homeDashboard == id }?.let { prefs ->
                runSuspendCatching { api.putPrefs(prefs.copy(homeDashboard = null)) }
            }
            onDeleted()
        }
    }
}

private fun Dashboard.datasetIds() =
    (widgets.map { it.query.dataset } + variables.mapNotNull { it.dataset }).filter { it.isNotBlank() }.toSet()

class DashboardEditorState(
    private val initial: Dashboard,
    ownTeams: List<String>,
    private val api: PlatformApi,
    private val scope: CoroutineScope,
) {
    var dashboard by mutableStateOf(initial)
    var expandedWidget by mutableStateOf<Int?>(null)
        private set
    var datasetIds by mutableStateOf(emptyList<String>())
        private set
    val datasets = mutableStateMapOf<String, Dataset>()
    var teams by mutableStateOf(ownTeams.toSet())
        private set
    var shared by mutableStateOf(emptySet<String>())
        private set
    private var savedShares by mutableStateOf(emptySet<String>())
    var removed by mutableStateOf<Pair<Int, Widget>?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    val shown = ShownErrors()

    val errors: FieldErrors get() = shown.of(dashboardErrors(dashboard))
    val changed get() = dashboard != initial || shared != savedShares

    val referencedDatasets: Set<String>
        get() =
            dashboard.datasetIds()

    suspend fun load() =
        reporting({ error = it }) {
            launch {
                datasetIds = api.list(Kind.DATASETS).map { it.id }
                loadDatasets(datasetIds.toSet())
            }
            savedShares = api.shares(dashboard.id).toSet()
            shared = savedShares
            teams = teams + shared
        }

    suspend fun loadDatasets(ids: Set<String>) =
        ids.filter { it !in datasets }.forEach { id ->
            runSuspendCatching { api.dataset(id) }.fold({ datasets[id] = it }, { error = it.message })
        }

    fun toggleShare(team: String) {
        shared = if (team in shared) shared - team else shared + team
    }

    fun toggleWidget(index: Int) {
        expandedWidget = if (expandedWidget == index) null else index
    }

    fun moveWidget(
        from: Int,
        to: Int,
    ) {
        setWidgets(dashboard.widgets.swap(from, to))
        expandedWidget = to
    }

    fun restoreWidget() {
        val (index, widget) = removed ?: return
        setWidgets(dashboard.widgets.toMutableList().apply { add(index.coerceAtMost(size), widget) })
        removed = null
    }

    fun removeWidget(index: Int) {
        removed = index to dashboard.widgets[index]
        setWidgets(dashboard.widgets.filterIndexed { i, _ -> i != index })
        expandedWidget = null
    }

    fun updateWidget(
        index: Int,
        widget: Widget,
    ) {
        setWidgets(dashboard.widgets.mapIndexed { i, old -> if (i == index) widget else old })
    }

    fun addWidget() {
        val widgets = dashboard.widgets
        val id = generateSequence(1) { it + 1 }.map { "w$it" }.first { id -> widgets.none { it.id == id } }
        val datasetId = dashboard.variables.firstNotNullOfOrNull { it.dataset } ?: datasetIds.firstOrNull().orEmpty()
        val query = defaultQuery(datasetId, datasets[datasetId], dashboard.variables)
        setWidgets(widgets + Widget(id = id, type = "line", w = 12, h = 4, query = query))
        expandedWidget = widgets.size
    }

    fun save(onSave: suspend (Dashboard) -> Unit) {
        shown.submit()
        if (errors.isNotEmpty()) return
        scope.attempt({ error = it }) { saveSharesThenDashboard(onSave) }
    }

    private suspend fun saveSharesThenDashboard(onSave: suspend (Dashboard) -> Unit) {
        if (dashboard.visibility == GROUPS_VISIBILITY) api.putShares(dashboard.id, shared.toList())
        onSave(dashboard)
    }

    private fun setWidgets(widgets: List<Widget>) {
        dashboard = dashboard.copy(widgets = widgets)
    }
}

class NewDashboardState(
    private val existingIds: List<String>,
    private val api: PlatformApi,
    private val scope: CoroutineScope,
) {
    var id by mutableStateOf("")
    var title by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
        private set
    val shown = ShownErrors()

    val errors: FieldErrors get() = shown.of(newDashboardErrors(id, existingIds))

    fun create(onCreated: (String) -> Unit) {
        shown.submit()
        if (errors.isNotEmpty()) return
        scope.attempt({ error = it }) {
            val newId = id.trim()
            api.putDashboard(Dashboard(id = newId, title = title.trim()))
            onCreated(newId)
        }
    }
}

class DimensionPickerState(
    private val variable: Variable,
    private val api: PlatformApi,
) {
    var open by mutableStateOf(false)
    var search by mutableStateOf("")
    var options by mutableStateOf(Result.success(emptyList<DimensionValue>()))
        private set

    suspend fun loadOptions() {
        if (!open) return
        delay(SEARCH_DEBOUNCE)
        options =
            runSuspendCatching {
                api.dimensionValues(
                    variable.dataset.orEmpty(),
                    variable.dimension.orEmpty(),
                    search,
                    limit = MAX_OPTIONS,
                )
            }
    }
}

@Composable
fun rememberDashboardState(
    id: String,
    api: PlatformApi = koinInject(),
    session: Session = koinInject(),
): DashboardState {
    val scope = rememberCoroutineScope()
    return remember(id) { DashboardState(id, api, session, scope) }
}

@Composable
fun rememberDashboardEditorState(
    initial: Dashboard,
    api: PlatformApi = koinInject(),
    session: Session = koinInject(),
): DashboardEditorState {
    val scope = rememberCoroutineScope()
    return remember(initial) { DashboardEditorState(initial, session.user?.teams.orEmpty(), api, scope) }
}

@Composable
fun rememberNewDashboardState(
    existingIds: List<String>,
    api: PlatformApi = koinInject(),
): NewDashboardState {
    val scope = rememberCoroutineScope()
    return remember { NewDashboardState(existingIds, api, scope) }
}

@Composable
fun rememberDimensionPickerState(
    variable: Variable,
    api: PlatformApi = koinInject(),
): DimensionPickerState = remember(variable) { DimensionPickerState(variable, api) }
