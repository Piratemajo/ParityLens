package dev.paritylens.studio.i18n

import dev.paritylens.core.DiffKind
import dev.paritylens.core.Difference
import dev.paritylens.core.HAlign
import dev.paritylens.core.Platform
import dev.paritylens.core.Severity
import kotlin.math.abs

// "na platformie X" sidesteps declining platform names.
object PolishStrings : Strings {
    override val language = Language.PL

    override val badgeStudio = "Studio"
    override val badgeWebViewer = "Podgląd w przeglądarce"
    override val badgeWebViewerOffline = "Podgląd w przeglądarce · offline"
    override val sideBySide = "Obok siebie"
    override val overlay = "Nakładka"
    override val captureAll = "Przechwyć wszystko"
    override val offline = "offline"
    override val languageMenu = "Język"

    override val waitingForDevices = "Czekam na urządzenia…"
    override fun lookingForHost(host: String) = "Szukam hosta Studio pod adresem $host…"
    override val emptyHint = "Uruchom aplikację, której interfejs jest opakowany w ParityProbe { … }."
    override val demoLabel = "Demo:"
    override val probesConnectTo = "Sondy łączą się z"

    override val screensHeader = "EKRANY"
    override val noCapturesYet = "Brak zrzutów. Naciśnij „Przechwyć wszystko”."
    override val oneSideOnly = "tylko jedno"
    override val matches = "zgodny"

    override val noScreen = "Brak ekranu"
    override val parityScore = "Zgodność"
    override val onlyOneDevice = "Ten ekran przechwyciło tylko jedno urządzenie. Otwórz go na innym urządzeniu lub naciśnij „Przechwyć wszystko”."
    override val noScreenshot = "Brak zrzutu ekranu (tylko układ)"
    override val overlayOpacity = "Krycie B"
    override fun notRendered(tag: String) = "$tag — nie wyświetlono"
    override fun screenshotOf(screen: String, device: String) = "Zrzut ekranu $screen, urządzenie $device"

    override val differences = "Różnice"
    override fun foundAndMatching(found: Int, matching: Int) = "różnice: $found · zgodne: $matching"
    override val pickTwoDevices = "Wybierz dwa urządzenia, które przechwyciły ten ekran."
    override val noDifferences = "Brak różnic. Wszystkie oznaczone elementy są zgodne na obu platformach."
    override val copyJsonReport = "Kopiuj raport JSON"
    override fun explainTitle(number: Int) = "Wyjaśnienie #$number"
    override fun asking(model: String) = "Pytam model $model…"
    override val askAi = "Zapytaj AI"
    override val askAgain = "Zapytaj ponownie"
    override val aiFailed = "Zapytanie do AI nie powiodło się."
    override val aiKeyHint = "Ustaw ANTHROPIC_API_KEY przed uruchomieniem Studio, aby otrzymywać wyjaśnienia AI."

    override fun platform(platform: Platform) = when (platform) {
        Platform.ANDROID -> "Android"
        Platform.IOS -> "iOS"
        Platform.DESKTOP -> "Desktop"
        Platform.WEB -> "Web"
    }

    override fun kind(kind: DiffKind) = when (kind) {
        DiffKind.MISSING -> "brak"
        DiffKind.ORDER -> "kolejność"
        DiffKind.OFFSET -> "przesunięcie"
        DiffKind.SIZE -> "rozmiar"
        DiffKind.TEXT_WRAP -> "zawijanie tekstu"
        DiffKind.ALIGNMENT -> "wyrównanie"
    }

    override fun severity(severity: Severity) = when (severity) {
        Severity.MAJOR -> "poważna"
        Severity.MINOR -> "drobna"
    }

    override fun alignment(align: HAlign) = when (align) {
        HAlign.START -> "do początku"
        HAlign.CENTER -> "do środka"
        HAlign.END -> "do końca"
        HAlign.STRETCH -> "na całą szerokość"
    }

    override fun hint(kind: DiffKind) = when (kind) {
        DiffKind.MISSING ->
            "Na jednej z platform ten composable jest pomijany. Szukaj wartości expect/actual, sprawdzenia " +
                "platformy lub warunku zależnego od rozmiaru okna, który go ukrywa, albo zasobu brakującego w tym source secie."
        DiffKind.ORDER ->
            "Różni się sam układ. Częsta przyczyna to Row w dużych oknach i Column na telefonach albo gałąź " +
                "zależna od platformy, która układa elementy w innej kolejności."
        DiffKind.OFFSET ->
            "Odstęp nad tym elementem jest inny. Sprawdź Spacer lub padding w source secie platformy, insets " +
                "stosowane tylko na jednej platformie albo minimalny rozmiar celu dotyku. Lepiej użyj Arrangement.spacedBy(...) w commonMain."
        DiffKind.SIZE ->
            "Element ma inny rozmiar. Zwykle winne są stałe wymiary, domyślne czcionki i interlinia platformy " +
                "oraz minimalne rozmiary celów dotyku."
        DiffKind.TEXT_WRAP ->
            "Tekst ma inną ilość miejsca. Na wąskim telefonie to często w porządku, ale zdecyduj świadomie: " +
                "ustaw maxLines i overflow, skróć tekst albo skaluj czcionkę względem szerokości."
        DiffKind.ALIGNMENT ->
            "Różni się wyrównanie w poziomie. Sprawdź horizontalAlignment, contentAlignment, Modifier.align " +
                "i fillMaxWidth pod kątem wartości zależnych od platformy."
    }

    override fun describe(difference: Difference, baseline: String, other: String): String = with(difference) {
        when (kind) {
            DiffKind.MISSING ->
                if (presentOnBaseline != false) {
                    "Brak na platformie $other (występuje tylko na platformie $baseline)."
                } else {
                    "Brak na platformie $baseline (występuje tylko na platformie $other)."
                }
            DiffKind.ORDER -> "Na platformie $other jest nad `$relativeTo`, a na platformie $baseline pod nim."
            DiffKind.OFFSET -> {
                val direction = if (delta() > 0) "niżej" else "wyżej"
                val from = relativeTo?.let { "`$it`" } ?: "górnej krawędzi treści"
                "Na platformie $other jest o ${dp(abs(delta()))} dp $direction względem $from " +
                    "(odstęp ${dp(baselineValue)} dp na platformie $baseline i ${dp(otherValue)} dp na platformie $other)."
            }
            DiffKind.TEXT_WRAP -> {
                val (a, b) = lines()
                "Zajmuje ${lines(a)} na platformie $baseline i ${lines(b)} na platformie $other."
            }
            DiffKind.SIZE ->
                "${if (isHeight()) "Wysokość" else "Szerokość"}: ${dp(baselineValue)} dp na platformie $baseline " +
                    "i ${dp(otherValue)} dp na platformie $other."
            DiffKind.ALIGNMENT ->
                "Wyrównanie ${alignment(baselineAlign ?: HAlign.START)} na platformie $baseline, " +
                    "ale ${alignment(otherAlign ?: HAlign.START)} na platformie $other."
        }
    }

    // 1 linię, 2-4 linie, 5+ linii; 12-14 take "linii".
    private fun lines(n: Int): String {
        val word = when {
            n == 1 -> "linię"
            n % 10 in 2..4 && n % 100 !in 12..14 -> "linie"
            else -> "linii"
        }
        return "$n $word"
    }
}
