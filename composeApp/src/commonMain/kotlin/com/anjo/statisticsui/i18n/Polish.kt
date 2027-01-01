package com.anjo.statisticsui.i18n

object Polish : Strings {
    override val decimalSeparator = ","
    override val systemLanguage = "Systemowy"
    override val optionNames =
        mapOf(
            "avg" to "Średnia",
            "min" to "Minimum",
            "max" to "Maksimum",
            "sum" to "Suma",
            "count" to "Liczba",
            "first" to "Pierwsza",
            "last" to "Ostatnia",
            "at_max" to "Przy maksimum",
            "at_min" to "Przy minimum",
            "groups" to "Wybrane zespoły",
            "private" to "Tylko ja",
            "all" to "Wszyscy",
            "auto" to "Automatycznie",
            "none" to "Cały zakres",
            "bucket" to "Rozdzielczość",
            "dimension" to "Wymiar",
            "timeRange" to "Zakres czasu",
            "pubsub" to "Pub/sub",
            "push" to "Push",
            "line" to "Liniowy",
            "area" to "Obszarowy",
            "bar" to "Słupkowy",
            "stat" to "Wartość",
            "gauge" to "Wskaźnik",
            "table" to "Tabela",
            "number" to "Liczba",
            "boolean" to "Tak lub nie",
            "text" to "Tekst",
            "metric" to "Metryczne",
            "imperial" to "Imperialne",
            "system" to "Systemowy",
            "light" to "Jasny",
            "dark" to "Ciemny",
            "admin" to "Administrator",
            "editor" to "Edytor",
            "viewer" to "Czytelnik",
            "receiving" to "Odbiera dane",
            "silent" to "Milczy",
            "erroring" to "Zgłasza błędy",
            "paused" to "Wstrzymane",
            "waiting-for-data" to "Czeka na dane",
            "red" to "Czerwony",
            "deep-orange" to "Ciemnopomarańczowy",
            "orange" to "Pomarańczowy",
            "amber" to "Bursztynowy",
            "yellow" to "Żółty",
            "lime" to "Limonkowy",
            "light-green" to "Jasnozielony",
            "green" to "Zielony",
            "teal" to "Morski",
            "cyan" to "Cyjan",
            "light-blue" to "Jasnoniebieski",
            "blue" to "Niebieski",
            "indigo" to "Indygo",
            "deep-purple" to "Ciemnofioletowy",
            "purple" to "Fioletowy",
            "pink" to "Różowy",
            "brown" to "Brązowy",
            "blue-grey" to "Niebieskoszary",
        )
    override val serverErrors =
        mapOf(
            "bad_request" to "Niepoprawne dane",
            "unauthorized" to "Zaloguj się ponownie",
            "forbidden" to "Brak uprawnień",
            "not_found" to "Nie znaleziono",
            "conflict" to "Konflikt z istniejącymi danymi",
            "rate_limited" to "Za dużo zapytań, spróbuj później",
            "paused" to "Źródło jest wstrzymane",
            "unavailable" to "Serwer jest chwilowo niedostępny",
            "internal" to "Błąd serwera",
        )
    override val home = "Start"
    override val sources = "Źródła"
    override val datasets = "Zbiory danych"
    override val account = "Konto"
    override val dashboards = "Dashboardy"
    override val back = "Wstecz"
    override val cancel = "Anuluj"
    override val undo = "Cofnij"
    override val delete = "Usuń"
    override val remove = "Usuń"
    override val copy = "Kopiuj"
    override val close = "Zamknij"
    override val refresh = "Odśwież"
    override val search = "Szukaj"
    override val notSet = "Nie ustawiono"
    override val tryAgain = "Spróbuj ponownie"
    override val required = "Wymagane"
    override val invalidId = "Litery, cyfry, - i _, na początku litera lub _, najwyżej 63 znaki"
    override val alreadyExists = "Już istnieje"
    override val wholeNumberOrEmpty = "Liczba całkowita większa od 0 albo puste pole"
    override val wholeNumber = "Liczba całkowita większa od 0"
    override val oneTimeRange = "Najwyżej jedna zmienna typu „Zakres czasu”"
    override val incompleteFilter = "Zmienna typu „Wymiar” musi mieć nazwę, zbiór danych i wymiar"
    override val uniqueWidgets = "Id widżetów muszą być różne"
    override val identityNeeded = "Źródło Pub/sub wymaga co najmniej jednej reguły, a każda reguła pola identity"
    override val allPoints = "Wszystkie punkty"
    override val widgetError = "Nie udało się wczytać widżetu. Spróbuj później."
    override val truncated = "Za dużo danych, część pominięto. Skróć zakres czasu lub zmień rozdzielczość."
    override val missingDefinition = "Brak definicji danych"
    override val noData = "Brak danych w tym zakresie"
    override val homeScreen = "Ekran startowy"
    override val name = "Nazwa"
    override val email = "E-mail"
    override val role = "Rola"
    override val teams = "Zespoły"
    override val managePeople = "Zarządzaj osobami w Authentik"
    override val signOut = "Wyloguj się"
    override val profile = "Profil"
    override val appearance = "Wygląd"
    override val data = "Dane"
    override val theme = "Motyw"
    override val units = "Jednostki"
    override val startScreen = "Pierwszy ekran"
    override val timeZone = "Strefa czasowa"
    override val timeZoneHelp = "Na przykład Europe/Warsaw. Puste pole oznacza strefę tego urządzenia."
    override val saved = "Zapisano"
    override val saveDashboard = "Zapisz dashboard"
    override val variables = "Zmienne"
    override val addVariable = "Dodaj zmienną"
    override val widgets = "Widżety"
    override val addWidget = "Dodaj widżet"
    override val title = "Tytuł"
    override val defaultRange = "Domyślny zakres"
    override val refreshEvery = "Odświeżaj co (sekundy)"
    override val emptyTurnsOff = "Puste pole wyłącza"
    override val visibleTo = "Widoczny dla"
    override val noTeams = "Nie masz zespołów. Administrator dodaje je w Authentik."
    override val sharedWith = "Udostępniony dla"
    override val type = "Typ"
    override val dataset = "Zbiór danych"
    override val dimension = "Wymiar"
    override val multipleValues = "Wiele wartości"
    override val options = "Opcje"
    override val resolutionsHelp = "Po przecinku, na przykład raw, 1m, 1h"
    override val defaultValue = "Domyślnie"
    override val moveUp = "Przesuń w górę"
    override val moveDown = "Przesuń w dół"
    override val variableHelp = "Może zawierać \$zmienną"
    override val width = "Szerokość"
    override val height = "Wysokość"
    override val resolution = "Rozdzielczość"
    override val maxPoints = "Maks. punktów"
    override val maxPointsHelp = "Dla rozdzielczości „Automatycznie”"
    override val measures = "Miary"
    override val addMeasure = "Dodaj miarę"
    override val field = "Pole"
    override val aggregation = "Agregacja"
    override val byMeasure = "Według miary"
    override val alias = "Alias"
    override val filter = "Filtr"
    override val addFilter = "Dodaj filtr"
    override val values = "Wartości"
    override val fromList = "Z listy"
    override val valuesHelp = "Po przecinku, mogą zawierać \$zmienną"
    override val groupBy = "Grupuj według"
    override val xAxis = "Oś X"
    override val unit = "Jednostka"
    override val decimals = "Miejsca po przecinku"
    override val min = "Min"
    override val max = "Maks"
    override val colors = "Kolory"
    override val addColor = "Dodaj kolor"
    override val seriesOrMeasure = "Seria lub miara"
    override val color = "Kolor"
    override val thresholds = "Progi"
    override val addThreshold = "Dodaj próg"
    override val fromValue = "Od wartości"
    override val saveAnyway = "Zapisz mimo to"
    override val deleteAnyway = "Usuń mimo to"
    override val all = "Wszystkie"
    override val editDashboard = "Edytuj dashboard"
    override val noWidgets = "Nie ma jeszcze widżetów. Dodaj je przyciskiem Edytuj dashboard."
    override val newDashboard = "Nowy dashboard"
    override val id = "ID"
    override val idHelp = "Litery, cyfry, - i _"
    override val createDashboard = "Utwórz dashboard"
    override val noAccess = "Brak dostępu"
    override val signIn = "Zaloguj się"
    override val askAdmin = "Poproś administratora o dodanie do grupy Statistics w Authentik."
    override val waitingForBrowser = "Czekam na przeglądarkę…"
    override val signInWithAuthentik = "Zaloguj się przez Authentik"
    override val newDataset = "Nowy zbiór danych"
    override val allDatasets = "Wszystkie zbiory danych"
    override val label = "Etykieta"
    override val dimensions = "Wymiary"
    override val addDimension = "Dodaj wymiar"
    override val calculatedMeasures = "Miary wyliczane"
    override val addCalculatedMeasure = "Dodaj miarę wyliczaną"
    override val expression = "Wyrażenie"
    override val expressionHelp = "Na przykład (recovered + dead) / population"
    override val retention = "Ile dni przechowywać"
    override val retentionHelp = "Puste pole oznacza przechowywanie bez końca"
    override val saveDataset = "Zapisz zbiór danych"
    override val move = "Przeciągnij, aby przenieść"
    override val showWholeRange = "Pokaż cały zakres"
    override val resize = "Przeciągnij, aby zmienić rozmiar"
    override val deleteDashboard = "Usuń dashboard"
    override val deleteDashboardHelp = "Pomiary zostaną. Dashboardu nie da się przywrócić."
    override val deleteDataset = "Usuń zbiór danych"
    override val deleteDatasetHelp = "Usunie to też wszystkie jego rekordy. Nie da się tego cofnąć."
    override val discardQuestion = "Odrzucić niezapisane zmiany?"
    override val discardHelp = "Zmiany nie są jeszcze zapisane."
    override val keepEditing = "Edytuj dalej"
    override val discard = "Odrzuć"
    override val exportImport = "Eksport / import"
    override val details = "Szczegóły"
    override val editSource = "Edytuj źródło"
    override val noSources = "Nie ma jeszcze źródeł. Dodaj pierwsze przyciskiem Nowe źródło."
    override val noDatasets = "Nie ma jeszcze zbiorów danych. Dodaj pierwszy przyciskiem Nowy zbiór danych."
    override val newSource = "Nowe źródło"
    override val allSources = "Wszystkie źródła"
    override val channel = "Kanał"
    override val rateLimit = "Limit na sekundę"
    override val mapping = "Mapowanie"
    override val addField = "Dodaj pole"
    override val mappingJson = "Mapowanie JSON"
    override val applyJson = "Zastosuj JSON"
    override val editAsJson = "Edytuj mapowanie jako JSON"
    override val saveSource = "Zapisz źródło"
    override val deleteSource = "Usuń źródło"
    override val target = "Cel"
    override val path = "Ścieżka"
    override val status = "Stan"
    override val paused = "Wstrzymane"
    override val token = "Token"
    override val newToken = "Nowy token"
    override val newTokenHelp = "Obecny token od razu przestanie działać."
    override val createToken = "Utwórz token"
    override val copyToken = "Skopiuj token teraz, widać go tylko raz."
    override val testMapping = "Sprawdź mapowanie"
    override val samplePayload = "Przykładowe dane (JSON)"
    override val bundleJson = "Paczka JSON"
    override val exportBundle = "Eksportuj"
    override val importBundle = "Importuj"
    override val favourite = "Ulubiony"
    override val noDashboardsEditor = "Nie ma jeszcze dashboardów. Utwórz pierwszy przyciskiem Nowy dashboard."
    override val noDashboardsViewer = "Nie ma jeszcze dashboardów. Poproś edytora o udostępnienie."
    override val serverUnreachable = "Brak połączenia z serwerem. Sprawdź sieć i spróbuj ponownie."
    override val providerUnreachable = "Brak połączenia z serwerem logowania. Sprawdź sieć i spróbuj ponownie."
    override val noProvider = "Serwer nie ma skonfigurowanego logowania"
    override val noBrowserAnswer = "Przeglądarka nie odpowiedziała, spróbuj ponownie"
    override val signInExpired = "Logowanie wygasło, spróbuj ponownie"
    override val notSignInAnswer = "To nie jest odpowiedź logowania"
    override val signInDone = "Gotowe, zamknij to okno i wróć do StatsFlow"
    override val noBroker = "Serwer nie ma brokera (BROKER=none): wiadomości Pub/sub nie są odbierane"
    override val language = "Język"
    override val hour1 = "1 godzina"
    override val hours24 = "24 godziny"
    override val days7 = "7 dni"
    override val days30 = "30 dni"
    override val never = "nigdy"

