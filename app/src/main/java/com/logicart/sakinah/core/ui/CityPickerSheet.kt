package com.logicart.sakinah.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.location.CitiesLoader
import com.logicart.sakinah.core.location.City
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerSheet(
    onDismiss: () -> Unit,
    onCitySelected: (City) -> Unit,
    onAdvancedManualEntry: () -> Unit,
    onAddCustomLocation: (String) -> Unit = { onAdvancedManualEntry() }
) {
    val context = LocalContext.current
    val colors = LocalSakinahColors2.current
    val isArabic = isArabicLocale()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var query by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var headerVisible by remember { mutableStateOf(false) }
    var selectedCity by remember { mutableStateOf<City?>(null) }

    val results = remember(query) {
        CitiesLoader.search(context, query)
    }

    LaunchedEffect(Unit) {
        headerVisible = true
    }

    LaunchedEffect(selectedCity) {
        val city = selectedCity ?: return@LaunchedEffect
        delay(300L)
        onCitySelected(city)
    }

    val searchBorderColor by animateColorAsState(
        targetValue = if (isSearchFocused) {
            colors.accentPrimary
        } else {
            colors.accentPrimary.copy(alpha = 0.3f)
        },
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "city_search_border"
    )
    val searchShadowElevation by animateDpAsState(
        targetValue = if (isSearchFocused) 8.dp else 0.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "city_search_glow"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(colors.accentPrimary.copy(alpha = 0.55f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .testTag("city_picker_sheet")
        ) {
            // ═══ GRADIENT HERO HEADER ═══
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.accentPrimary.copy(alpha = if (colors.isArtMode) 0.25f else 0.14f),
                                colors.accentViolet.copy(alpha = if (colors.isArtMode) 0.15f else 0.08f),
                                colors.surface
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                        )
                    )
            ) {
                SakinahPatternBackground(
                    modifier = Modifier.fillMaxSize(),
                    tileSize = 62.dp,
                    patternColor = colors.accentPrimary,
                    alpha = if (colors.isArtMode) 0.06f else 0.04f
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("city_picker_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.dialog_close),
                            tint = colors.textSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 20.dp, end = 56.dp, top = 16.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(
                            visible = headerVisible,
                            enter = scaleIn(
                                initialScale = 0.65f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(animationSpec = tween(400))
                        ) {
                            SakinahIconBadge(
                                icon = Icons.Outlined.LocationOn,
                                tint = colors.accentPrimary,
                                size = 56.dp,
                                iconSize = 28.dp
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        AnimatedVisibility(
                            visible = headerVisible,
                            enter = slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = tween(420, delayMillis = 80, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(400, delayMillis = 80))
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.location_picker_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.location_picker_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // ═══ PREMIUM SEARCH FIELD ═══
            val searchShape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(
                        elevation = searchShadowElevation,
                        shape = searchShape,
                        ambientColor = colors.accentPrimary.copy(alpha = 0.3f),
                        spotColor = colors.accentPrimary.copy(alpha = 0.3f)
                    )
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.location_search_hint),
                            color = colors.textSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.accentPrimary
                        )
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("city_picker_clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = stringResource(R.string.dialog_close),
                                    tint = colors.accentPrimary
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = searchShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceVariant,
                        unfocusedContainerColor = colors.surfaceVariant,
                        focusedBorderColor = searchBorderColor,
                        unfocusedBorderColor = searchBorderColor,
                        cursorColor = colors.accentPrimary,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .onFocusChanged { isSearchFocused = it.isFocused }
                        .testTag("city_picker_search_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ═══ RESULTS COUNT ═══
            Text(
                text = stringResource(R.string.location_results_count, results.size),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("city_picker_results_count")
            )

            // ═══ CITY LIST ═══
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("city_picker_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (results.isEmpty()) {
                    item(key = "empty_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SearchOff,
                                contentDescription = null,
                                tint = colors.accentPrimary.copy(alpha = 0.45f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.location_no_results),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.location_no_results_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onAddCustomLocation(query.trim()) },
                                border = BorderStroke(1.dp, colors.accentPrimary),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("city_picker_add_custom_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditLocationAlt,
                                    contentDescription = null,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.location_add_custom_button),
                                    color = colors.accentPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(results, key = { _, it -> it.id }) { index, city ->
                        AnimatedCityCard(
                            city = city,
                            index = index,
                            isArabic = isArabic,
                            isSelected = selectedCity?.id == city.id,
                            enabled = selectedCity == null,
                            onClick = { selectedCity = city }
                        )
                    }
                }

                // ═══ ADVANCED MANUAL ENTRY ═══
                item(key = "advanced_entry") {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(
                        color = colors.accentPrimary.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    TextButton(
                        onClick = onAdvancedManualEntry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("city_picker_advanced_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditLocationAlt,
                            contentDescription = null,
                            tint = colors.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.location_advanced_entry),
                            color = colors.accentPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun AnimatedCityCard(
    city: City,
    index: Int,
    isArabic: Boolean,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalSakinahColors2.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var entered by remember(city.id) { mutableStateOf(false) }
    val selectionScale = remember { Animatable(1f) }

    LaunchedEffect(city.id) {
        val delayMs = (index * 40L).coerceAtMost(400L)
        if (delayMs > 0L) delay(delayMs)
        entered = true
    }

    LaunchedEffect(isSelected) {
        if (isSelected) {
            selectionScale.snapTo(1f)
            selectionScale.animateTo(
                targetValue = 1.03f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            selectionScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
            )
        }
    }

    val entranceAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "city_alpha_${city.id}"
    )
    val entranceOffset by animateFloatAsState(
        targetValue = if (entered) 0f else 18f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "city_offset_${city.id}"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
        label = "city_press_${city.id}"
    )
    val overlayColor by animateColorAsState(
        targetValue = if (isSelected) colors.accentPrimary.copy(alpha = 0.28f) else Color.Transparent,
        animationSpec = tween(durationMillis = 150),
        label = "city_overlay_${city.id}"
    )
    val cardBorderColor = if (isSelected) {
        colors.accentPrimary
    } else {
        colors.accentPrimary.copy(alpha = 0.15f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .graphicsLayer {
                alpha = entranceAlpha
                translationY = entranceOffset
                val combinedScale = pressScale * selectionScale.value
                scaleX = combinedScale
                scaleY = combinedScale
            }
            .testTag("city_row_${city.id}"),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, cardBorderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(overlayColor)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    onClick = onClick
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.accentPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationCity,
                        contentDescription = null,
                        tint = colors.accentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) city.name_ar else city.name_en,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (isArabic) city.country_ar else city.country_en,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.accentPrimary.copy(alpha = 0.6f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun isArabicLocale(): Boolean {
    val locales = LocalConfiguration.current.locales
    return !locales.isEmpty && locales[0].language.equals("ar", ignoreCase = true)
}
