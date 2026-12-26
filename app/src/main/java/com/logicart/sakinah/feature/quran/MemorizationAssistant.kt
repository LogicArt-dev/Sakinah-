package com.logicart.sakinah.feature.quran

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.QuranSurah

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemorizationAssistantSheet(
    surah: QuranSurah,
    initialAyahNumber: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedAyahNumber by remember(surah.number, initialAyahNumber) {
        mutableIntStateOf(initialAyahNumber.coerceIn(1, surah.ayahCount.coerceAtLeast(1)))
    }
    val selectedAyah = remember(surah, selectedAyahNumber) {
        surah.ayahs.firstOrNull { it.number == selectedAyahNumber } ?: surah.ayahs.firstOrNull()
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val isRecognitionAvailable = remember(context) {
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
    }

    var isListening by remember { mutableStateOf(false) }
    var liveTranscript by remember { mutableStateOf("") }
    var evaluation by remember { mutableStateOf<RecitationEvaluation?>(null) }
    var serviceErrorOccurred by remember { mutableStateOf(false) }
    var useFallbackLanguage by remember { mutableStateOf(false) }

    val recognizer = remember(context, isRecognitionAvailable) {
        if (!isRecognitionAvailable) null
        else runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
    }

    fun startSpeechCapture(languageTag: String) {
        val activeRecognizer = recognizer ?: run {
            serviceErrorOccurred = true
            isListening = false
            return
        }
        evaluation = null
        liveTranscript = ""
        serviceErrorOccurred = false
        isListening = true

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        runCatching { activeRecognizer.startListening(intent) }
            .onFailure {
                isListening = false
                serviceErrorOccurred = true
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
    }

    DisposableEffect(recognizer, selectedAyah?.number) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }

            override fun onError(error: Int) {
                isListening = false
                if (!useFallbackLanguage &&
                    (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
                ) {
                    useFallbackLanguage = true
                    startSpeechCapture("ar")
                    return
                }
                if (error == SpeechRecognizer.ERROR_CLIENT ||
                    error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ||
                    error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                    error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                ) {
                    serviceErrorOccurred = true
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull().orEmpty()
                liveTranscript = spoken
                val targetText = selectedAyah?.text.orEmpty()
                evaluation = QuranRecitationEvaluator.evaluate(targetText, spoken)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    liveTranscript = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        recognizer?.setRecognitionListener(listener)
        onDispose {
            runCatching { recognizer?.stopListening() }
        }
    }

    DisposableEffect(recognizer) {
        onDispose {
            runCatching { recognizer?.destroy() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("memorization_assistant_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.quran_recitation_review_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentCyan
                )
                Text(
                    text = stringResource(R.string.quran_memo_assistant_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }

            // Ayah selector bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceVariant,
                border = BorderStroke(1.dp, tokens.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (selectedAyahNumber > 1) {
                                runCatching { recognizer?.cancel() }
                                isListening = false
                                evaluation = null
                                liveTranscript = ""
                                selectedAyahNumber -= 1
                            }
                        },
                        enabled = selectedAyahNumber > 1,
                        modifier = Modifier.testTag("memo_assistant_prev_ayah")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.NavigateBefore,
                            contentDescription = stringResource(R.string.quran_review_prev)
                        )
                    }
                    Text(
                        text = "${surah.name} · ${
                            stringResource(
                                R.string.quran_memo_assistant_select_ayah,
                                selectedAyahNumber,
                                surah.ayahCount
                            )
                        }",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    IconButton(
                        onClick = {
                            if (selectedAyahNumber < surah.ayahCount) {
                                runCatching { recognizer?.cancel() }
                                isListening = false
                                evaluation = null
                                liveTranscript = ""
                                selectedAyahNumber += 1
                            }
                        },
                        enabled = selectedAyahNumber < surah.ayahCount,
                        modifier = Modifier.testTag("memo_assistant_next_ayah")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.NavigateNext,
                            contentDescription = stringResource(R.string.quran_review_next)
                        )
                    }
                }
            }

            // Reference ayah card (shown when not yet evaluated, or hidden? Showing reference text makes verification obvious, or show after start)
            if (selectedAyah != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.background,
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.4f))
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = selectedAyah.text,
                            fontFamily = QuranFontFamily,
                            fontSize = 20.sp,
                            lineHeight = 36.sp,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Right,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        )
                    }
                }
            }

            when {
                !hasAudioPermission -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.accentWarm.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tokens.accentWarm.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = tokens.accentWarm
                                )
                                Text(
                                    text = stringResource(R.string.quran_memo_assistant_perm_needed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentWarm,
                                    contentColor = LogicBlack
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("memo_assistant_grant_permission")
                            ) {
                                Text(text = stringResource(R.string.quran_memo_assistant_perm_grant))
                            }
                        }
                    }
                }

                !isRecognitionAvailable || serviceErrorOccurred || recognizer == null -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("memo_assistant_unavailable_note")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = stringResource(R.string.quran_memo_assistant_unavailable),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                else -> {
                    Button(
                        onClick = {
                            if (isListening) {
                                runCatching { recognizer.stopListening() }
                                isListening = false
                            } else {
                                startSpeechCapture(if (useFallbackLanguage) "ar" else "ar-SA")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListening) MaterialTheme.colorScheme.error else tokens.accentCyan,
                            contentColor = LogicBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("memo_assistant_toggle_listen")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isListening) R.string.quran_memo_assistant_stop
                                else R.string.quran_memo_assistant_start
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isListening) {
                        Text(
                            text = stringResource(R.string.quran_memo_assistant_listening),
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.accentCyan
                        )
                    }
                }
            }

            if (liveTranscript.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surfaceVariant,
                    border = BorderStroke(1.dp, tokens.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.quran_memo_assistant_live_transcript),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = liveTranscript,
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("memo_assistant_transcript")
                            )
                        }
                    }
                }
            }

            evaluation?.let { eval ->
                val scoreColor = when {
                    eval.scorePercent >= 85 -> tokens.accentSuccess
                    eval.scorePercent >= 55 -> tokens.accentWarm
                    else -> MaterialTheme.colorScheme.error
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.surfaceVariant,
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("memo_assistant_result_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.quran_memo_assistant_score, eval.scorePercent),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor
                        )

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                eval.evaluatedWords.forEach { w ->
                                    val chipColor = if (w.isMatched) {
                                        tokens.accentSuccess
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = chipColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = w.displayText,
                                            fontFamily = QuranFontFamily,
                                            fontSize = 18.sp,
                                            textDecoration = if (w.isMatched) TextDecoration.None else TextDecoration.Underline,
                                            color = chipColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (eval.extraWords.isNotEmpty()) {
                            Text(
                                text = "${stringResource(R.string.quran_memo_assistant_extra_label)}: ${
                                    eval.extraWords.joinToString(" ")
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accentWarm
                            )
                        }

                        if (isRecognitionAvailable && hasAudioPermission && !serviceErrorOccurred) {
                            OutlinedButton(
                                onClick = {
                                    startSpeechCapture(if (useFallbackLanguage) "ar" else "ar-SA")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("memo_assistant_try_again")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.quran_memo_assistant_try_again))
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.quran_memo_assistant_privacy_note),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
