package com.songlib.feature.account.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.songlib.core.ui.R as CoreR
import com.songlib.feature.account.R

// Logged-in sheet body: a neutral "Sign out" box and a reddish "Delete the Account" box
@Composable
fun SignedInSheetContent(
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetActionBox(
            icon = Icons.Default.Logout,
            title = stringResource(CoreR.string.account_sign_out),
            disclaimer = stringResource(R.string.account_sign_out_disclaimer),
            containerColor = Color.Transparent,
            contentColor = colors.onSurface,
            disclaimerColor = colors.onSurfaceVariant,
            border = BorderStroke(1.dp, colors.outlineVariant),
            onClick = onSignOut,
        )
        SheetActionBox(
            icon = Icons.Default.DeleteForever,
            title = stringResource(R.string.account_delete_action),
            disclaimer = stringResource(R.string.account_delete_disclaimer),
            containerColor = colors.errorContainer,
            contentColor = colors.onErrorContainer,
            disclaimerColor = colors.onErrorContainer.copy(alpha = 0.8f),
            border = null,
            onClick = onDeleteAccount,
        )
    }
}

@Composable
private fun SheetActionBox(
    icon: ImageVector,
    title: String,
    disclaimer: String,
    containerColor: Color,
    contentColor: Color,
    disclaimerColor: Color,
    border: BorderStroke?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Column(
            modifier = Modifier
                .clip(shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = disclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = disclaimerColor,
                modifier = Modifier.padding(start = 40.dp),
            )
        }
    }
}
