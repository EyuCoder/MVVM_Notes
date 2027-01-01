package com.codexo.notes.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.codexo.notes.R

@Composable
fun BackButton(onClick: () -> Unit) {
    IconButton(onClick) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
    }
}

private val openableSchemes = setOf("http", "https", "mailto", "tel")

/** Opens [url] in another app. Other schemes are refused: an imported note is untrusted text. */
fun Context.openLink(url: String) {
    val typed = url.toUri()
    val uri = if (typed.scheme == null && url.startsWith("www.")) "https://$url".toUri() else typed
    try {
        if (uri.scheme?.lowercase() !in openableSchemes) throw ActivityNotFoundException()
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.link_failed, Toast.LENGTH_SHORT).show()
    }
}
