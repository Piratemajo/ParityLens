package dev.paritylens.probe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.text.TextLayoutResult

/**
 * Marks a node for comparison. Use the same tag on every platform. No-op outside a [ParityProbe].
 *
 * ```
 * Button(onClick = ::signIn, modifier = Modifier.parityTag("login_button")) { Text("Sign in") }
 * ```
 */
fun Modifier.parityTag(tag: String): Modifier = this then ParityTagElement(tag)

/** Pass as `onTextLayout` to enable the text wrap check for [tag]. */
@Composable
fun parityTextLayout(tag: String): (TextLayoutResult) -> Unit {
    val registry = LocalParityRegistry.current
    return remember(registry, tag) { { result -> registry?.setLineCount(tag, result.lineCount) } }
}

private data class ParityTagElement(val tag: String) : ModifierNodeElement<ParityTagNode>() {
    override fun create() = ParityTagNode(tag)

    override fun update(node: ParityTagNode) {
        if (node.tag != tag) {
            node.forget()
            node.tag = tag
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "parityTag"
        properties["tag"] = tag
    }
}

private class ParityTagNode(var tag: String) :
    Modifier.Node(),
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    private var registry: ParityRegistry? = null
    private var coordinates: LayoutCoordinates? = null

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val current = currentValueOf(LocalParityRegistry) ?: return
        registry = current
        this.coordinates = coordinates
        current.update(tag, coordinates)
    }

    fun forget() {
        registry?.remove(tag, coordinates)
    }

    override fun onDetach() {
        forget()
        registry = null
        coordinates = null
    }
}
