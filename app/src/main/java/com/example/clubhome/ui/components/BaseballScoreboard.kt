package com.example.clubhome.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clubhome.ui.game.PlayerLineup
import kotlinx.coroutines.delay

val DarkNavyHeader = Color(0xFF001254)
val LightScoreboardBg = Color(0xFFE8F3FC)
val BoardBorderColor = Color(0xFFBBE0FC)
val AccentGold = Color(0xFFFFC107)
val ActiveGreen = Color(0xFF2E7D32)
val ActiveRed = Color(0xFFD32F2F)

fun getActiveBatterName(
    activeLineup: List<PlayerLineup>,
    team1Lineup: List<PlayerLineup> = emptyList(),
    team2Lineup: List<PlayerLineup> = emptyList()
): String {
    fun isDh(pos: String): Boolean {
        val clean = pos.trim()
        return clean == "10" || clean.equals("DH", ignoreCase = true) || clean.startsWith("10")
    }

    fun hasValidName(p: PlayerLineup): Boolean {
        return !p.substituteName.isNullOrBlank() || (p.name != "Seleccionar" && p.name.isNotBlank())
    }

    val dhInActive = activeLineup.filter { isDh(it.position) && hasValidName(it) }
    if (dhInActive.isNotEmpty()) {
        val lastDh = dhInActive.last()
        return if (!lastDh.substituteName.isNullOrBlank()) {
            lastDh.substituteName
        } else {
            lastDh.name
        }
    }

    val dhInTeam1 = team1Lineup.filter { isDh(it.position) && hasValidName(it) }
    if (dhInTeam1.isNotEmpty()) {
        val lastDh = dhInTeam1.last()
        return if (!lastDh.substituteName.isNullOrBlank()) {
            lastDh.substituteName
        } else {
            lastDh.name
        }
    }

    val dhInTeam2 = team2Lineup.filter { isDh(it.position) && hasValidName(it) }
    if (dhInTeam2.isNotEmpty()) {
        val lastDh = dhInTeam2.last()
        return if (!lastDh.substituteName.isNullOrBlank()) {
            lastDh.substituteName
        } else {
            lastDh.name
        }
    }

    return "--"
}

