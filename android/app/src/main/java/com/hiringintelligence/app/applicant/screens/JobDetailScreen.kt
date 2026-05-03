package com.hiringintelligence.app.applicant.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.applicant.viewmodels.JobApplyViewModel
import com.hiringintelligence.app.shared.components.ErrorScreen
import com.hiringintelligence.app.shared.components.LoadingScreen
import com.hiringintelligence.app.shared.components.SkillChip
import com.hiringintelligence.app.shared.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JobDetailScreen(
    jobId: String,
    onBack: () -> Unit,
    onNavigateToResume: () -> Unit,
    viewModel: JobApplyViewModel = hiltViewModel()
) {
    val jobState by viewModel.jobState.collectAsState()
    val applicationState by viewModel.applicationState.collectAsState()
    val applyActionState by viewModel.applyActionState.collectAsState()
    
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(jobId) {
        viewModel.loadData(jobId)
    }
    
    LaunchedEffect(applyActionState) {
        if (applyActionState is UiState.Success) {
            val msg = (applyActionState as UiState.Success).data
            snackbarHostState.showSnackbar(msg)
            viewModel.resetApplyState()
        } else if (applyActionState is UiState.Error) {
            val err = (applyActionState as UiState.Error).message
            if (err.contains("400") || err.contains("resume")) {
                val actionResult = snackbarHostState.showSnackbar(
                    message = "You need to upload a resume first.",
                    actionLabel = "Upload"
                )
                if (actionResult == SnackbarResult.ActionPerformed) {
                    onNavigateToResume()
                }
            } else {
                snackbarHostState.showSnackbar(err)
            }
            viewModel.resetApplyState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Job Details") },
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
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = jobState) {
                is UiState.Loading -> LoadingScreen(modifier = Modifier.weight(1f))
                is UiState.Error -> ErrorScreen(state.message, modifier = Modifier.weight(1f))
                is UiState.Success -> {
                    val job = state.data
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        item {
                            Text(job.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                                Column {
                                    Text("Min Experience", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${job.minExperience} years", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                }
                                Column {
                                    Text("Required Degree", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(job.requiredDegree, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            
                            Divider(modifier = Modifier.padding(vertical = 16.dp))
                            
                            Text("Description", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(job.description, style = MaterialTheme.typography.bodyMedium)
                            
                            Divider(modifier = Modifier.padding(vertical = 16.dp))
                            
                            Text("Required Skills", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                job.requiredSkills.forEach { skill ->
                                    SkillChip(skill)
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }
                else -> {}
            }
            
            // Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (applicationState is UiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else if (applicationState is UiState.Success) {
                        val application = (applicationState as UiState.Success).data
                        if (application != null) {
                            // Already applied
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("You have applied for this job", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                StatusBadge(status = application.status, large = true)
                            }
                        } else {
                            // Can apply
                            Button(
                                onClick = { viewModel.applyToJob(jobId) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = applyActionState !is UiState.Loading
                            ) {
                                if (applyActionState is UiState.Loading) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text("Apply Now")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
