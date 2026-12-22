package com.lifesorted.app.ui.settings.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.notifications.NotificationHelper
import com.lifesorted.app.ui.common.LifeSortedCard

@Composable
fun RemindersCard(
    remindersEnabled: Boolean,
    onRemindersEnabledChange: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingTestAfterGrant by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onRemindersEnabledChange(true)
            if (pendingTestAfterGrant) {
                pendingTestAfterGrant = false
                onSendTestReminder()
            }
        } else {
            pendingTestAfterGrant = false
            onRemindersEnabledChange(false)
            onPermissionDenied()
        }
    }

    fun requestPermissionOrRun(sendTest: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            pendingTestAfterGrant = sendTest
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            if (!remindersEnabled) onRemindersEnabledChange(true)
            if (sendTest) onSendTestReminder()
        }
    }

    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Smart Reminders",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Notifies when your milk cycle ends, when recurring bills are due tomorrow, and on Dues reminder dates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = { wantEnabled ->
                        if (wantEnabled) {
                            requestPermissionOrRun(sendTest = false)
                        } else {
                            onRemindersEnabledChange(false)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            TextButton(
                onClick = { requestPermissionOrRun(sendTest = true) }
            ) {
                Text("Send test notification")
            }
        }
    }
}
