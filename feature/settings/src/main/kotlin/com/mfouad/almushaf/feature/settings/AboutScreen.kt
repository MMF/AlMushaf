package com.mfouad.almushaf.feature.settings

import com.mfouad.almushaf.core.designsystem.AppIcons
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.R as DesignR
import com.mfouad.almushaf.core.designsystem.exceptBottom

/** What the app is, and where every piece of its content comes from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_about)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding.exceptBottom()).verticalScroll(rememberScrollState()).padding(bottom = padding.calculateBottomPadding())
                .padding(horizontal = AppTheme.spacing.gutter).testTag("about"),
        ) {
            Text(stringResource(R.string.about_intro), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 16.dp))
            Source(R.string.about_text_title, R.string.about_text_body)
            Source(R.string.about_pages_title, R.string.about_pages_body)
            Source(R.string.about_data_title, R.string.about_data_body)
            Source(R.string.about_morph_title, R.string.about_morph_body)
            Source(R.string.about_gloss_title, R.string.about_gloss_body)
            Source(R.string.about_audio_title, R.string.about_audio_body)
            Source(R.string.about_ui_font_title, R.string.about_ui_font_body)
            Source(R.string.about_privacy_title, R.string.about_privacy_body)
        }
    }
}

@Composable
private fun Source(title: Int, body: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
    Text(
        stringResource(body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
    )
}

/** The privacy policy: what the app stores, what it sends, and to whom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_privacy)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding.exceptBottom()).verticalScroll(rememberScrollState()).padding(bottom = padding.calculateBottomPadding())
                .padding(horizontal = AppTheme.spacing.gutter).padding(bottom = 24.dp).testTag("privacy"),
        ) {
            Text(stringResource(R.string.privacy_intro), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 16.dp))
            Source(R.string.privacy_collect_title, R.string.privacy_collect_body)
            Source(R.string.privacy_device_title, R.string.privacy_device_body)
            Source(R.string.privacy_network_title, R.string.privacy_network_body)
            Source(R.string.privacy_permissions_title, R.string.privacy_permissions_body)
            Source(R.string.privacy_bluetooth_title, R.string.privacy_bluetooth_body)
            Source(R.string.privacy_children_title, R.string.privacy_children_body)
            Source(R.string.privacy_changes_title, R.string.privacy_changes_body)
            Source(R.string.privacy_contact_title, R.string.privacy_contact_body)
        }
    }
}
