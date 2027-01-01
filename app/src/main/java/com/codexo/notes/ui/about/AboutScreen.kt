package com.codexo.notes.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.codexo.notes.BuildConfig
import com.codexo.notes.R
import com.codexo.notes.ui.BackButton
import com.codexo.notes.ui.openLink

private const val SOURCE_URL = "https://github.com/EyuCoder/MVVM_Notes"
private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.codexo.notes"
private const val CONTACT_URL = "https://instagram.com/_sczr"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar({ Text(stringResource(R.string.about)) }, navigationIcon = { BackButton(onBack) })
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.ic_logo),
                    contentDescription = null,
                    Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(Modifier.padding(start = 14.dp)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        stringResource(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                stringResource(R.string.about_description),
                Modifier.padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            Card(
                onClick = { context.openLink(SOURCE_URL) },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.ic_github),
                        contentDescription = null,
                        Modifier.size(48.dp),
                        tint = Color.Unspecified,
                    )
                    Text(
                        stringResource(R.string.get_source_code),
                        Modifier.padding(start = 14.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            OutlinedButton({ context.openLink(PLAY_STORE_URL) }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.rate_this_app))
            }
            OutlinedButton({ context.openLink(CONTACT_URL) }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.contact_me))
            }
        }
    }
}