    override fun date(
        month: String,
        day: String,
    ) = "$day.$month"

    override fun invalidJson(reason: String?) = "Niepoprawny JSON: $reason"

    override fun oneOf(allowed: String) = "Jedno z: $allowed"

    override fun emptyOrAtLeast(min: Int) = "Puste pole albo co najmniej $min"

    override fun invalidName(name: String) = "„$name”: litery, cyfry i _, na początku litera lub _, najwyżej 63 znaki"

    override fun duplicateName(name: String) = "„$name” występuje więcej niż raz"

    override fun reservedName(name: String) = "„$name” to nazwa zastrzeżona"

    override fun invalidMapping(reason: String?) = "Niepoprawne mapowanie: $reason"

    override fun unsupportedWidget(type: String) = "Widżet „$type” nie jest jeszcze obsługiwany"

    override fun unknownVariable(name: String) = "Nieznana zmienna \$$name"

    override fun optional(label: String) = "$label (opcjonalnie)"

    override fun every(period: String) = "Co $period"

    override fun colorIs(color: String) = "Kolor: $color"

    override fun deleteDashboardQuestion(title: String) = "Usunąć dashboard $title?"

    override fun widgetWithoutMeasure(title: String) = "Widżet $title musi mieć co najmniej jedną miarę"

