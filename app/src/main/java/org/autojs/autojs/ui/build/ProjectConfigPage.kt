package org.autojs.autojs.ui.build

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aiselp.autox.ui.material3.components.BackTopAppBar
import org.autojs.autoxjs.R
import java.io.File

data class ProjectConfigUiState(
    val isInitialized: Boolean = false,
    val isNewProject: Boolean = false,
    val appName: String = "",
    val packageName: String = "",
    val versionName: String = "1.0.0",
    val versionCode: String = "1",
    val mainScript: String = "main.js",
    val projectLocation: String = "",
    val iconBitmap: Bitmap? = null,
    val existingIconFile: File? = null,
    val appNameError: String? = null,
    val packageNameError: String? = null,
    val versionNameError: String? = null,
    val versionCodeError: String? = null,
)

@Composable
fun ProjectConfigScreen(
    uiState: ProjectConfigUiState,
    onAppNameChange: (String) -> Unit,
    onPackageNameChange: (String) -> Unit,
    onVersionNameChange: (String) -> Unit,
    onVersionCodeChange: (String) -> Unit,
    onMainScriptChange: (String) -> Unit,
    onProjectLocationChange: (String) -> Unit,
    onSelectIcon: () -> Unit,
    onCommit: () -> Unit,
    onBack: () -> Unit,
) {
    val topBarTitle = if (uiState.isNewProject) {
        stringResource(R.string.text_new_project)
    } else {
        uiState.appName.ifBlank { stringResource(R.string.text_project) }
    }

    Scaffold(
        topBar = {
            BackTopAppBar(
                title = topBarTitle,
                onBack = onBack,
            )
        },
        floatingActionButton = {
            if (uiState.isInitialized) {
                FloatingActionButton(onClick = onCommit) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.ok)
                    )
                }
            }
        }
    ) { paddingValues ->
        if (!uiState.isInitialized) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp)
        ) {
            ProjectInfoCard(
                uiState = uiState,
                onAppNameChange = onAppNameChange,
                onPackageNameChange = onPackageNameChange,
                onVersionNameChange = onVersionNameChange,
                onVersionCodeChange = onVersionCodeChange,
                onProjectLocationChange = onProjectLocationChange,
                onSelectIcon = onSelectIcon
            )

            LaunchConfigCard(
                mainScript = uiState.mainScript,
                onMainScriptChange = onMainScriptChange
            )
        }
    }
}

@Composable
private fun ProjectInfoCard(
    uiState: ProjectConfigUiState,
    onAppNameChange: (String) -> Unit,
    onPackageNameChange: (String) -> Unit,
    onVersionNameChange: (String) -> Unit,
    onVersionCodeChange: (String) -> Unit,
    onProjectLocationChange: (String) -> Unit,
    onSelectIcon: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.text_project),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = uiState.appName,
                onValueChange = onAppNameChange,
                label = { Text(stringResource(R.string.text_app_name)) },
                isError = uiState.appNameError != null,
                supportingText = uiState.appNameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.packageName,
                onValueChange = onPackageNameChange,
                label = { Text(stringResource(R.string.text_package_name)) },
                isError = uiState.packageNameError != null,
                supportingText = uiState.packageNameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.versionName,
                        onValueChange = onVersionNameChange,
                        label = { Text(stringResource(R.string.text_version_name)) },
                        isError = uiState.versionNameError != null,
                        supportingText = uiState.versionNameError?.let { { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.versionCode,
                        onValueChange = onVersionCodeChange,
                        label = { Text(stringResource(R.string.text_version_code)) },
                        isError = uiState.versionCodeError != null,
                        supportingText = uiState.versionCodeError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.text_icon),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    IconSelector(
                        iconBitmap = uiState.iconBitmap,
                        existingIconFile = uiState.existingIconFile,
                        onClick = onSelectIcon
                    )
                }
            }

            if (uiState.isNewProject) {
                OutlinedTextField(
                    value = uiState.projectLocation,
                    onValueChange = onProjectLocationChange,
                    label = { Text(stringResource(R.string.text_project_location)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun IconSelector(
    iconBitmap: Bitmap?,
    existingIconFile: File?,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(64.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                iconBitmap != null -> {
                    Image(
                        bitmap = iconBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.text_icon),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }
                (existingIconFile != null && existingIconFile.exists()) -> {
                    AsyncImage(
                        model = existingIconFile,
                        contentDescription = stringResource(R.string.text_icon),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }
                else -> {
                    Icon(
                        painter = painterResource(R.drawable.ic_add_white_48dp),
                        contentDescription = stringResource(R.string.text_icon),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LaunchConfigCard(
    mainScript: String,
    onMainScriptChange: (String) -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.text_launch_config),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = mainScript,
                onValueChange = onMainScriptChange,
                label = { Text(stringResource(R.string.text_main_file_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
