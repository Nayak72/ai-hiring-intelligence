package com.hiringintelligence.app.recruiter.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.CreateJobRequest
import com.hiringintelligence.app.recruiter.viewmodels.CreateJobViewModel
import com.hiringintelligence.app.shared.components.LoadingScreen
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateEditJobScreen(
    jobId: String?, // null if creating
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: CreateJobViewModel = hiltViewModel()
) {
    val isEditing = !jobId.isNullOrEmpty()
    
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var degree by remember { mutableStateOf("Bachelor's") }
    var experienceStr by remember { mutableStateOf("0") }
    
    var currentSkill by remember { mutableStateOf("") }
    val skills = remember { mutableStateListOf<String>() }
    
    // Weights logic (auto-balancing)
    var wSkill by remember { mutableFloatStateOf(0.5f) }
    var wExp by remember { mutableFloatStateOf(0.3f) }
    var wEdu by remember { mutableFloatStateOf(0.2f) }
    
    val jobState by viewModel.jobState.collectAsState()
    val saveState by viewModel.uiState.collectAsState()
    
    // Auto-balance function
    fun balanceWeights(changed: String, newVal: Float) {
        val remainder = 1.0f - newVal
        when (changed) {
            "skill" -> {
                wSkill = newVal
                val ratio = if (wExp + wEdu > 0) wExp / (wExp + wEdu) else 0.5f
                wExp = remainder * ratio
                wEdu = remainder * (1f - ratio)
            }
            "exp" -> {
                wExp = newVal
                val ratio = if (wSkill + wEdu > 0) wSkill / (wSkill + wEdu) else 0.5f
                wSkill = remainder * ratio
                wEdu = remainder * (1f - ratio)
            }
            "edu" -> {
                wEdu = newVal
                val ratio = if (wSkill + wExp > 0) wSkill / (wSkill + wExp) else 0.5f
                wSkill = remainder * ratio
                wExp = remainder * (1f - ratio)
            }
        }
    }

    LaunchedEffect(isEditing, jobId) {
        if (isEditing && jobId != null) {
            viewModel.loadJob(jobId)
        }
    }
    
    LaunchedEffect(jobState) {
        if (jobState is UiState.Success) {
            val job = (jobState as UiState.Success).data
            title = job.title
            description = job.description
            degree = job.requiredDegree
            experienceStr = job.minExperience.toString()
            skills.clear()
            skills.addAll(job.requiredSkills)
            wSkill = job.wSkill
            wExp = job.wExperience
            wEdu = job.wEducation
        }
    }
    
    LaunchedEffect(saveState) {
        if (saveState is UiState.Success) {
            onSaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Job" else "Create Job") },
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
        }
    ) { padding ->
        if (jobState is UiState.Loading && isEditing) {
            LoadingScreen(modifier = Modifier.padding(padding))
            return@Scaffold
        }
        
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Basic Info
            Text("Job Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Job Title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Job Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                maxLines = 8
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // Simplified Degree Dropdown
                var expanded by remember { mutableStateOf(false) }
                val degrees = listOf("High School", "Associate's", "Bachelor's", "Master's", "PhD")
                
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = degree,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Required Degree") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        degrees.forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption) },
                                onClick = {
                                    degree = selectionOption
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                
                OutlinedTextField(
                    value = experienceStr,
                    onValueChange = { if (it.isEmpty() || it.all { char -> char.isDigit() }) experienceStr = it },
                    label = { Text("Min Experience (yrs)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            
            // Skills
            Text("Required Skills", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = currentSkill,
                    onValueChange = { currentSkill = it },
                    label = { Text("Add Skill") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (currentSkill.isNotBlank() && !skills.contains(currentSkill.trim())) {
                            skills.add(currentSkill.trim())
                            currentSkill = ""
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Skill", tint = MaterialTheme.colorScheme.primary)
                }
            }
            
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                skills.forEach { skill ->
                    InputChip(
                        selected = true,
                        onClick = { skills.remove(skill) },
                        label = { Text(skill) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            
            // Scoring Weights
            Text("Scoring Weights (must sum to 100%)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            
            val total = wSkill + wExp + wEdu
            if (kotlin.math.abs(total - 1.0f) > 0.01f) {
                Text("Warning: Total is ${(total * 100).roundToInt()}%", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
            }
            
            WeightSliderRow("Skill Fit Weight", wSkill) { balanceWeights("skill", it) }
            WeightSliderRow("Experience Weight", wExp) { balanceWeights("exp", it) }
            WeightSliderRow("Education Weight", wEdu) { balanceWeights("edu", it) }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Save Error
            if (saveState is UiState.Error) {
                Text(
                    text = (saveState as UiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            
            // Submit Button
            Button(
                onClick = {
                    val expInt = experienceStr.toIntOrNull() ?: 0
                    // Validate and trim inputs before submission
                    val trimmedTitle = title.trim()
                    val trimmedDescription = description.trim()
                    if (trimmedTitle.isEmpty() || trimmedDescription.isEmpty()) {
                        return@Button
                    }
                    val request = CreateJobRequest(
                        title = trimmedTitle,
                        description = trimmedDescription,
                        requiredSkills = skills.map { it.trim() }.filter { it.isNotEmpty() },
                        minExperience = expInt,
                        requiredDegree = degree,
                        wSkill = wSkill,
                        wExperience = wExp,
                        wEducation = wEdu
                    )
                    viewModel.saveJob(jobId, request)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = title.trim().isNotEmpty() && description.trim().isNotEmpty() && skills.isNotEmpty() && saveState !is UiState.Loading
            ) {
                if (saveState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(if (isEditing) "Save Changes" else "Create Job")
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun WeightSliderRow(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, modifier = Modifier.width(140.dp), style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            modifier = Modifier.width(48.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}