    override fun deleted(name: String) = "Usunięto: $name"

    override fun deletedSource(id: String) = "Usunięto źródło $id"

    override fun named(name: String) = "jako $name"

    override fun mappedFrom(
        target: String,
        path: String,
    ) = "$target z $path"

    override fun more(count: Int) = "jeszcze $count"

    override fun lastSeen(time: String) = "Ostatnio: $time"

    override fun pushAddress(path: String) = "Adres do wysyłania: $path"

    override fun kafkaAddress(
        topic: String,
        key: String,
    ) = "Temat Kafka $topic, klucz rekordu $key, nagłówek Authorization: Bearer <token źródła>"

    override fun jetStreamAddress(subject: String) = "Temat JetStream $subject, nagłówek Authorization: Bearer <token źródła>"

    override fun lastRecord(time: String) = "Ostatni rekord: $time"

    override fun accepted(
        hour: Long,
        day: Long,
    ) = "Przyjęte: $hour w ostatniej godzinie, $day w ostatniej dobie"

    override fun rejected(
        hour: Long,
        day: Long,
    ) = "Odrzucone: $hour w ostatniej godzinie, $day w ostatniej dobie"

    override fun records(count: Int) = "Rekordy: $count"

    override fun imported(
        created: Int,
        updated: Int,
    ) = "Zaimportowano: $created nowych, $updated zmienionych"

    override fun nothingImported(errors: Int) = "Nic nie zaimportowano, błędy: $errors"

    override fun wrongProvider(
        actual: String,
        expected: String,
    ) = "Serwer logowania przedstawia się jako $actual, a nie $expected"

    override fun providerStatus(status: String) = "Serwer logowania odpowiedział $status, spróbuj ponownie"
}
