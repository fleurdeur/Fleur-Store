package com.fleur.store.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fleur.store.data.StoreApp
import com.fleur.store.ui.StoreViewModel
import com.fleur.store.ui.components.AppRow
import com.fleur.store.ui.components.EmptyState
import com.fleur.store.ui.components.SectionHeader
import com.fleur.store.ui.components.revealOnScroll

private enum class SearchSort(val label: String) {
    Best("Best match"), Stars("Stars"), Recent("Recent"), Name("A–Z")
}

@Composable
fun SearchScreen(
    viewModel: StoreViewModel,
    onOpenApp: (String, String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(SearchSort.Best) }
    var language by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val apps = viewModel.visibleApps(state.apps)
    val languages = remember(apps) { apps.mapNotNull { it.repo.language }.distinct().sorted() }
    val normalized = query.trim()

    val results = remember(apps, normalized, sort, language) {
        val filtered = apps.filter { app ->
            (language == null || app.repo.language == language) &&
                (normalized.isBlank() || app.matches(normalized))
        }
        when (sort) {
            SearchSort.Best -> filtered.sortedByDescending { it.score(normalized) }
            SearchSort.Stars -> filtered.sortedByDescending { it.repo.stars }
            SearchSort.Recent -> filtered.sortedByDescending { it.repo.updatedAt.orEmpty() }
            SearchSort.Name -> filtered.sortedBy { it.repo.name.lowercase() }
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    fun open(app: StoreApp) {
        if (normalized.isNotBlank()) viewModel.addSearch(normalized)
        onOpenApp(app.repo.owner, app.repo.name)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                placeholder = { Text("Apps, languages, topics") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboard?.hide()
                    if (normalized.isNotBlank()) viewModel.addSearch(normalized)
                }),
            )
        }
        Spacer(Modifier.height(8.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SearchSort.entries) { option ->
                FilterChip(
                    selected = sort == option,
                    onClick = { sort = option },
                    label = { Text(option.label) },
                )
            }
            if (languages.isNotEmpty()) {
                item {
                    FilterChip(
                        selected = language == null,
                        onClick = { language = null },
                        label = { Text("All languages") },
                    )
                }
                items(languages) { option ->
                    FilterChip(
                        selected = language == option,
                        onClick = { language = if (language == option) null else option },
                        label = { Text(option) },
                    )
                }
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
        ) {
            if (normalized.isBlank() && library.searchHistory.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Recent searches", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.clearSearchHistory() }) { Text("Clear") }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(library.searchHistory) { term ->
                                FilterChip(
                                    selected = false,
                                    onClick = { query = term },
                                    label = { Text(term) },
                                )
                            }
                        }
                    }
                }
            }
            if (results.isEmpty()) {
                item {
                    EmptyState(
                        title = if (normalized.isBlank()) "Search the store" else "No matches",
                        body = if (normalized.isBlank()) {
                            "Try a name, a language like Kotlin, or a topic. Results come straight from GitHub."
                        } else {
                            "Nothing matched \"$normalized\". Try a shorter word or clear the language filter."
                        },
                    )
                }
            } else {
                if (normalized.isNotBlank()) {
                    item { SectionHeader("${results.size} results", "for \"$normalized\"") }
                } else {
                    item { SectionHeader("All apps", "${results.size} in this store") }
                }
                itemsIndexed(results, key = { _, app -> app.repo.id }) { index, app ->
                    AppRow(app, onClick = { open(app) }, modifier = Modifier.revealOnScroll(index))
                }
            }
        }
    }
}

private fun StoreApp.matches(query: String): Boolean {
    val q = query.lowercase()
    return repo.name.lowercase().contains(q) ||
        repo.tagline.lowercase().contains(q) ||
        (repo.language?.lowercase()?.contains(q) == true) ||
        repo.topics.any { it.lowercase().contains(q) }
}

private fun StoreApp.score(query: String): Int {
    if (query.isBlank()) return repo.stars
    val q = query.lowercase()
    var score = 0
    if (repo.name.lowercase().startsWith(q)) score += 200
    else if (repo.name.lowercase().contains(q)) score += 120
    if (repo.tagline.lowercase().contains(q)) score += 40
    if (repo.topics.any { it.lowercase().contains(q) }) score += 60
    if (repo.language?.lowercase() == q) score += 80
    return score + repo.stars / 100
}