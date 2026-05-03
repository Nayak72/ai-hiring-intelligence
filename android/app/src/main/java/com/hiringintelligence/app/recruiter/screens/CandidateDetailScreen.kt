package com.hiringintelligence.app.recruiter.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.CandidateDetail
import com.hiringintelligence.app.recruiter.viewmodels.CandidateDetailViewModel
import com.hiringintelligence.app.shared.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CandidateDetailScreen(
    applicationId: String,
    jobId: String,
    onBack: () -> Unit,
    viewModel: CandidateDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val actionState by viewModel.actionState.collectAsState()
    
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(applicationId) {
        viewModel.loadCandidate(jobId, applicationId)
    }
    
    LaunchedEffect(actionState) {
        if (actionState is UiState.Success) {
            val msg = (actionState as UiState.Success).data
            snackbarHostState.showSnackbar(msg)
            viewModel.resetActionState()
        } else if (actionState is UiState.Error) {
            val err = (actionState as UiState.Error).message
            snackbarHostState.showSnackbar(err)
            viewModel.resetActionState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    if (uiState is UiState.Success) {
                        val name = (uiState as UiState.Success).data.candidateName
                        Column {
                            Text(name)
                            StatusBadge(status = (uiState as UiState.Success).data.status)
                        }
                    } else {
                        Text("Candidate")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingScreen()
                is UiState.Error -> ErrorScreen(state.message)
                is UiState.Success -> {
                    val candidate = state.data
                    
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            // Scores Section
                            if (candidate.finalScore != null) {
                                item {
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        ScoreGauge(score = candidate.finalScore, size = 120)
                                    }
                                    Spacer(modifier = Modifier.height(24.dp))
                                    
                                    ScoreBar("Skill Fit", candidate.skillFitScore ?: 0f)
                                    ScoreBar("Experience", candidate.experienceScore ?: 0f)
                                    ScoreBar("Education", candidate.educationScore ?: 0f)
                                    
                                    Divider(modifier = Modifier.padding(vertical = 16.dp))
                                    
                                    // AI Evaluation
                                    Text("AI Evaluation", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text("Why this score?", fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(candidate.explanationText ?: "No explanation available", style = MaterialTheme.typography.bodyMedium)
                                            
                                            Spacer(modifier = Modifier.height(16.dp))
                                            
                                            Text("Skill Gaps", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(candidate.skillGapText ?: "None identified", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    
                                    Divider(modifier = Modifier.padding(vertical = 16.dp))
                                }
                            } else {
                                item {
                                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                        Text("This candidate has not been screened yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Divider(modifier = Modifier.padding(vertical = 16.dp))
                                }
                            }
                            
                            // Skills
                            item {
                                Text("Skills", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(candidate.skills) { skill ->
                                        SkillChip(skill)
                                    }
                                }
                                Divider(modifier = Modifier.padding(vertical = 16.dp))
                            }
                            
                            // Experience
                            item {
                                Text("Experience (${candidate.totalExperienceYears} yrs)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            
                            items(candidate.experiences) { exp ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(exp.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("${exp.company} • ${exp.startDate} to ${exp.endDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(exp.responsibilities, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            
                            item { Divider(modifier = Modifier.padding(vertical = 16.dp)) }
                            
                            // Education
                            item {
                                Text("Education", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            
                            items(candidate.education) { edu ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(edu.degree, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("${edu.institute} • ${edu.startYear} - ${edu.endYear}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        
                        // Action Buttons
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp,
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.updateStatus(jobId, applicationId, "rejected") },
                                    modifier = Modifier.weight(1f),
                                    enabled = candidate.status != "rejected" && actionState !is UiState.Loading,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Reject")
                                }
                                
                                Button(
                                    onClick = { viewModel.updateStatus(jobId, applicationId, "shortlisted") },
                                    modifier = Modifier.weight(1f),
                                    enabled = candidate.status != "shortlisted" && actionState !is UiState.Loading,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                                ) {
                                    Text("Shortlist")
                                }
                            }
                        }
                    }
                }
                else -> {}
            }
        }
    }
}
