package com.hiringintelligence.app.recruiter.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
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
import com.hiringintelligence.app.recruiter.viewmodels.JobDetailViewModel
import com.hiringintelligence.app.shared.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobDetailScreen(
    jobId: String,
    onBack: () -> Unit,
    onEditJob: () -> Unit,
    onCandidateClick: (String) -> Unit,
    viewModel: JobDetailViewModel = hiltViewModel()
) {
    val jobState by viewModel.jobState.collectAsState()
    val candidatesState by viewModel.candidatesState.collectAsState()
    val screeningState by viewModel.screeningState.collectAsState()
    
    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("Overview", "Candidates")
    
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(jobId) {
        viewModel.loadData(jobId)
    }
    
    LaunchedEffect(screeningState) {
        if (screeningState is UiState.Success) {
            val msg = (screeningState as UiState.Success).data
            snackbarHostState.showSnackbar(msg)
            viewModel.resetScreeningState()
        } else if (screeningState is UiState.Error) {
            val err = (screeningState as UiState.Error).message
            snackbarHostState.showSnackbar(err)
            viewModel.resetScreeningState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    if (jobState is UiState.Success) {
                        Text((jobState as UiState.Success).data.title)
                    } else {
                        Text("Job Details")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEditJob) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Job")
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
            TabRow(selectedTabIndex = selectedTabIndex) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title) }
                    )
                }
            }
            
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (selectedTabIndex == 0) {
                    when (val state = jobState) {
                        is UiState.Loading -> LoadingScreen()
                        is UiState.Error -> ErrorScreen(state.message)
                        is UiState.Success -> JobOverviewTab(state.data)
                        else -> {}
                    }
                } else {
                    when (val state = candidatesState) {
                        is UiState.Loading -> LoadingScreen()
                        is UiState.Error -> ErrorScreen(state.message)
                        is UiState.Success -> CandidateListTab(state.data, onCandidateClick)
                        else -> {}
                    }
                }
            }
            
            // Bottom Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = { viewModel.triggerScreening(jobId) },
                        modifier = Modifier.weight(1f),
                        enabled = screeningState !is UiState.Loading
                    ) {
                        if (screeningState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text("Run Screening")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobOverviewTab(job: com.hiringintelligence.app.core.models.Job) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp)
    ) {
        item {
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
            
            Divider(modifier = Modifier.padding(vertical = 16.dp))
            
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
            
            Text("Scoring Weights", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            ScoreBar("Skill Fit", job.wSkill)
            ScoreBar("Experience", job.wExperience)
            ScoreBar("Education", job.wEducation)
        }
    }
}

@Composable
fun CandidateListTab(candidates: List<CandidateDetail>, onCandidateClick: (String) -> Unit) {
    if (candidates.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No candidates have applied yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(candidates) { candidate ->
                CandidateCard(candidate, onClick = { onCandidateClick(candidate.applicationId) })
            }
        }
    }
}

@Composable
fun CandidateCard(candidate: CandidateDetail, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = candidate.candidateName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = candidate.candidateEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatusBadge(status = candidate.status)
            }
            
            if (candidate.finalScore != null) {
                ScoreGauge(score = candidate.finalScore, size = 64)
            } else {
                StatusBadge(status = "Pending")
            }
        }
    }
}
