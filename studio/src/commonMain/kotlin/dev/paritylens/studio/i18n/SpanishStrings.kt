package dev.paritylens.studio.i18n

import dev.paritylens.core.DiffKind
import dev.paritylens.core.Difference
import dev.paritylens.core.HAlign
import dev.paritylens.core.Platform
import dev.paritylens.core.Severity
import kotlin.math.abs

object SpanishStrings : Strings {
    override val language = Language.ES

    override val badgeStudio = "Studio"
    override val badgeWebViewer = "Visor web"
    override val badgeWebViewerOffline = "Visor web · sin conexión"
    override val sideBySide = "Lado a lado"
    override val overlay = "Superponer"
    override val captureAll = "Capturar todo"
    override val offline = "sin conexión"
    override val languageMenu = "Idioma"

    override val waitingForDevices = "Esperando dispositivos…"
    override fun lookingForHost(host: String) = "Buscando el host de Studio en $host…"
    override val emptyHint = "Ejecuta una app que envuelva su interfaz en ParityProbe { … }."
    override val demoLabel = "La demo:"
    override val probesConnectTo = "Las sondas se conectan a"

    override val screensHeader = "PANTALLAS"
    override val noCapturesYet = "Aún no hay capturas. Pulsa Capturar todo."
    override val oneSideOnly = "solo una"
    override val matches = "coincide"

    override val noScreen = "Sin pantalla"
    override val parityScore = "Paridad"
    override val onlyOneDevice = "Solo un dispositivo ha capturado esta pantalla. Ábrela en otro dispositivo o pulsa Capturar todo."
    override val noScreenshot = "Sin captura (solo diseño)"
    override val overlayOpacity = "Opacidad de B"
    override fun notRendered(tag: String) = "$tag — no se muestra"
    override fun screenshotOf(screen: String, device: String) = "Captura de $screen en $device"

    override val differences = "Diferencias"
    override fun foundAndMatching(found: Int, matching: Int) = "$found encontradas · $matching coinciden"
    override val pickTwoDevices = "Elige dos dispositivos que hayan capturado esta pantalla."
    override val noDifferences = "Sin diferencias. Todos los elementos marcados coinciden en ambas plataformas."
    override val copyJsonReport = "Copiar informe JSON"
    override fun explainTitle(number: Int) = "Explicación #$number"
    override fun asking(model: String) = "Consultando a $model…"
    override val askAi = "Preguntar a la IA"
    override val askAgain = "Preguntar de nuevo"
    override val aiFailed = "La consulta a la IA ha fallado."
    override val aiKeyHint = "Define ANTHROPIC_API_KEY antes de arrancar Studio para obtener explicaciones de IA."

    override fun platform(platform: Platform) = when (platform) {
        Platform.ANDROID -> "Android"
        Platform.IOS -> "iOS"
        Platform.DESKTOP -> "Escritorio"
        Platform.WEB -> "Web"
    }

    override fun kind(kind: DiffKind) = when (kind) {
        DiffKind.MISSING -> "falta"
        DiffKind.ORDER -> "orden"
        DiffKind.OFFSET -> "desplazamiento"
        DiffKind.SIZE -> "tamaño"
        DiffKind.TEXT_WRAP -> "salto de línea"
        DiffKind.ALIGNMENT -> "alineación"
    }

    override fun severity(severity: Severity) = when (severity) {
        Severity.MAJOR -> "grave"
        Severity.MINOR -> "leve"
    }

    override fun alignment(align: HAlign) = when (align) {
        HAlign.START -> "al inicio"
        HAlign.CENTER -> "al centro"
        HAlign.END -> "al final"
        HAlign.STRETCH -> "a todo el ancho"
    }

    override fun hint(kind: DiffKind) = when (kind) {
        DiffKind.MISSING ->
            "Algo omite este composable en una plataforma. Busca un valor expect/actual, una comprobación de " +
                "plataforma o una rama según el tamaño de ventana que lo oculte, o un recurso que falte en ese source set."
        DiffKind.ORDER ->
            "La propia estructura cambia. Suele deberse a usar un Row en ventanas grandes y un Column en móviles, " +
                "o a una rama por plataforma que coloca los hijos en otro orden."
        DiffKind.OFFSET ->
            "Cambia el espacio por encima de este elemento. Revisa si hay un Spacer o un padding en un source set " +
                "de plataforma, insets aplicados solo en una, o tamaños mínimos táctiles. Mejor Arrangement.spacedBy(...) en commonMain."
        DiffKind.SIZE ->
            "El elemento mide distinto. Los sospechosos habituales son tamaños fijos, las fuentes e interlineados " +
                "por defecto de cada plataforma y los tamaños mínimos táctiles."
        DiffKind.TEXT_WRAP ->
            "El texto tiene distinto espacio. En un móvil estrecho suele ser normal, pero decídelo a propósito: " +
                "usa maxLines y overflow, acorta el texto o escala la fuente según el ancho."
        DiffKind.ALIGNMENT ->
            "Cambia la alineación horizontal. Revisa horizontalAlignment, contentAlignment, Modifier.align y " +
                "fillMaxWidth en busca de valores por plataforma."
    }

    override fun describe(difference: Difference, baseline: String, other: String): String = with(difference) {
        when (kind) {
            DiffKind.MISSING ->
                if (presentOnBaseline != false) "Falta en $other (solo está en $baseline)." else "Falta en $baseline (solo está en $other)."
            DiffKind.ORDER -> "Aparece encima de `$relativeTo` en $other, pero debajo en $baseline."
            DiffKind.OFFSET -> {
                val direction = if (delta() > 0) "más abajo" else "más arriba"
                val from = relativeTo?.let { "`$it`" } ?: "el borde superior del contenido"
                "Está ${dp(abs(delta()))} dp $direction en $other, medido desde $from " +
                    "(separación de ${dp(baselineValue)} dp en $baseline frente a ${dp(otherValue)} dp en $other)."
            }
            DiffKind.TEXT_WRAP -> {
                val (a, b) = lines()
                "Ocupa ${lines(a)} en $baseline y ${lines(b)} en $other."
            }
            DiffKind.SIZE ->
                "${if (isHeight()) "Alto" else "Ancho"} de ${dp(baselineValue)} dp en $baseline frente a ${dp(otherValue)} dp en $other."
            DiffKind.ALIGNMENT ->
                "Alineado ${alignment(baselineAlign ?: HAlign.START)} en $baseline, pero ${alignment(otherAlign ?: HAlign.START)} en $other."
        }
    }

    private fun lines(n: Int) = if (n == 1) "1 línea" else "$n líneas"
}
