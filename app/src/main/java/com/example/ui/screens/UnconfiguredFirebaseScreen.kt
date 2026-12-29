package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.WebReferenceExplainer
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialTag
import com.example.ui.components.FormattedTutorText
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LoadingBanner
import com.example.ui.screens.studio.MediaStudioScreen
import kotlinx.coroutines.launch

private enum class UnconfiguredView { NOTICE, REFERENCE, STUDIO }

/**
 * Shown only when the APK was built without `app/google-services.json`
 * (so FirebaseApp is not initialized). Prevents instant startup crashes
 * and keeps keyless Reference Explainer and on-device Studio tools usable.
 */
@Composable
fun UnconfiguredFirebaseScreen(
    initError: String? = null,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var activeView by rememberSaveable { mutableStateOf(UnconfiguredView.NOTICE) }

    val diagnostics = remember(context, initError) {
        val keys = listOf(
            "google_app_id",
            "google_api_key",
            "project_id",
            "default_web_client_id",
            "firestore_database_id",
            "recaptcha_site_key"
        )
        keys.map { key ->
            val id = context.resources.getIdentifier(key, "string", context.packageName)
            val present = id != 0 && runCatching { context.getString(id).isNotBlank() }.getOrDefault(false)
            key to present
        }
    }

    BackHandler(enabled = activeView != UnconfiguredView.NOTICE) {
        activeView = UnconfiguredView.NOTICE
    }

    when (activeView) {
        UnconfiguredView.STUDIO -> Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ExamMate Studio", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { activeView = UnconfiguredView.NOTICE },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Back") }
            }
            MediaStudioScreen(
                notebooks = emptyList(),
                activeNotebookId = null,
                activeSources = emptyList(),
                onSelectNotebook = {},
                onSaveNoteToNotebook = { _, _, _ -> onNotify("Add google-services.json to sync notebooks to the cloud.") },
                onNotify = onNotify
            )
        }

        UnconfiguredView.REFERENCE -> ReferenceExplainerQuickView(
            onBack = { activeView = UnconfiguredView.NOTICE }
        )

        UnconfiguredView.NOTICE -> Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("firebase_setup_notice"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.exammate_light_logo_1798462118534),
                        contentDescription = stringResource(R.string.content_desc_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "ExamMate",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    EditorialTag(text = "V100")
                }

                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Firebase config missing in this APK",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "This build was created without app/google-services.json, so live Gemini AI Logic is paused (local Notebooks, Studio, and Web Reference fallback still work).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "To unlock everything: copy your app/google-services.json into GitHub → Settings → Secrets and variables → Actions → Repository secrets as GOOGLE_SERVICES_JSON, then re-run Build Android APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DIAGNOSTICS (${context.packageName})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HairlineDivider()
                        diagnostics.forEach { (key, found) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(key, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (found) "OK" else "MISSING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (found) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (!initError.isNullOrBlank()) {
                            HairlineDivider()
                            Text(
                                text = initError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { activeView = UnconfiguredView.REFERENCE },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Reference Explainer")
                    }
                    OutlinedButton(
                        onClick = { activeView = UnconfiguredView.STUDIO },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Outlined.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Studio (Video → Audio)")
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReferenceExplainerQuickView(
    onBack: () -> Unit,
    showBackButton: Boolean = true
) {
    val explainer = remember { WebReferenceExplainer() }
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var answerText by rememberSaveable { mutableStateOf("") }
    var sourceLabel by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Reference Explainer", style = MaterialTheme.typography.titleLarge)
            if (showBackButton) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Back") }
            }
        }
        Text(
            text = "Ask any topic, definition, or equation for an instant structured explainer using Wikipedia, DuckDuckGo, Dictionary, and Math Solver.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Ask a question or equation") },
            placeholder = { Text("Photosynthesis or 2x + 5 = 17") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        )
        Button(
            onClick = {
                val q = query.trim()
                if (q.isBlank() || busy) return@Button
                scope.launch {
                    busy = true
                    try {
                        val res = explainer.explainQuery(q)
                        answerText = res.text
                        sourceLabel = res.modelUsed
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = query.isNotBlank() && !busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
        ) {
            Text("Explain")
        }
        if (busy) LoadingBanner(label = "Looking up full explanation…")
        if (answerText.isNotBlank()) {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (sourceLabel.isNotBlank()) EditorialTag(text = sourceLabel)
                    FormattedTutorText(markdown = answerText)
                }
            }
        }
    }
}
