package com.example.clubhome.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/**
 * Función que determina el bateador activo en el marcador siguiendo las reglas:
 * 1. Busca los jugadores con posición 10 (DH).
 * 2. Si hay múltiples con posición 10, selecciona el último asignado en la alineación.
 * 3. Si el jugador tiene un cambio/sustitución, muestra el nombre del nuevo sustituto.
 */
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
    team1Hits: Int,
    team2Hits: Int,
    team1Errors: Int,
    team2Errors: Int,
    totalInnings: Int = 10,
    balls: Int = 0,
    strikes: Int = 0,
    outs: Int = 0,
    activeBatterName: String? = null,
    homeRunMessage: String? = null,
    homeRunTimestamp: Long = 0L,
    isCoachMode: Boolean = false,
    onAdjustBalls: ((Int) -> Unit)? = null,
    onAdjustStrikes: ((Int) -> Unit)? = null,
    onAdjustOuts: ((Int) -> Unit)? = null,
    onAdjustHits: ((Int) -> Unit)? = null,
    onAdjustErrors: ((Int) -> Unit)? = null,
    onAdjustHomeRuns: ((Int) -> Unit)? = null,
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

    val visitorRunsByInning = remember(team2Lineup, totalInnings) {
        List(totalInnings) { inningIdx ->
            team2Lineup.sumOf { p -> if (p.innings.getOrNull(inningIdx)?.isClosedRun == true) 1 else 0 }
        }
    }

    val homeRunsByInning = remember(team1Lineup, totalInnings) {
        List(totalInnings) { inningIdx ->
            team1Lineup.sumOf { p -> if (p.innings.getOrNull(inningIdx)?.isClosedRun == true) 1 else 0 }
        }
    }

    val totalVisitorRuns = visitorRunsByInning.sum()
    val totalHomeRuns = homeRunsByInning.sum()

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
                // Banner de Home Run animado durante 8 segundos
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
            } else {
                // Fila de BATTER | BALL | STRIKE | OUT adaptado a los colores de la App
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // CÉLULA BATTER (Muestra el jugador en posición 10 / DH o su cambio)
                    ScoreBoxCell(
                        label = "BATTER",
                        valueText = activeBatterName ?: "--",
                        modifier = Modifier.weight(1.8f)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    // CÉLULA BALL
                    ScoreBoxCounter(
                        label = "BALL",
                        value = balls,
                        activeColor = ActiveGreen,
                        isCoachMode = isCoachMode,
                        onDelta = onAdjustBalls,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    // CÉLULA STRIKE
                    ScoreBoxCounter(
                        label = "STRIKE",
                        value = strikes,
                        activeColor = AccentGold,
                        isCoachMode = isCoachMode,
                        onDelta = onAdjustStrikes,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    // CÉLULA OUT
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

            HorizontalDivider(color = BoardBorderColor, thickness = 1.dp)

            // MATRIZ DE MARCADOR POR ENTRADAS (VISITOR VS HOME)
            val matrixScrollState = rememberScrollState()

            Column(modifier = Modifier.fillMaxWidth()) {
                // Cabecera: INNING | 1 2 3 ... | R H E
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFDCEEFB), RoundedCornerShape(4.dp))
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "INNING",
                        color = DarkNavyHeader,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(68.dp).padding(start = 4.dp)
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(matrixScrollState),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..totalInnings) {
                            Text(
                                text = "$i",
                                color = DarkNavyHeader,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(26.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.width(78.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Text("R", color = ActiveGreen, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Text("H", color = DarkNavyHeader, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Text("E", color = DarkNavyHeader, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Fila VISITOR (Visitante)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = awayTeamName.uppercase(),
                        color = DarkNavyHeader,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(68.dp).padding(start = 2.dp)
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(matrixScrollState),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until totalInnings) {
                            val runInning = visitorRunsByInning.getOrElse(i) { 0 }
                            DigitCell(value = runInning, widthDp = 26)
                        }
                    }

                    Row(
                        modifier = Modifier.width(78.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DigitCell(value = totalVisitorRuns, widthDp = 26, isAccent = true)
                        DigitCell(value = team2Hits, widthDp = 26)
                        DigitCell(value = team2Errors, widthDp = 26)
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Fila HOME (Local)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = homeTeamName.uppercase(),
                        color = DarkNavyHeader,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(68.dp).padding(start = 2.dp)
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(matrixScrollState),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until totalInnings) {
                            val runInning = homeRunsByInning.getOrElse(i) { 0 }
                            DigitCell(value = runInning, widthDp = 26)
                        }
                    }

                    Row(
                        modifier = Modifier.width(78.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DigitCell(value = totalHomeRuns, widthDp = 26, isAccent = true)
                        DigitCell(value = team1Hits, widthDp = 26)
                        DigitCell(value = team1Errors, widthDp = 26)
                    }
                }
            }

            // Ajuste para modo coach (+ / - para Hits, Errores y HR)
            if (isCoachMode) {
                HorizontalDivider(color = BoardBorderColor, thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoachAdjustPill("Hits", onAdjustHits)
                    CoachAdjustPill("Errores", onAdjustErrors)
                    CoachAdjustPill("HR", onAdjustHomeRuns)
                }
            }
        }
    }
}

@Composable
private fun ScoreBoxCell(
    label: String,
    valueText: String,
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
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = valueText,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
            .padding(vertical = 2.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = Color(0xFFBBE2FA),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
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

@Composable
private fun DigitCell(
    value: Int,
    widthDp: Int,
    isAccent: Boolean = false
) {
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(18.dp)
            .background(Color.White, RoundedCornerShape(3.dp))
            .border(0.5.dp, BoardBorderColor, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$value",
            color = if (isAccent) ActiveGreen else if (value > 0) DarkNavyHeader else Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun CoachAdjustPill(
    label: String,
    onDelta: ((Int) -> Unit)?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, color = DarkNavyHeader, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = " - ",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .background(DarkNavyHeader, RoundedCornerShape(4.dp))
                    .clickable { onDelta?.invoke(-1) }
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
            Text(
                text = " + ",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .background(Color(0xFF1565C0), RoundedCornerShape(4.dp))
                    .clickable { onDelta?.invoke(1) }
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}