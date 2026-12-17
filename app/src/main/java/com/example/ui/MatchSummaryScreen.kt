package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.MatchSummary
import com.example.model.Role
import com.example.ui.theme.AuraTeal
import com.example.ui.theme.BorderMist
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.EntityCrimson
import com.example.ui.theme.GeneratorAmber
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidBlack

@Composable
fun MatchSummaryScreen(
    summary: MatchSummary,
    onPlayAgain: () -> Unit,
    onReturnLobby: () -> Unit
) {
    BackHandler(onBack = onReturnLobby)

    val isVictory = summary.verdictTitle.contains("ESCAPED") ||
        summary.verdictTitle.contains("MERCILESS") ||
        summary.verdictTitle.contains("RUTHLESS")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = summary.verdictTitle,
                style = MaterialTheme.typography.displaySmall,
                color = if (isVictory) (if (summary.role == Role.SURVIVOR) AuraTeal else CrimsonGlow) else EntityCrimson,
                textAlign = TextAlign.Center
            )
            Text(
                text = summary.verdictSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, BorderMist, RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("TRIAL REPORT • ${summary.mapName.uppercase()}", style = MaterialTheme.typography.titleMedium, color = GeneratorAmber)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Generators Repaired", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${summary.gensCompleted} / 5", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Survivors Escaped", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${summary.escapedCount} / 4", style = MaterialTheme.typography.titleSmall, color = AuraTeal)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Survivors Sacrificed", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${summary.sacrificedCount} / 4", style = MaterialTheme.typography.titleSmall, color = CrimsonGlow)
                    }

                    HorizontalDivider(color = BorderMist)
                    Text("BLOODPOINT CATEGORIES", style = MaterialTheme.typography.labelMedium, color = CrimsonGlow)

                    summary.categoryScores.forEach { (cat, score) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(cat, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("+$score BP", style = MaterialTheme.typography.titleSmall, color = GeneratorAmber)
                        }
                    }

                    HorizontalDivider(color = BorderMist)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TOTAL EARNED", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text("+${summary.totalBpEarned} BP", style = MaterialTheme.typography.titleMedium, color = CrimsonGlow)
                    }
                }
            }

            Button(
                onClick = onPlayAgain,
                colors = ButtonDefaults.buttonColors(containerColor = EntityCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("play_again_button")
            ) {
                Text("ENTER NEXT TRIAL", style = MaterialTheme.typography.titleMedium)
            }

            OutlinedButton(
                onClick = onReturnLobby,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("return_campfire_button")
            ) {
                Text("RETURN TO CAMPFIRE", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
