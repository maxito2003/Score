package com.example.clubhome.ui.teams

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.clubhome.data.model.Team
import com.example.clubhome.ui.auth.BaseballRed

val SkyBlueBg = Color(0xFFCBE3F7)
val DarkNavyText = Color(0xFF0A1931)
val LightTeamCardBg = Color(0xFFE8F3FC)

val TEAM_CATEGORIES = listOf("Sin Categoría", "Mixta", "11-12")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamsScreen(
    modeTitle: String,
    onNavigateHome: () -> Unit,
    onNavigateMatch: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: TeamsViewModel = viewModel()
) {
    val teamsList by viewModel.teams.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var isAddingNewTeam by remember { mutableStateOf(false) }
    var teamToEdit by remember { mutableStateOf<Team?>(null) }
    var teamToDelete by remember { mutableStateOf<Team?>(null) }

    var selectedCategory by remember { mutableStateOf("Sin Categoría") }

    // Cargar equipos filtrados por el modo actual (LIGA o PERSONAL)
    LaunchedEffect(modeTitle) {
        viewModel.loadTeams(groupId = modeTitle)
    }

    val filteredTeams = remember(teamsList, selectedCategory) {
        teamsList.filter { team ->
            team.category.equals(selectedCategory, ignoreCase = true)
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
                        Text(
                            text = when {
                                isAddingNewTeam -> "Nuevo Equipo"
                                teamToEdit != null -> "Editar Equipo"
                                else -> "Equipos"
                            },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkNavyText
                        )
                        Box(
                            modifier = Modifier
                                .background(BaseballRed, shape = RoundedCornerShape(4.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = modeTitle.uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateMatch) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Regresar al partido",
                            tint = DarkNavyText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SkyBlueBg)
            )
        },
        floatingActionButton = {
            if (!isAddingNewTeam && teamToEdit == null) {
                FloatingActionButton(
                    onClick = { isAddingNewTeam = true },
                    containerColor = Color(0xFFBBE2FA),
                    contentColor = DarkNavyText
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar Equipo")
                }
            }
        },
        containerColor = SkyBlueBg
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White
                )
            }

            when {
                isAddingNewTeam -> {
                    TeamForm(
                        teamToEdit = null,
                        onSave = { name, coach, category, imageUri ->
                            if (name.isNotBlank()) {
                                val newTeam = Team(
                                    name = name,
                                    coach = coach,
                                    category = category,
                                    logoUrl = imageUri?.toString(),
                                    groupId = modeTitle
                                )
                                viewModel.addTeam(newTeam, groupId = modeTitle)
                            }
                            isAddingNewTeam = false
                        },
                        onCancel = { isAddingNewTeam = false }
                    )
                }
                teamToEdit != null -> {
                    TeamForm(
                        teamToEdit = teamToEdit,
                        onSave = { name, coach, category, imageUri ->
                            teamToEdit?.let { current ->
                                val updatedTeam = current.copy(
                                    name = name,
                                    coach = coach,
                                    category = category,
                                    logoUrl = imageUri?.toString(),
                                    groupId = modeTitle
                                )
                                viewModel.addTeam(updatedTeam, groupId = modeTitle)
                            }
                            teamToEdit = null
                        },
                        onCancel = { teamToEdit = null }
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. FILTRO DE CATEGORÍAS (Primero antes que el nombre del equipo)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TEAM_CATEGORIES.forEach { category ->
                                val isSelected = selectedCategory.equals(category, ignoreCase = true)
                                Button(
                                    onClick = { selectedCategory = category },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) Color(0xFF1565C0) else LightTeamCardBg,
                                        contentColor = if (isSelected) Color.White else DarkNavyText
                                    ),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = category,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (filteredTeams.isEmpty() && !isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No hay equipos en la categoría \"$selectedCategory\".\nToca el botón + para agregar uno.",
                                    color = Color.Gray,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                items(filteredTeams, key = { it.id ?: it.hashCode().toString() }) { team ->
                                    TeamCardItem(
                                        team = team,
                                        onEdit = { teamToEdit = team },
                                        onDelete = { teamToDelete = team }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (teamToDelete != null) {
        AlertDialog(
            onDismissRequest = { teamToDelete = null },
            title = { Text("Eliminar Equipo", color = DarkNavyText) },
            text = {
                Text(
                    "¿Estás seguro de que deseas eliminar el equipo \"${teamToDelete?.name}\"?",
                    color = Color(0xFF334E68)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        teamToDelete?.id?.let { id ->
                            viewModel.deleteTeam(id, groupId = modeTitle)
                        }
                        teamToDelete = null
                    }
                ) {
                    Text("Eliminar", color = BaseballRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { teamToDelete = null }) {
                    Text("Cancelar", color = DarkNavyText)
                }
            },
            containerColor = LightTeamCardBg
        )
    }
}

@Composable
fun TeamCardItem(
    team: Team,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFBBE0FC), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = LightTeamCardBg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!team.logoUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = team.logoUrl,
                    contentDescription = "Logo o banner del equipo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(Color(0xFFBBE2FA)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = DarkNavyText,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = team.name ?: "",
                            color = DarkNavyText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF1565C0), shape = RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = team.category.ifBlank { "Sin Categoría" },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!team.coach.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Coach: ${team.coach}",
                            color = Color(0xFF334E68),
                            fontSize = 15.sp
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = DarkNavyText
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            tint = BaseballRed
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamForm(
    teamToEdit: Team?,
    onSave: (name: String, coach: String, category: String, imageUri: Uri?) -> Unit,
    onCancel: () -> Unit
) {
    var teamName by remember { mutableStateOf(teamToEdit?.name ?: "") }
    var coachName by remember { mutableStateOf(teamToEdit?.coach ?: "") }
    var selectedCategory by remember { mutableStateOf(teamToEdit?.category ?: "Sin Categoría") }
    var expandedCategoryDropdown by remember { mutableStateOf(false) }

    var selectedImageUri by remember {
        mutableStateOf<Uri?>(teamToEdit?.logoUrl?.let { Uri.parse(it) })
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(Color(0xFF00051C))
                .border(2.dp, Color(0xFF1565C0), CircleShape)
                .clickable { imagePickerLauncher.launch("image/*") },
            contentAlignment = Alignment.Center
        ) {
            if (selectedImageUri != null) {
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Logo seleccionado",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Cargar foto",
                        tint = Color.Gray
                    )
                    Text("Foto", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }

        OutlinedTextField(
            value = teamName,
            onValueChange = { teamName = it },
            label = { Text("Nombre del Equipo", color = Color(0xFF334E68)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DarkNavyText,
                unfocusedBorderColor = Color(0xFF90CAF9),
                focusedTextColor = DarkNavyText,
                unfocusedTextColor = DarkNavyText,
                focusedContainerColor = LightTeamCardBg,
                unfocusedContainerColor = LightTeamCardBg
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Selector de Categoría en el formulario
        ExposedDropdownMenuBox(
            expanded = expandedCategoryDropdown,
            onExpandedChange = { expandedCategoryDropdown = !expandedCategoryDropdown },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedCategory,
                onValueChange = {},
                readOnly = true,
                label = { Text("Categoría", color = Color(0xFF334E68)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategoryDropdown) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DarkNavyText,
                    unfocusedBorderColor = Color(0xFF90CAF9),
                    focusedTextColor = DarkNavyText,
                    unfocusedTextColor = DarkNavyText,
                    focusedContainerColor = LightTeamCardBg,
                    unfocusedContainerColor = LightTeamCardBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
            )

            ExposedDropdownMenu(
                expanded = expandedCategoryDropdown,
                onDismissRequest = { expandedCategoryDropdown = false },
                modifier = Modifier.background(LightTeamCardBg)
            ) {
                TEAM_CATEGORIES.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(cat, color = DarkNavyText, fontWeight = FontWeight.SemiBold) },
                        onClick = {
                            selectedCategory = cat
                            expandedCategoryDropdown = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = coachName,
            onValueChange = { coachName = it },
            label = { Text("Coach", color = Color(0xFF334E68)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DarkNavyText,
                unfocusedBorderColor = Color(0xFF90CAF9),
                focusedTextColor = DarkNavyText,
                unfocusedTextColor = DarkNavyText,
                focusedContainerColor = LightTeamCardBg,
                unfocusedContainerColor = LightTeamCardBg
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onCancel,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancelar")
            }

            Button(
                onClick = { onSave(teamName, coachName, selectedCategory, selectedImageUri) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (teamToEdit != null) "Guardar" else "Registrar", color = Color.White)
            }
        }
    }
}