@Composable
fun BaseballScoreboard(
    homeTeamName: String,
    awayTeamName: String,
    team1Lineup: List<PlayerLineup>,
    team2Lineup: List<PlayerLineup>,
    team1Runs: Int = 0,
    team2Runs: Int = 0,
    team1Hits: Int,
    team2Hits: Int,
    team1Errors: Int,
    team2Errors: Int,
    homeRuns: Int = 0,
    pitchCount: Int = 0,
    currentInning: Int = 1,
    totalInnings: Int = 10,
    balls: Int = 0,
    strikes: Int = 0,
    outs: Int = 0,
    activeBatterName: String? = null,
    activePitcherName: String? = null,
    homeRunMessage: String? = null,
    homeRunTimestamp: Long = 0L,
    isCoachMode: Boolean = false,
    onAdjustBalls: ((Int) -> Unit)? = null,
    onAdjustStrikes: ((Int) -> Unit)? = null,
    onAdjustOuts: ((Int) -> Unit)? = null,
    onAdjustHits: ((Int) -> Unit)? = null,
    onAdjustErrors: ((Int) -> Unit)? = null,
    onAdjustHomeRuns: ((Int) -> Unit)? = null,
    onAdjustPitches: ((Int) -> Unit)? = null,
    onAdjustInning: ((Int) -> Unit)? = null,
    onNextBatter: (() -> Unit)? = null,
    onPreviousBatter: (() -> Unit)? = null,
    onNextPitcher: (() -> Unit)? = null,
    onPreviousPitcher: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(homeRunTimestamp) {
        if (homeRunTimestamp > 0L) {
            while (System.currentTimeMillis() - homeRunTimestamp < 8000L) {
                currentTime = System.currentTimeMillis()
                delay(200L)
            }
            currentTime = System.currentTimeMillis()
        }
    }

    val isHomeRunActive = homeRunMessage != null && (currentTime - homeRunTimestamp < 8000L)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = LightScoreboardBg),
        border = BorderStroke(1.5.dp, BoardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // BANNER SUPERIOR DE PANTALLA
            if (isHomeRunActive) {
                Surface(
                    color = DarkNavyHeader,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, AccentGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = homeRunMessage ?: "HOME RUN!!! ⚾",
                            color = AccentGold,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // FILA 1: BATEADOR, LANZADOR, HOME (Equipo 1), AWAY (Equipo 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreBoxCell(
                    label = "BATEADOR",
                    valueText = activeBatterName ?: "--",
                    isClickable = isCoachMode && (onNextBatter != null || onPreviousBatter != null),
                    onNext = onNextBatter,
                    onPrevious = onPreviousBatter,
                    modifier = Modifier.weight(1.8f)
                )

                ScoreBoxCell(
                    label = "LANZADOR",
                    valueText = activePitcherName ?: "--",
                    isClickable = isCoachMode && (onNextPitcher != null || onPreviousPitcher != null),
                    onNext = onNextPitcher,
                    onPrevious = onPreviousPitcher,
                    modifier = Modifier.weight(1.8f)
                )

                ScoreBoxCounter(
                    label = homeTeamName.ifBlank { "HOME" },
                    value = team1Runs,
                    activeColor = ActiveGreen,
                    isCoachMode = false,
                    onDelta = null,
                    modifier = Modifier.weight(1.1f)
                )

                ScoreBoxCounter(
                    label = awayTeamName.ifBlank { "AWAY" },
                    value = team2Runs,
                    activeColor = ActiveGreen,
                    isCoachMode = false,
                    onDelta = null,
                    modifier = Modifier.weight(1.1f)
                )
            }

            // FILA 2: INNING, PITCH, BALL, STRIKE, OUT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreBoxCounter(
                    label = "INNING",
                    value = currentInning,
                    activeColor = AccentGold,
                    isCoachMode = isCoachMode,
                    onDelta = onAdjustInning,
                    modifier = Modifier.weight(1f)
                )

                ScoreBoxCounter(
                    label = "PITCH",
                    value = pitchCount,
                    activeColor = AccentGold,
                    isCoachMode = isCoachMode,
                    onDelta = onAdjustPitches,
                    modifier = Modifier.weight(1f)
                )

                ScoreBoxCounter(
                    label = "BALL",
                    value = balls,
                    activeColor = ActiveGreen,
                    isCoachMode = isCoachMode,
                    onDelta = onAdjustBalls,
                    modifier = Modifier.weight(1f)
                )

                ScoreBoxCounter(
                    label = "STRIKE",
                    value = strikes,
                    activeColor = AccentGold,
                    isCoachMode = isCoachMode,
                    onDelta = onAdjustStrikes,
                    modifier = Modifier.weight(1f)
                )

                ScoreBoxCounter(
                    label = "OUT",
                    value = outs,
                    activeColor = ActiveRed,
                    isCoachMode = isCoachMode,
                    onDelta = onAdjustOuts,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ScoreBoxCell(
    label: String,
    valueText: String,
    isClickable: Boolean = false,
    onNext: (() -> Unit)? = null,
    onPrevious: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(DarkNavyHeader, RoundedCornerShape(6.dp))
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isClickable && onPrevious != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onPrevious() }
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "◀",
                        color = Color(0xFFBBE2FA),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }

            Text(
                text = label,
                color = Color(0xFFBBE2FA),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (isClickable && onNext != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onNext() }
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "▶",
                        color = Color(0xFFBBE2FA),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = valueText,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.let {
                if (isClickable && onNext != null) {
                    it.clickable { onNext() }
                } else it
            }
        )
    }
}

@Composable
private fun ScoreBoxCounter(
    label: String,
    value: Int,
    activeColor: Color,
    isCoachMode: Boolean,
    onDelta: ((Int) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(DarkNavyHeader, RoundedCornerShape(6.dp))
            .padding(vertical = 3.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = Color(0xFFBBE2FA),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$value",
            color = if (value > 0) activeColor else Color.Gray,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black
        )

        if (isCoachMode && onDelta != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = "-",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onDelta(-1) }
                )
                Text(
                    text = "+",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onDelta(1) }
                )
            }
        }
    }
}
