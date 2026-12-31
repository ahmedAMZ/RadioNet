package com.radionet.app.ui.addstation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.radionet.app.data.discovery.StationDeleter
import com.radionet.app.data.local.StationDao
import com.radionet.app.data.settings.SettingsRepository
import com.radionet.app.i18n.tr
import com.radionet.app.ui.common.LocalPlayerBarBottomInset
import com.radionet.app.ui.home.StationArt
import kotlinx.coroutines.launch

@Composable
fun DeletedStationsList(settingsRepository: SettingsRepository, stationDao: StationDao) {
    val deleted by settingsRepository.deletedStations.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    if (deleted.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(tr("No deleted stations"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp + LocalPlayerBarBottomInset.current)
    ) {
        items(deleted, key = { it.id }) { station ->
            val name = station.nameOverride ?: station.nameSource ?: station.streamUrl
            Row(
                modifier = Modifier.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StationArt(name = name, imageUrl = station.imageOverride ?: station.imageSource, size = 44.dp)
                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                    Text(
                        (station.countryCodeOverride ?: station.countryCodeSource)?.let(com.radionet.app.ui.common.KnownCountries::displayName).orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = {
                    scope.launch { StationDeleter.restore(stationDao, settingsRepository, station) }
                }) { Text(tr("Restore")) }
            }
        }
    }
}
