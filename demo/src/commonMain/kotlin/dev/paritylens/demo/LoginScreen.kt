package dev.paritylens.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paritylens.probe.parityTag
import dev.paritylens.probe.parityTextLayout

@Composable
internal fun LoginScreen(quirks: Quirks, onSignIn: () -> Unit, modifier: Modifier = Modifier) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(modifier) {
        BasicText(
            "Welcome back to Kotlin Notes",
            style = TextStyle(color = DemoColors.Text, fontSize = 29.sp, fontWeight = FontWeight.Bold, lineHeight = 35.sp),
            // Not planted: this genuinely wraps on phones.
            onTextLayout = parityTextLayout("title"),
            modifier = Modifier.fillMaxWidth().parityTag("title"),
        )
        Spacer(Modifier.height(8.dp))
        BasicText(
            "Sign in to sync your notes",
            style = TextStyle(color = DemoColors.Muted, fontSize = 15.sp),
            modifier = Modifier.parityTag("subtitle"),
        )
        Spacer(Modifier.height(28.dp))
        InputField("Email", email, { email = it }, Modifier.fillMaxWidth().parityTag("email_field"))
        Spacer(Modifier.height(16.dp))
        InputField("Password", password, { password = it }, Modifier.fillMaxWidth().parityTag("password_field"), password = true)
        Spacer(Modifier.height(24.dp + quirks.extraSpaceAboveButton))
        PrimaryButton("Sign in", onSignIn, Modifier.parityTag("login_button"))
        Spacer(Modifier.height(12.dp))
        TextLink(
            "Forgot password?",
            onClick = {},
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .parityTag("forgot_link"),
        )
        if (quirks.showPromoBanner) {
            Spacer(Modifier.height(32.dp))
            BasicText(
                "New: offline mode is here",
                style = TextStyle(color = DemoColors.PromoText, fontSize = 14.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .parityTag("promo_banner")
                    .background(DemoColors.PromoBackground, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}
