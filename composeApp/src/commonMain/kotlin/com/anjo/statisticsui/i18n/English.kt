package com.anjo.statisticsui.i18n

object English : Strings {
    override val decimalSeparator = "."
    override val systemLanguage = "System"
    override val optionNames =
        mapOf(
            "avg" to "Average",
            "min" to "Minimum",
            "max" to "Maximum",
            "at_max" to "At maximum",
            "at_min" to "At minimum",
            "groups" to "Selected teams",
            "private" to "Only me",
            "all" to "Everyone",
            "auto" to "Automatic",
            "none" to "Whole range",
            "bucket" to "Resolution",
            "pubsub" to "Pub/sub",
        )
    override val serverErrors = emptyMap<String, String>()
    override val home = "Home"
    override val sources = "Sources"
    override val datasets = "Datasets"
    override val account = "Account"
    override val dashboards = "Dashboards"
    override val back = "Back"
    override val cancel = "Cancel"
    override val undo = "Undo"
    override val delete = "Delete"
    override val remove = "Remove"
    override val copy = "Copy"
    override val close = "Close"
    override val refresh = "Refresh"
    override val search = "Search"
    override val notSet = "Not set"
    override val tryAgain = "Try again"
    override val required = "Required"
    override val invalidId = "Letters, digits, - and _, starting with a letter or _, at most 63 characters"
    override val alreadyExists = "Already exists"
    override val wholeNumberOrEmpty = "A whole number above 0, or empty"
    override val wholeNumber = "A whole number above 0"
    override val oneTimeRange = "At most one timeRange variable"
    override val incompleteFilter = "A dimension variable needs a name, a dataset and a dimension"
    override val uniqueWidgets = "Widget ids must be unique"
    override val identityNeeded = "A pubsub source needs at least one rule, each with identity"
    override val allPoints = "All points"
    override val widgetError = "Couldn't load this widget. Try again later."
    override val truncated = "Too much data, some of it is left out. Choose a shorter time range or a longer interval."
    override val missingDefinition = "Missing data definition"
    override val noData = "No data in range"
    override val homeScreen = "Home screen"
    override val name = "Name"
    override val email = "Email"
    override val role = "Role"
    override val teams = "Teams"
    override val managePeople = "Manage people in Authentik"
    override val signOut = "Sign out"
    override val profile = "Profile"
    override val appearance = "Appearance"
    override val data = "Data"
    override val theme = "Theme"
    override val units = "Units"
    override val startScreen = "Start screen"
    override val timeZone = "Time zone"
    override val timeZoneHelp = "For example Europe/Warsaw. Leave empty to use this device's time zone."
    override val saved = "Saved"
    override val saveDashboard = "Save dashboard"
    override val variables = "Variables"
    override val addVariable = "Add variable"
    override val widgets = "Widgets"
    override val addWidget = "Add widget"
    override val title = "Title"
    override val defaultRange = "Default range"
    override val refreshEvery = "Refresh every (seconds)"
    override val emptyTurnsOff = "Leave empty to turn off"
    override val visibleTo = "Visible to"
    override val noTeams = "You have no teams. An admin adds them in Authentik."
    override val sharedWith = "Shared with"
    override val type = "Type"
    override val dataset = "Dataset"
    override val dimension = "Dimension"
    override val multipleValues = "Multiple values"
    override val options = "Options"
    override val resolutionsHelp = "Comma-separated, for example raw, 1m, 1h"
    override val defaultValue = "Default"
    override val moveUp = "Move up"
    override val moveDown = "Move down"
    override val variableHelp = "Can include \$variable"
    override val width = "Width"
    override val height = "Height"
    override val resolution = "Resolution"
    override val maxPoints = "Max points"
    override val maxPointsHelp = "Used by the auto bucket"
    override val measures = "Measures"
    override val addMeasure = "Add measure"
    override val field = "Field"
    override val aggregation = "Aggregation"
    override val byMeasure = "By measure"
    override val alias = "Alias"
    override val filter = "Filter"
    override val addFilter = "Add filter"
    override val values = "Values"
    override val fromList = "From the list"
    override val valuesHelp = "Comma-separated, can include \$variable"
    override val groupBy = "Group by"
    override val xAxis = "X axis"
    override val unit = "Unit"
    override val decimals = "Decimals"
    override val min = "Min"
    override val max = "Max"
    override val colors = "Colors"
    override val addColor = "Add color"
    override val seriesOrMeasure = "Series or measure"
    override val color = "Color"
    override val thresholds = "Thresholds"
    override val addThreshold = "Add threshold"
    override val fromValue = "From value"
    override val saveAnyway = "Save anyway"
    override val deleteAnyway = "Delete anyway"
    override val all = "All"
    override val editDashboard = "Edit dashboard"
    override val noWidgets = "No widgets yet. Use Edit dashboard to add one."
    override val newDashboard = "New dashboard"
    override val id = "ID"
    override val idHelp = "Letters, digits, - and _"
    override val createDashboard = "Create dashboard"
    override val noAccess = "No access"
    override val signIn = "Sign in"
    override val askAdmin = "Ask an admin to add you to a Statistics group in Authentik."
    override val waitingForBrowser = "Waiting for the browser…"
    override val signInWithAuthentik = "Sign in with Authentik"
    override val newDataset = "New dataset"
    override val allDatasets = "All datasets"
    override val label = "Label"
    override val dimensions = "Dimensions"
    override val addDimension = "Add dimension"
    override val calculatedMeasures = "Calculated measures"
    override val addCalculatedMeasure = "Add calculated measure"
    override val expression = "Expression"
    override val expressionHelp = "For example (recovered + dead) / population"
    override val retention = "Retention in days"
    override val retentionHelp = "Leave empty to keep records forever"
    override val saveDataset = "Save dataset"
    override val move = "Drag to move"
    override val showWholeRange = "Show the whole range"
    override val resize = "Drag to resize"
    override val deleteDashboard = "Delete dashboard"
    override val deleteDashboardHelp = "The measurements stay. The dashboard cannot be restored."
    override val deleteDataset = "Delete dataset"
    override val deleteDatasetHelp = "This also deletes all its records. It cannot be undone."
    override val discardQuestion = "Discard unsaved changes?"
    override val discardHelp = "Your changes are not saved yet."
    override val keepEditing = "Keep editing"
    override val discard = "Discard"
    override val exportImport = "Export / import"
    override val details = "Details"
    override val editSource = "Edit source"
    override val noSources = "No sources yet. Add the first one with New source."
    override val noDatasets = "No datasets yet. Add the first one with New dataset."
    override val newSource = "New source"
    override val allSources = "All sources"
    override val channel = "Channel"
    override val rateLimit = "Rate limit per second"
    override val mapping = "Mapping"
    override val addField = "Add field"
    override val mappingJson = "Mapping JSON"
    override val applyJson = "Apply JSON"
    override val editAsJson = "Edit mapping as JSON"
    override val saveSource = "Save source"
    override val deleteSource = "Delete source"
    override val target = "Target"
    override val path = "Path"
    override val status = "Status"
    override val paused = "Paused"
    override val token = "Token"
    override val newToken = "New token"
    override val newTokenHelp = "The current token stops working right away."
    override val createToken = "Create token"
    override val copyToken = "Copy the token now, it is shown only once."
    override val testMapping = "Test mapping"
    override val samplePayload = "Sample payload (JSON)"
    override val bundleJson = "Bundle JSON"
    override val exportBundle = "Export"
    override val importBundle = "Import"
    override val favourite = "Favourite"
    override val noDashboardsEditor = "No dashboards yet. Create the first one with New dashboard."
    override val noDashboardsViewer = "No dashboards yet. Ask an editor to share one with you."
    override val serverUnreachable = "Cannot reach the server. Check your connection and try again."
    override val providerUnreachable = "Cannot reach the sign-in provider. Check your connection and try again."
    override val noProvider = "The server has no sign-in provider"
    override val noBrowserAnswer = "No answer from the browser, try again"
    override val signInExpired = "Sign-in expired, try again"
    override val notSignInAnswer = "Not a sign-in answer"
    override val signInDone = "Done, you can close this window and return to StatsFlow"
    override val noBroker = "No broker configured on the server (BROKER=none): pubsub messages are not consumed"
    override val language = "Language"
    override val hour1 = "1 hour"
    override val hours24 = "24 hours"
    override val days7 = "7 days"
    override val days30 = "30 days"
    override val never = "never"

