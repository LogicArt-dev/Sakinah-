package com.logicart.sakinah.feature.stories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Castle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Sailing
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.SetMeal
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WindPower
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.design.SakinahColors
import com.logicart.sakinah.core.design.brandAccentCycle
import com.logicart.sakinah.core.stories.Story
import com.logicart.sakinah.core.stories.StoryLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import com.logicart.sakinah.core.ui.isArabicLocale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoriesListScreen(
    onBack: () -> Unit,
    onOpenStory: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()
    val allStories = remember(context) { StoryLoader.loadAll(context) }
    var query by remember { mutableStateOf("") }

    val filteredStories = remember(allStories, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            allStories
        } else {
            allStories.filter { s ->
                s.titleAr.contains(q, ignoreCase = true) ||
                    s.titleEn.contains(q, ignoreCase = true) ||
                    s.subtitleAr.contains(q, ignoreCase = true) ||
                    s.subtitleEn.contains(q, ignoreCase = true)
            }
        }
    }

    val prophetStories = remember(filteredStories) {
        filteredStories.filter { it.category == "prophet" }
    }
    val companionStories = remember(filteredStories) {
        filteredStories.filter { it.category == "companion" }
    }
    val eventStories = remember(filteredStories) {
        filteredStories.filter { it.category == "event" }
    }
    val quranicStories = remember(filteredStories) {
        filteredStories.filter {
            it.category != "prophet" && it.category != "companion" && it.category != "event"
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.stories_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("stories_list_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) {
                // Search bar
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.stories_search_hint),
                            color = tokens.textSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = tokens.accentViolet
                        )
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("stories_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = stringResource(R.string.dialog_close),
                                    tint = tokens.accentViolet
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.surfaceVariant,
                        unfocusedContainerColor = tokens.surfaceVariant,
                        focusedBorderColor = tokens.accentViolet,
                        unfocusedBorderColor = tokens.accentViolet.copy(alpha = 0.28f),
                        cursorColor = tokens.accentViolet,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .heightIn(min = 56.dp)
                        .testTag("stories_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stories_list_column"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredStories.isEmpty()) {
                        item(key = "no_stories") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SearchOff,
                                    contentDescription = null,
                                    tint = tokens.accentViolet.copy(alpha = 0.5f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = stringResource(R.string.stories_no_results),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    } else {
                        if (prophetStories.isNotEmpty()) {
                            item(key = "prophets_section_header") {
                                Column(modifier = Modifier.padding(top = 4.dp)) {
                                    Text(
                                        text = "${stringResource(R.string.stories_section_prophets)} (${prophetStories.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accentGold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SakinahSectionDivider(color = tokens.accentGold, alpha = 0.45f)
                                }
                            }
                            itemsIndexed(prophetStories, key = { _, it -> it.id }) { index, story ->
                                StaggeredFadeIn(index = index.coerceAtMost(8)) {
                                    StoryListCard(
                                        story = story,
                                        accent = storyAccent(index, tokens),
                                        isArabic = isArabic,
                                        onClick = { onOpenStory(story.id) }
                                    )
                                }
                            }
                        }

                        if (companionStories.isNotEmpty()) {
                            item(key = "companions_section_header") {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Text(
                                        text = "${stringResource(R.string.stories_section_companions)} (${companionStories.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accentCyan
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SakinahSectionDivider(color = tokens.accentCyan, alpha = 0.45f)
                                }
                            }
                            itemsIndexed(companionStories, key = { _, it -> it.id }) { index, story ->
                                StaggeredFadeIn(index = index.coerceAtMost(8)) {
                                    StoryListCard(
                                        story = story,
                                        accent = storyAccent(index + 1, tokens),
                                        isArabic = isArabic,
                                        onClick = { onOpenStory(story.id) }
                                    )
                                }
                            }
                        }

                        if (eventStories.isNotEmpty()) {
                            item(key = "events_section_header") {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Text(
                                        text = "${stringResource(R.string.stories_section_events)} (${eventStories.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accentWarm
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SakinahSectionDivider(color = tokens.accentWarm, alpha = 0.45f)
                                }
                            }
                            itemsIndexed(eventStories, key = { _, it -> it.id }) { index, story ->
                                StaggeredFadeIn(index = index.coerceAtMost(8)) {
                                    StoryListCard(
                                        story = story,
                                        accent = storyAccent(index + 2, tokens),
                                        isArabic = isArabic,
                                        onClick = { onOpenStory(story.id) }
                                    )
                                }
                            }
                        }

                        if (quranicStories.isNotEmpty()) {
                            item(key = "quranic_section_header") {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Text(
                                        text = "${stringResource(R.string.stories_section_quranic)} (${quranicStories.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accentMagenta
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SakinahSectionDivider(color = tokens.accentMagenta, alpha = 0.45f)
                                }
                            }
                            itemsIndexed(quranicStories, key = { _, it -> it.id }) { index, story ->
                                StaggeredFadeIn(index = index.coerceAtMost(8)) {
                                    StoryListCard(
                                        story = story,
                                        accent = storyAccent(index + 3, tokens),
                                        isArabic = isArabic,
                                        onClick = { onOpenStory(story.id) }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "bottom_space") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryListCard(
    story: Story,
    accent: Color,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalSakinahColors2.current
    SakinahCard(
        showPattern = true,
        patternColor = accent,
        patternAlpha = if (tokens.isArtMode) 0.055f else 0.03f,
        accentBorderColor = accent.copy(alpha = if (tokens.isArtMode) 0.34f else 0.24f),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("story_card_${story.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SakinahIconBadge(
                icon = storyIcon(story.id),
                tint = accent,
                size = 48.dp,
                iconSize = 23.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) story.titleAr else story.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (isArabic) story.subtitleAr else story.subtitleEn
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = accent.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

internal fun storyAccent(index: Int, tokens: SakinahColors): Color {
    val cycle = tokens.brandAccentCycle()
    return cycle[index % cycle.size]
}

internal fun storyIcon(storyId: String): ImageVector = when (storyId) {
    "adam" -> Icons.Outlined.Eco
    "idris" -> Icons.Outlined.AutoAwesome
    "nuh" -> Icons.Outlined.DirectionsBoat
    "hud" -> Icons.Outlined.WindPower
    "salih" -> Icons.Outlined.Landscape
    "ibrahim" -> Icons.Outlined.LocalFireDepartment
    "lut" -> Icons.Outlined.Shield
    "ismail" -> Icons.Outlined.Water
    "ishaq" -> Icons.Outlined.StarOutline
    "yaqub" -> Icons.Outlined.Favorite
    "yusuf" -> Icons.Outlined.WbSunny
    "ayyub" -> Icons.Outlined.VolunteerActivism
    "shuaib" -> Icons.Outlined.Gavel
    "musa" -> Icons.Outlined.Waves
    "harun" -> Icons.Outlined.AccountBalance
    "dhulkifl" -> Icons.Outlined.Shield
    "dawud" -> Icons.Outlined.Gavel
    "sulayman" -> Icons.Outlined.AccountBalance
    "ilyas" -> Icons.Outlined.StarOutline
    "alyasa" -> Icons.Outlined.Eco
    "yunus" -> Icons.Outlined.SetMeal
    "zakariya" -> Icons.Outlined.VolunteerActivism
    "yahya" -> Icons.Outlined.AutoAwesome
    "isa" -> Icons.Outlined.AutoAwesome
    "muhammad" -> Icons.Outlined.Mosque
    "kahf" -> Icons.Outlined.Castle
    "maryam" -> Icons.Outlined.Favorite
    "fil" -> Icons.Outlined.Pets
    "khidr" -> Icons.Outlined.Sailing
    "qarun" -> Icons.Outlined.AccountBalance
    "ashab_jannah" -> Icons.Outlined.Forest
    "ukhdud" -> Icons.Outlined.LocalFireDepartment
    "talut" -> Icons.Outlined.Shield
    "sabt" -> Icons.Outlined.SetMeal
    "luqman" -> Icons.Outlined.Psychology
    "mumin_firon" -> Icons.Outlined.VolunteerActivism
    "samiri" -> Icons.Outlined.Gavel
    "abu_hurayrah" -> Icons.Outlined.Pets
    "abu_bakr" -> Icons.Outlined.StarOutline
    "umar_ibn_khattab" -> Icons.Outlined.Gavel
    "uthman_ibn_affan" -> Icons.Outlined.VolunteerActivism
    "ali_ibn_abi_talib" -> Icons.Outlined.Shield
    "salman_al_farisi" -> Icons.Outlined.Psychology
    "bilal_ibn_rabah" -> Icons.Outlined.Mosque
    "khadijah" -> Icons.Outlined.Favorite
    "aishah" -> Icons.Outlined.AutoAwesome
    "fatimah" -> Icons.Outlined.Eco
    "musab_ibn_umayr" -> Icons.Outlined.StarOutline
    "zubayr_ibn_awwam" -> Icons.Outlined.Shield
    "sad_ibn_abi_waqqas" -> Icons.Outlined.Shield
    "talhah_ibn_ubaydillah" -> Icons.Outlined.VolunteerActivism
    "abdur_rahman_ibn_awf" -> Icons.Outlined.AccountBalance
    "abu_ubaydah_ibn_jarrah" -> Icons.Outlined.StarOutline
    "sad_ibn_muadh" -> Icons.Outlined.Gavel
    "khalid_ibn_walid" -> Icons.Outlined.Shield
    "hamzah_ibn_abdul_muttalib" -> Icons.Outlined.Shield
    "jafar_ibn_abi_talib" -> Icons.Outlined.AutoAwesome
    "battle_of_badr" -> Icons.Outlined.Castle
    "battle_of_uhud" -> Icons.Outlined.Landscape
    "treaty_of_hudaybiyyah" -> Icons.Outlined.VolunteerActivism
    "conquest_of_makkah" -> Icons.Outlined.Mosque
    else -> Icons.Outlined.StarOutline
}
