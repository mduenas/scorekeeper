package com.markduenas.scorekeeper.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.markduenas.scorekeeper.data.models.ScoringMode
import com.markduenas.scorekeeper.data.models.Template
import com.markduenas.scorekeeper.data.models.toWinCondition
import com.markduenas.scorekeeper.data.repository.ScorekeeperRepository
import org.koin.compose.koinInject

private val IncrementsCsvSaver = Saver<List<Double>, String>(
    save = { encodeIncrementsCsv(it) },
    restore = { decodeIncrementsCsv(it) }
)

@OptIn(ExperimentalMaterial3Api::class)
class NewTemplateScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repository: ScorekeeperRepository = koinInject()

        var name by rememberSaveable { mutableStateOf("") }
        var playerCountStr by rememberSaveable { mutableStateOf("2") }
        var scoringModeName by rememberSaveable { mutableStateOf(ScoringMode.HIGHEST_WINS.name) }
        var buttonInput by rememberSaveable { mutableStateOf("") }
        var customIncrements by rememberSaveable(stateSaver = IncrementsCsvSaver) {
            mutableStateOf(emptyList<Double>())
        }
        var saving by rememberSaveable { mutableStateOf(false) }

        val scoringMode = ScoringMode.entries.firstOrNull { it.name == scoringModeName }
            ?: ScoringMode.HIGHEST_WINS
        val parsedPlayerCount = parsePlayerCount(playerCountStr)
        val isPlayerCountInvalid = parsedPlayerCount == null
        val isFormValid = isTemplateFormValid(name, playerCountStr)
        val incrementError = validateIncrementInput(buttonInput, customIncrements)
        val canAddIncrement = buttonInput.isNotBlank() && incrementError == null

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("New Template") },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 16.dp,
                    bottom = 100.dp, start = 16.dp, end = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Template name") },
                        placeholder = { Text("e.g. Scrabble") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = playerCountStr,
                        onValueChange = { newValue ->
                            if (isValidPlayerCountInput(newValue)) {
                                playerCountStr = newValue
                            }
                        },
                        label = { Text("Default Player Count (1-100)") },
                        isError = isPlayerCountInvalid,
                        supportingText = if (isPlayerCountInvalid) {
                            { Text("Enter a whole number from $MIN_PLAYER_COUNT to $MAX_PLAYER_COUNT") }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    Text("Win Condition", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Column {
                        listOf(
                            ScoringMode.HIGHEST_WINS to "Highest score wins",
                            ScoringMode.LOWEST_WINS to "Lowest score wins",
                            ScoringMode.NO_WINNER to "No winner tracking"
                        ).forEach { (mode, label) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = scoringMode == mode,
                                    onClick = { scoringModeName = mode.name }
                                )
                                Text(label)
                            }
                        }
                    }
                }

                item {
                    Text("Quick Scoring Buttons (1-10 buttons)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Configure values for quick scoring (e.g. 5 will create -5 and +5 buttons). If none are added, standard +1 / -1 buttons will be used.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = buttonInput,
                            onValueChange = { buttonInput = it },
                            label = { Text("Button value") },
                            placeholder = { Text("e.g. 5") },
                            isError = incrementError != null,
                            supportingText = incrementError?.let { error ->
                                { Text(incrementErrorMessage(error)) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                when (val result = addIncrement(customIncrements, buttonInput)) {
                                    is AddIncrementResult.Added -> {
                                        customIncrements = result.increments
                                        buttonInput = ""
                                    }
                                    is AddIncrementResult.Rejected -> Unit
                                }
                            },
                            enabled = canAddIncrement
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Button")
                        }
                    }
                }

                if (customIncrements.isNotEmpty()) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            customIncrements.forEach { valDouble ->
                                val formattedValue = if (valDouble == valDouble.toLong().toDouble()) valDouble.toLong().toString() else valDouble.toString()
                                InputChip(
                                    selected = false,
                                    onClick = { },
                                    label = { Text("±$formattedValue") },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { customIncrements = customIncrements - valDouble },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove button",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (saving) return@Button
                            val count = parsedPlayerCount ?: return@Button
                            saving = true
                            val sortedIncrements = customIncrements.sorted()
                            val template = Template(
                                id = generateId(),
                                name = name.trim(),
                                category = "My Templates",
                                defaultParticipantCount = count,
                                scoringMode = scoringMode,
                                defaultIncrement = selectDefaultIncrement(sortedIncrements),
                                customIncrements = sortedIncrements,
                                winCondition = scoringMode.toWinCondition(),
                                isUserCreated = true
                            )
                            repository.saveUserTemplate(template)
                            navigator.pop()
                        },
                        enabled = isFormValid && !saving,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("Save Template", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
