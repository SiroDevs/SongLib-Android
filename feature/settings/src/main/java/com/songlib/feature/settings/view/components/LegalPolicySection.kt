package com.songlib.feature.settings.view.components

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.songlib.core.common.utils.LegalUrls
import com.songlib.core.common.utils.openUrl
import com.songlib.feature.settings.R

// Provides permanent access to the app privacy policy.
@Composable
fun LegalPolicySection() {
    val context = LocalContext.current

    SettingsSectionTitle(stringResource(R.string.privacy_section_title))
    ListItem(
        leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
        headlineContent = { Text(stringResource(R.string.privacy_policy_title)) },
        supportingContent = { Text(stringResource(R.string.privacy_policy_summary)) },
        modifier = Modifier.clickable { openUrl(context, LegalUrls.PRIVACY_POLICY) },
    )
    HorizontalDivider()
}
