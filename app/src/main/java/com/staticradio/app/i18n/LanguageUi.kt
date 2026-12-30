package com.staticradio.app.i18n

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Applies RTL for Arabic and drops letter spacing, which breaks joined Arabic letters. */
@Composable
fun Localized(content: @Composable () -> Unit) {
    val arabic = AppLanguage.isArabic
    fun TextStyle.fit() = if (arabic) copy(letterSpacing = 0.sp) else this
    val t = MaterialTheme.typography
    CompositionLocalProvider(
        LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        MaterialTheme(
            typography = t.copy(
                headlineMedium = t.headlineMedium.fit(),
                labelLarge = t.labelLarge.fit(),
                labelMedium = t.labelMedium.fit(),
                labelSmall = t.labelSmall.fit()
            ),
            content = content
        )
    }
}

@Composable
fun LanguagePicker() {
    val activity = LocalContext.current as? Activity
    Column {
        Text(tr("Language"))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("" to tr("Follow system"), "ar" to "العربية", "en" to "English").forEach { (code, label) ->
                TextButton(onClick = {
                    AppLanguage.choice = code
                    activity?.recreate()
                }) {
                    Text(label, color = if (AppLanguage.choice == code) MaterialTheme.colorScheme.primary else Color.Gray)
                }
            }
        }
    }
}
