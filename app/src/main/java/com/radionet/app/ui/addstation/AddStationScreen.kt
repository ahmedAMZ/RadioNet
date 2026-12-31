package com.radionet.app.ui.addstation

import com.radionet.app.ui.common.KnownCountries
import com.radionet.app.i18n.tr
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.radionet.app.data.local.StationDao
import com.radionet.app.data.local.TagType
import com.radionet.app.data.remote.RadioBrowserStation
import com.radionet.app.data.settings.SettingsRepository
import com.radionet.app.ui.discover.DiscoverContent
import com.radionet.app.ui.common.CountryCodeField
import com.radionet.app.ui.common.LocalPlayerBarBottomInset
import com.radionet.app.ui.home.StationArt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStationScreen(
    stationDao: StationDao,
    settingsRepository: SettingsRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: AddStationViewModel = viewModel(factory = AddStationViewModel.Factory(stationDao))
    // null = the menu of the three ways to add; otherwise the way that was opened.
    var section by rememberSaveable { mutableStateOf<AddStationMode?>(null) }
    // Back (button or gesture) leaves an opened section for the menu first.
    val goBack = { if (section != null) section = null else onBack() }
    BackHandler(enabled = section != null) { section = null }

    LaunchedEffect(Unit) {
        viewModel.stationSaved.collect { onBack() }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (section) {
                            null -> tr("Add stations")
                            AddStationMode.AUTO -> tr("Auto-add stations")
                            AddStationMode.SEARCH -> tr("Search")
                            AddStationMode.MANUAL -> tr("Manual URL")
                            AddStationMode.DELETED -> tr("Deleted stations")
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = goBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (section) {
                null -> AddMenu(onPick = { picked ->
                    viewModel.setMode(picked)
                    section = picked
                })
                AddStationMode.MANUAL -> ManualEntryForm(viewModel, stationDao)
                AddStationMode.SEARCH -> SearchForm(viewModel)
                AddStationMode.AUTO -> DiscoverContent(settingsRepository, stationDao)
                AddStationMode.DELETED -> DeletedStationsList(settingsRepository, stationDao)
            }
        }
    }
}

@Composable
private fun AddMenu(onPick: (AddStationMode) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = LocalPlayerBarBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AddOption(
            icon = Icons.Default.AutoAwesome,
            title = tr("Auto-add stations"),
            subtitle = tr("Get popular stations by country and language"),
            onClick = { onPick(AddStationMode.AUTO) }
        )
        AddOption(
            icon = Icons.Default.Search,
            title = tr("Search"),
            subtitle = tr("Find a station by name or genre"),
            onClick = { onPick(AddStationMode.SEARCH) }
        )
        AddOption(
            icon = Icons.Default.Link,
            title = tr("Manual URL"),
            subtitle = tr("Add a station from its stream link"),
            onClick = { onPick(AddStationMode.MANUAL) }
        )
        AddOption(
            icon = Icons.Default.Delete,
            title = tr("Deleted stations"),
            subtitle = tr("Bring back a station you removed"),
            onClick = { onPick(AddStationMode.DELETED) }
        )
    }
}

@Composable
private fun AddOption(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun ManualEntryForm(viewModel: AddStationViewModel, stationDao: StationDao) {
    val streamUrl by viewModel.streamUrl.collectAsState()
    val name by viewModel.name.collectAsState()
    val genre by viewModel.genre.collectAsState()
    val country by viewModel.country.collectAsState()
    val mood by viewModel.mood.collectAsState()
    val style by viewModel.style.collectAsState()
    val error by viewModel.manualError.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = LocalPlayerBarBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = streamUrl,
            onValueChange = viewModel::setStreamUrl,
            label = { Text(tr("Stream URL *")) },
            placeholder = { Text("https://...") },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = name,
            onValueChange = viewModel::setName,
            label = { Text(tr("Name (optional)")) },
            modifier = Modifier.fillMaxWidth()
        )
        CountryCodeField(
            value = country,
            onValueChange = viewModel::setCountry,
            label = tr("Country (optional)")
        )
        Button(onClick = viewModel::saveManualStation, modifier = Modifier.fillMaxWidth()) {
            Text(tr("Add Station"))
        }
    }
}

@Composable
private fun SearchForm(viewModel: AddStationViewModel) {
    val query by viewModel.query.collectAsState()
    val tagQuery by viewModel.tagQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val error by viewModel.searchError.collectAsState()

    val addedIds by viewModel.addedIds.collectAsState()

    LaunchedEffect(query) {
        if (query.isNotBlank()) {
            kotlinx.coroutines.delay(400)
            viewModel.search()
        }
    }
    LaunchedEffect(tagQuery) {
        if (tagQuery.isNotBlank()) {
            kotlinx.coroutines.delay(400)
            viewModel.searchByTag()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                label = { Text(tr("Search by name")) },
                modifier = Modifier.weight(1f)
            )
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
            Button(onClick = viewModel::search) { Text(tr("Search")) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            OutlinedTextField(
                value = tagQuery,
                onValueChange = viewModel::setTagQuery,
                label = { Text(tr("Search by genre tag")) },
                modifier = Modifier.weight(1f)
            )
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
            Button(onClick = viewModel::searchByTag) { Text(tr("Search")) }
        }

        if (error != null) {
            Text(text = error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }

        if (isSearching) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 12.dp, bottom = LocalPlayerBarBottomInset.current)
            ) {
                items(results, key = { it.stationUuid }) { result ->
                    SearchResultRow(
                        result = result,
                        added = result.stationUuid in addedIds,
                        onAdd = { viewModel.importStation(result) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(result: RadioBrowserStation, added: Boolean, onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StationArt(name = result.name, imageUrl = result.favicon.ifBlank { null }, size = 44.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(result.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            val subtitle = listOfNotNull(
                result.countryCode.ifBlank { null }?.let(KnownCountries::displayName),
                result.primaryGenre,
                result.bitrate.takeIf { it > 0 }?.let { "${it}kbps" }
            ).joinToString(" - ")
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        TextButton(onClick = onAdd, enabled = !added) { Text(tr(if (added) "Added" else "Add")) }
    }
}
