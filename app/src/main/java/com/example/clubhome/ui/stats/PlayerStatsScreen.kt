package com.example.clubhome.ui.stats

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.clubhome.data.model.Match
import com.example.clubhome.data.remote.SupabaseClientManager
import com.example.clubhome.ui.game.LineupDataPayload
import com.example.clubhome.ui.game.PlayerLineup
import com.example.clubhome.ui.matches.DarkNavy
import com.example.clubhome.ui.matches.LightCardBg
import com.example.clubhome.ui.matches.SkyBlueBackground
import com.example.clubhome.ui.teams.TeamsViewModel
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import java.util.Locale

val CardBorderColor = Color(0xFFBBE0FC)

data class PlayerStatsSummary(
    val playerName: String,
    val teamName: String,
    val gamesPlayed: Int,
    val plateAppearances: Int,
    val atBats: Int,
    val hits: Int,
    val singles: Int,
    val doubles: Int,
    val triples: Int,
    val homeRuns: Int,
    val runs: Int,
    val rbi: Int,
    val walks: Int,
    val strikeouts: Int,
    val putouts: Int,
    val errors: Int
) {
    val avg: Double
        get() = if (atBats > 0) hits.toDouble() / atBats else 0.0

    val obp: Double
        get() = if (atBats + walks > 0) (hits + walks).toDouble() / (atBats + walks) else 0.0

    val slg: Double
        get() {
            if (atBats == 0) return 0.0
            val totalBases = (singles * 1) + (doubles * 2) + (triples * 3) + (homeRuns * 4)
            return totalBases.toDouble() / atBats
        }

    val ops: Double
        get() = obp + slg

    val fpct: Double
        get() = if (putouts + errors > 0) putouts.toDouble() / (putouts + errors) else 1.0

    fun formatDecimal(value: Double): String {
        return if (value >= 1.0) {
            String.format(Locale.US, "%.3f", value)
        } else {
            String.format(Locale.US, ".%03d", (value * 1000).toInt())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerStatsScreen(
    onBackClick: () -> Unit,
    teamsViewModel: TeamsViewModel = viewModel()
) {
    var matchesList by remember { mutableStateOf<List<Match>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showSiglasHelpDialog by remember { mutableStateOf(false) }

    val teamsList by teamsViewModel.teams.collectAsState()

    var selectedTeamFilter by remember { mutableStateOf("Todos los Equipos") }
    var expandedTeamDropdown by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableStateOf(0) } // 0: Bateo, 1: Defensiva

    LaunchedEffect(Unit) {
        teamsViewModel.loadTeams("LIGA")
        withContext(Dispatchers.IO) {
            try {
                val currentUserId = SupabaseClientManager.client.auth.currentUserOrNull()?.id
                val allMatches = SupabaseClientManager.client.postgrest["matches"]
                    .select {
                        filter {
                            eq("status", "FINISHED")
                            eq("mode", "LIGA")
                        }
                    }
                    .decodeList<Match>()

                matchesList = if (currentUserId != null) {
                    val filtered = allMatches.filter { it.userId == currentUserId }
                    if (filtered.isNotEmpty()) filtered else allMatches
                } else {
                    allMatches
                }
            } catch (e: Exception) {
                Log.e("PlayerStatsScreen", "Error al cargar partidos de Liga para estadísticas", e)
            } finally {
                isLoading = false
            }
        }
    }

    val availableTeamNames = remember(teamsList) {
        teamsList.map { it.name }.filter { it.isNotBlank() }.distinct().sorted()
    }

    LaunchedEffect(availableTeamNames) {
        if (selectedTeamFilter == "Todos los Equipos" && availableTeamNames.isNotEmpty()) {
            selectedTeamFilter = availableTeamNames.first()
        }
    }

    // Calcular las estadísticas agregadas EXCLUSIVAS de Liga
    val playerStatsList = remember(matchesList, selectedTeamFilter) {
        val statsMap = mutableMapOf<String, PlayerStatsAccumulator>()

        val ligaMatches = matchesList.filter { match ->
            match.mode.equals("LIGA", ignoreCase = true)
        }

        ligaMatches.forEach { match ->
            match.lineupData?.let { jsonElement ->
                try {
                    val payload = Json.decodeFromJsonElement<LineupDataPayload>(jsonElement)
                    val team1Name = match.homeTeam ?: "Local"
                    val team2Name = match.awayTeam ?: "Visitante"

                    processLineupForStats(payload.team1Lineup, team1Name, statsMap)
                    processLineupForStats(payload.team2Lineup, team2Name, statsMap)
                } catch (e: Exception) {
                    try {
                        val list = Json.decodeFromString<List<PlayerLineup>>(jsonElement.toString())
                        processLineupForStats(list, match.homeTeam ?: "Equipo", statsMap)
                    } catch (e2: Exception) {
                        Log.e("PlayerStatsScreen", "Error al procesar lineupData", e2)
                    }
                }
            }
        }

        val allSummaries = statsMap.values.map { it.toSummary() }
        if (selectedTeamFilter.isNotBlank() && selectedTeamFilter != "Todos los Equipos") {
            allSummaries.filter { it.teamName.equals(selectedTeamFilter, ignoreCase = true) }.sortedByDescending { it.avg }
        } else {
            allSummaries.sortedByDescending { it.avg }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Analytics, contentDescription = null, tint = DarkNavy)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Estadísticas de Liga", color = DarkNavy, fontWeight = FontWeight.Black, fontSize = 21.sp)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showSiglasHelpDialog = true }) {
                                Icon(Icons.Default.HelpOutline, contentDescription = "Glosario de Siglas", tint = DarkNavy)
                            }
                            IconButton(onClick = { showGuideDialog = true }) {
                                Icon(Icons.Default.Info, contentDescription = "Guía de Fórmulas", tint = DarkNavy)
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = DarkNavy)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SkyBlueBackground)
            )
        },
        containerColor = SkyBlueBackground
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = DarkNavy)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Desplegable de Selección de Equipo de Liga
                ExposedDropdownMenuBox(
                    expanded = expandedTeamDropdown,
                    onExpandedChange = { expandedTeamDropdown = !expandedTeamDropdown },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedTeamFilter,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Equipo de Liga", color = DarkNavy, fontWeight = FontWeight.Bold) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTeamDropdown) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DarkNavy,
                            unfocusedTextColor = DarkNavy,
                            focusedBorderColor = DarkNavy,
                            unfocusedBorderColor = Color(0xFF90CAF9),
                            focusedContainerColor = LightCardBg,
                            unfocusedContainerColor = LightCardBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expandedTeamDropdown,
                        onDismissRequest = { expandedTeamDropdown = false },
                        modifier = Modifier.background(LightCardBg)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Todos los Equipos", color = DarkNavy, fontWeight = FontWeight.Bold) },
                            onClick = {
                                selectedTeamFilter = "Todos los Equipos"
                                expandedTeamDropdown = false
                            }
                        )
                        availableTeamNames.forEach { teamName ->
                            DropdownMenuItem(
                                text = { Text(teamName, color = DarkNavy, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    selectedTeamFilter = teamName
                                    expandedTeamDropdown = false
                                }
                            )
                        }
                    }
                }

                // Pestañas (Bateo / Defensiva)
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = LightCardBg,
                    contentColor = DarkNavy,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Bateo (Ofensiva)", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Defensiva", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                }

                if (playerStatsList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedTeamFilter != "Todos los Equipos")
                                "No hay estadísticas de liga registradas para el equipo \"$selectedTeamFilter\"."
                            else
                                "No hay partidos de Liga terminados con datos de jugadores registrados.",
                            color = Color(0xFF334E68),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardBorderColor)
                    ) {
                        val horizontalScrollState = rememberScrollState()

                        Column {
                            // Cabecera de la Tabla
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFDCEEFB))
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("JUGADOR", color = DarkNavy, modifier = Modifier.width(130.dp).padding(start = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("EQUIPO", color = DarkNavy, modifier = Modifier.width(100.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)

                                Row(modifier = Modifier.horizontalScroll(horizontalScrollState)) {
                                    if (selectedTab == 0) {
                                        HeaderCell("JJ", 40)
                                        HeaderCell("AB", 40)
                                        HeaderCell("H", 40)
                                        HeaderCell("1B", 40)
                                        HeaderCell("2B", 40)
                                        HeaderCell("3B", 40)
                                        HeaderCell("HR", 40)
                                        HeaderCell("R", 40)
                                        HeaderCell("RBI", 40)
                                        HeaderCell("BB", 40)
                                        HeaderCell("K", 40)
                                        HeaderCell("AVG", 55, isHighlight = true)
                                        HeaderCell("OBP", 55, isHighlight = true)
                                        HeaderCell("SLG", 55, isHighlight = true)
                                        HeaderCell("OPS", 60, isHighlight = true)
                                    } else {
                                        HeaderCell("JJ", 40)
                                        HeaderCell("PO", 50)
                                        HeaderCell("E", 50)
                                        HeaderCell("FPCT", 65, isHighlight = true)
                                    }
                                }
                            }
                            HorizontalDivider(color = CardBorderColor)

                            // Filas de los Jugadores
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(playerStatsList) { summary ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = summary.playerName,
                                            color = DarkNavy,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(130.dp).padding(start = 8.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Text(
                                            text = summary.teamName,
                                            color = Color(0xFF334E68),
                                            fontSize = 12.sp,
                                            modifier = Modifier.width(100.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(modifier = Modifier.horizontalScroll(horizontalScrollState)) {
                                            if (selectedTab == 0) {
                                                DataCell("${summary.gamesPlayed}", 40)
                                                DataCell("${summary.atBats}", 40)
                                                DataCell("${summary.hits}", 40, fontWeight = FontWeight.Bold)
                                                DataCell("${summary.singles}", 40)
                                                DataCell("${summary.doubles}", 40)
                                                DataCell("${summary.triples}", 40)
                                                DataCell("${summary.homeRuns}", 40, color = Color(0xFFE53935))
                                                DataCell("${summary.runs}", 40, color = Color(0xFF2E7D32))
                                                DataCell("${summary.rbi}", 40)
                                                DataCell("${summary.walks}", 40)
                                                DataCell("${summary.strikeouts}", 40)
                                                DataCell(summary.formatDecimal(summary.avg), 55, isHighlight = true)
                                                DataCell(summary.formatDecimal(summary.obp), 55, isHighlight = true)
                                                DataCell(summary.formatDecimal(summary.slg), 55, isHighlight = true)
                                                DataCell(summary.formatDecimal(summary.ops), 60, isHighlight = true, color = Color(0xFF1565C0))
                                            } else {
                                                DataCell("${summary.gamesPlayed}", 40)
                                                DataCell("${summary.putouts}", 50)
                                                DataCell("${summary.errors}", 50, color = if (summary.errors > 0) Color(0xFFD32F2F) else DarkNavy)
                                                DataCell(summary.formatDecimal(summary.fpct), 65, isHighlight = true, color = Color(0xFF2E7D32))
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = Color(0xFFE8F3FC))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Diálogo Guía Educativa de Fórmulas y Evaluación para Sultanes
    if (showGuideDialog) {
        Dialog(onDismissRequest = { showGuideDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = LightCardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CardBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Guía de Estadísticas Sultanes",
                            color = DarkNavy,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )

                        IconButton(onClick = { showGuideDialog = false }) {
                            Icon(Icons.Default.Info, contentDescription = "Cerrar", tint = DarkNavy)
                        }
                    }

                    HorizontalDivider(color = CardBorderColor, modifier = Modifier.padding(vertical = 8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            FormulaExplanationCard(
                                title = "1. Porcentaje de Bateo (AVG)",
                                formula = "AVG = Hits / AB",
                                description = "Mide qué proporción de los turnos oficiales al bate termina en hit. Ejemplo: 4 hits en 12 turnos = .333"
                            )
                        }

                        item {
                            FormulaExplanationCard(
                                title = "2. Porcentaje de Embasado (OBP)",
                                formula = "OBP = (H + BB) / (AB + BB)",
                                description = "Mide con qué frecuencia el bateador llega a base por hit o base por bolas. Muy importante para evaluar la disciplina al bate."
                            )
                        }

                        item {
                            FormulaExplanationCard(
                                title = "3. Slugging (SLG)",
                                formula = "SLG = Bases Totales / AB",
                                description = "Mide la potencia del bateador asignando más valor a los extrabases (1B=1, 2B=2, 3B=3, HR=4)."
                            )
                        }

                        item {
                            FormulaExplanationCard(
                                title = "4. OPS (Capacidad Ofensiva)",
                                formula = "OPS = OBP + SLG",
                                description = "Suma el embasado y la fuerza para dar una métrica completa del rendimiento del jugador."
                            )
                        }

                        item {
                            FormulaExplanationCard(
                                title = "5. Porcentaje de Fildeo (FPCT)",
                                formula = "FPCT = PO / (PO + E)",
                                description = "Mide la efectividad defensiva al resolver jugadas sin cometer errores."
                            )
                        }
                    }

                    Button(
                        onClick = { showGuideDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                    ) {
                        Text("Entendido", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Diálogo Glosario de Siglas
    if (showSiglasHelpDialog) {
        AlertDialog(
            onDismissRequest = { showSiglasHelpDialog = false },
            confirmButton = {
                TextButton(onClick = { showSiglasHelpDialog = false }) {
                    Text("Entendido", color = DarkNavy, fontWeight = FontWeight.Bold)
                }
            },
            title = { Text("Glosario de Siglas", color = DarkNavy, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item { SiglaHelpRow("JJ / G", "Juegos Jugados") }
                    item { SiglaHelpRow("PA", "Apariciones al Plato") }
                    item { SiglaHelpRow("AB", "Turnos Oficiales al Bate") }
                    item { SiglaHelpRow("H", "Hits Totales Conectados") }
                    item { SiglaHelpRow("1B", "Sencillos (Hits de 1 base)") }
                    item { SiglaHelpRow("2B", "Dobles (Hits de 2 bases)") }
                    item { SiglaHelpRow("3B", "Triples (Hits de 3 bases)") }
                    item { SiglaHelpRow("HR", "Cuadrangulares (Home Runs)") }
                    item { SiglaHelpRow("R", "Carreras Anotadas") }
                    item { SiglaHelpRow("RBI", "Carreras Producidas / Impulsadas") }
                    item { SiglaHelpRow("BB", "Bases por Bolas Recibidas") }
                    item { SiglaHelpRow("K", "Ponches Recibidos") }
                    item { SiglaHelpRow("AVG", "Porcentaje de Bateo (H / AB)") }
                    item { SiglaHelpRow("OBP", "Porcentaje de Embasado") }
                    item { SiglaHelpRow("SLG", "Slugging / Potencia de Bateo") }
                    item { SiglaHelpRow("OPS", "Capacidad Ofensiva Total (OBP + SLG)") }
                    item { SiglaHelpRow("PO", "Outs Realizados en Fildeo") }
                    item { SiglaHelpRow("E", "Errores Defensivos Cometidos") }
                    item { SiglaHelpRow("FPCT", "Porcentaje de Fildeo Defensivo") }
                }
            },
            containerColor = LightCardBg
        )
    }
}

@Composable
private fun SiglaHelpRow(sigla: String, descripcion: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = sigla,
            color = Color(0xFF1565C0),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.width(60.dp)
        )
        Text(
            text = descripcion,
            color = DarkNavy,
            fontSize = 13.sp
        )
    }
}

// -----------------------------------------------------------------------------
// Funciones de Cálculo y Acumulación
// -----------------------------------------------------------------------------

private class PlayerStatsAccumulator(
    val playerName: String,
    val teamName: String
) {
    var gamesPlayed = 0
    var plateAppearances = 0
    var atBats = 0
    var hits = 0
    var singles = 0
    var doubles = 0
    var triples = 0
    var homeRuns = 0
    var runs = 0
    var rbi = 0
    var walks = 0
    var strikeouts = 0
    var putouts = 0
    var errors = 0

    fun toSummary() = PlayerStatsSummary(
        playerName = playerName,
        teamName = teamName,
        gamesPlayed = gamesPlayed,
        plateAppearances = plateAppearances,
        atBats = atBats,
        hits = hits,
        singles = singles,
        doubles = doubles,
        triples = triples,
        homeRuns = homeRuns,
        runs = runs,
        rbi = rbi,
        walks = walks,
        strikeouts = strikeouts,
        putouts = putouts,
        errors = errors
    )
}

private fun processLineupForStats(
    lineup: List<PlayerLineup>,
    teamName: String,
    statsMap: MutableMap<String, PlayerStatsAccumulator>
) {
    lineup.forEach { player ->
        if (player.name.isNotBlank() && player.name != "Seleccionar") {
            val key = "${player.name}_$teamName"
            val accum = statsMap.getOrPut(key) { PlayerStatsAccumulator(player.name, teamName) }

            accum.gamesPlayed++

            player.innings.forEach { state ->
                val type = state.playType
                if (type != null || state.isRun || state.outNumber > 0 || state.firstBase || state.secondBase || state.thirdBase) {
                    accum.plateAppearances++

                    when (type) {
                        "H1" -> {
                            accum.hits++
                            accum.singles++
                            accum.atBats++
                        }
                        "H2" -> {
                            accum.hits++
                            accum.doubles++
                            accum.atBats++
                        }
                        "H3" -> {
                            accum.hits++
                            accum.triples++
                            accum.atBats++
                        }
                        "HR" -> {
                            accum.hits++
                            accum.homeRuns++
                            accum.rbi++
                            accum.atBats++
                        }
                        "BB" -> {
                            accum.walks++
                        }
                        "K" -> {
                            accum.strikeouts++
                            accum.atBats++
                        }
                        "2P" -> {
                            accum.atBats++
                            accum.putouts++
                        }
                        "BG" -> {
                            accum.atBats++
                        }
                        else -> {
                            if (state.outNumber > 0) {
                                accum.atBats++
                                accum.putouts++
                            } else if (state.firstBase || state.secondBase || state.thirdBase) {
                                accum.atBats++
                            }
                        }
                    }

                    if (state.isClosedRun) {
                        accum.runs++
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Componentes Auxiliares
// -----------------------------------------------------------------------------

@Composable
private fun HeaderCell(title: String, widthDp: Int, isHighlight: Boolean = false) {
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .background(if (isHighlight) Color(0xFFBBE2FA) else Color.Transparent)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = DarkNavy,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DataCell(
    value: String,
    widthDp: Int,
    isHighlight: Boolean = false,
    color: Color = DarkNavy,
    fontWeight: FontWeight = FontWeight.Normal
) {
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .background(if (isHighlight) Color(0xFFF0F7FF) else Color.Transparent)
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            color = color,
            fontSize = 12.sp,
            fontWeight = fontWeight,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FormulaExplanationCard(
    title: String,
    formula: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CardBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = title, color = DarkNavy, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                text = formula,
                color = Color(0xFF1565C0),
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                fontStyle = FontStyle.Italic
            )
            Text(text = description, color = Color(0xFF334E68), fontSize = 12.sp)
        }
    }
}