    override fun date(
        month: String,
        day: String,
    ) = "$month-$day"

    override fun invalidJson(reason: String?) = "Not valid JSON: $reason"

    override fun oneOf(allowed: String) = "One of $allowed"

    override fun emptyOrAtLeast(min: Int) = "Empty or at least $min"

    override fun invalidName(name: String) = "'$name': letters, digits and _, starting with a letter or _, at most 63 characters"

    override fun duplicateName(name: String) = "'$name' is declared more than once"

    override fun reservedName(name: String) = "'$name' is reserved"

    override fun invalidMapping(reason: String?) = "Not a valid mapping: $reason"

    override fun unsupportedWidget(type: String) = "Widget type '$type' is not supported yet"

    override fun unknownVariable(name: String) = "Unknown variable \$$name"

    override fun optional(label: String) = "$label (optional)"

    override fun every(period: String) = "Every $period"

    override fun colorIs(color: String) = "Color: $color"

    override fun deleteDashboardQuestion(title: String) = "Delete dashboard $title?"

    override fun widgetWithoutMeasure(title: String) = "Widget $title needs at least one measure"

    override fun deleted(name: String) = "Deleted $name"

    override fun deletedSource(id: String) = "Deleted source $id"

    override fun named(name: String) = "as $name"

    override fun mappedFrom(
        target: String,
        path: String,
    ) = "$target from $path"

    override fun more(count: Int) = "$count more"

    override fun lastSeen(time: String) = "Last seen $time"

    override fun pushAddress(path: String) = "Push address: $path"

    override fun kafkaAddress(
        topic: String,
        key: String,
    ) = "Kafka topic $topic, record key $key, header Authorization: Bearer <source token>"

    override fun jetStreamAddress(subject: String) = "JetStream subject $subject, header Authorization: Bearer <source token>"

    override fun lastRecord(time: String) = "Last record: $time"

    override fun accepted(
        hour: Long,
        day: Long,
    ) = "Accepted: $hour last hour, $day last day"

    override fun rejected(
        hour: Long,
        day: Long,
    ) = "Rejected: $hour last hour, $day last day"

    override fun records(count: Int) = "Records: $count"

    override fun imported(
        created: Int,
        updated: Int,
    ) = "Imported: $created created, $updated updated"

    override fun nothingImported(errors: Int) = "Nothing imported, errors: $errors"

    override fun wrongProvider(
        actual: String,
        expected: String,
    ) = "The sign-in provider answers as $actual, not $expected"

    override fun providerStatus(status: String) = "The sign-in provider answered $status, try again"
}
