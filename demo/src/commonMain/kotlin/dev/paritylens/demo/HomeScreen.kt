package dev.paritylens.demo

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paritylens.probe.parityTag

private val notes = listOf(
    "KotlinConf talk outline" to "Intro, live demo, Q&A",
    "Groceries" to "Oat milk, coffee, pierogi",
    "Ideas" to "Compare every screen on every platform",
)

@Composable
internal fun HomeScreen(onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        BasicText(
            "Your notes",
            style = TextStyle(color = DemoColors.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.parityTag("home_title"),
        )
        Spacer(Modifier.height(20.dp))
        notes.forEachIndexed { index, (title, body) ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .parityTag("note_$index")
                    .border(1.dp, DemoColors.Border, RoundedCornerShape(12.dp))
                    .padding(16.dp),
            ) {
                BasicText(title, style = TextStyle(color = DemoColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(4.dp))
                BasicText(body, style = TextStyle(color = DemoColors.Muted, fontSize = 14.sp))
            }
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(12.dp))
        TextLink("Sign out", onSignOut, Modifier.parityTag("sign_out"))
    }
}
