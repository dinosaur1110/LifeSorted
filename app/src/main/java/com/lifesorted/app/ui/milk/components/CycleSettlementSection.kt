package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.ui.theme.LocalStatusColors

@Composable
fun CycleSettlementSection(
    settlement: CycleSettlementInfo?,
    canMarkSettled: Boolean,
    onMarkSettled: () -> Unit,
    onUnmarkSettled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalStatusColors.current

    if (settlement != null) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = statusColors.deliveredBg,
            border = BorderStroke(1.dp, statusColors.deliveredFg.copy(alpha = 0.25f)),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = statusColors.deliveredFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Marked as Settled",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = statusColors.deliveredFg
                        )
                        Text(
                            text = "${Formatters.formatFullDate(settlement.settledOnDate)} • ${Formatters.formatRupees(settlement.settledAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColors.deliveredFg.copy(alpha = 0.85f)
                        )
                    }
                }
                TextButton(onClick = onUnmarkSettled) {
                    Text(
                        text = "Undo",
                        color = statusColors.deliveredFg
                    )
                }
            }
        }
    } else {
        OutlinedButton(
            onClick = onMarkSettled,
            enabled = canMarkSettled,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(imageVector = Icons.Rounded.TaskAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Mark Cycle as Settled")
        }
    }
}
