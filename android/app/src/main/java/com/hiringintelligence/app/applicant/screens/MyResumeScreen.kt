package com.hiringintelligence.app.applicant.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.Resume
import com.hiringintelligence.app.applicant.viewmodels.MyResumeViewModel
import com.hiringintelligence.app.shared.components.ErrorScreen
import com.hiringintelligence.app.shared.components.LoadingScreen
import com.hiringintelligence.app.shared.components.SkillChip
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyResumeScreen(
    viewModel: MyResumeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val uploadState by viewModel.uploadState.collectAsState()
    
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadResume()
    }
    
    LaunchedEffect(uploadState) {
        if (uploadState is UiState.Success) {
            snackbarHostState.showSnackbar("Resume parsed successfully!")
            viewModel.resetUploadState()
        } else if (uploadState is UiState.Error) {
            val err = (uploadState as UiState.Error).message
            snackbarHostState.showSnackbar(err)
            viewModel.resetUploadState()
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Copy uri to temp file to upload
            val file = getFileFromUri(context, uri)
            if (file != null) {
                viewModel.uploadResume(file)
            } else {
                // Show error
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Resume") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { launcher.launch("application/*") }) {
                if (uploadState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                } else {
                    Icon(Icons.Default.UploadFile, contentDescription = "Upload")
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (uploadState is UiState.Loading) {
                LoadingScreen(message = "Parsing resume with AI... this may take a moment")
            } else {
                when (val state = uiState) {
                    is UiState.Loading -> LoadingScreen()
                    is UiState.Error -> ErrorScreen(state.message, onRetry = { viewModel.loadResume() })
                    is UiState.Success -> {
                        val resume = state.data
                        if (resume == null || resume.parsedProfile == null) {
                            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("You haven't uploaded a resume yet.", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Tap the upload button to add your PDF or DOCX resume. Our AI will automatically parse your profile.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                }
                            }
                        } else {
                            ParsedProfileView(resume)
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParsedProfileView(resume: Resume) {
    val profile = resume.parsedProfile!!
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("AI Parsed Profile", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Total Experience: ${profile.totalExperienceYears} years", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(profile.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Skills", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profile.skills.forEach { skill ->
                    SkillChip(skill)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Experience", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        items(profile.experiences) { exp ->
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
        
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Education", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        items(profile.education) { edu ->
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
        
        item {
            Spacer(modifier = Modifier.height(80.dp)) // FAB padding
        }
    }
}

// Helper to copy URI to a File
fun getFileFromUri(context: android.content.Context, uri: Uri): File? {
    var cursor: android.database.Cursor? = null
    var fileName = "temp_resume"
    
    try {
        cursor = context.contentResolver.query(uri, null, null, null, null)
        if (cursor != null && cursor.moveToFirst()) {
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1) {
                fileName = cursor.getString(nameIndex)
            }
        }
    } finally {
        cursor?.close()
    }
    
    val tempFile = File(context.cacheDir, fileName)
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        }
        tempFile.takeIf { it.exists() && it.length() > 0 }
    } catch (e: Exception) {
        tempFile.delete()
        null
    }
}
