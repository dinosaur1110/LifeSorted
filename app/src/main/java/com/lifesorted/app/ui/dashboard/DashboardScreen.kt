package com.lifesorted.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.ui.dashboard.components.DashboardBreakdownCard
import com.lifesorted.app.ui.dashboard.components.DashboardDuesCard
import com.lifesorted.app.ui.dashboard.components.DashboardHeroCard
import com.lifesorted.app.ui.dashboard.components.DashboardHorizonBar

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onSelectHorizon: (DashboardHorizon) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onResetPeriod: () -> Unit,
    onOpenDues: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.summary
    if (summary == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DashboardHorizonBar(
                horizon = uiState.horizon,
                window = summary.window,
                periodOffset = uiState.periodOffset,
                onSelectHorizon = onSelectHorizon,
                onPreviousPeriod = onPreviousPeriod,
                onNextPeriod = onNextPeriod,
                onResetPeriod = onResetPeriod
            )
        }

        item {
            DashboardHeroCard(
                summary = summary,
                modulePrefs = uiState.modulePrefs
            )
        }

        uiState.duesOverview?.let { dues ->
            item {
                DashboardDuesCard(
                    overview = dues,
                    onOpenDues = onOpenDues
                )
            }
        }

        item {
            DashboardBreakdownCard(slices = summary.slices)
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
