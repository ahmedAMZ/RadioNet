package com.radionet.app.ui.home

import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.abs
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.radionet.app.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/** How much of the row's width must be dragged before a swipe counts. */
private const val SWIPE_FRACTION = 0.5f

/**
 * Swipe right to add/remove a favourite, left to delete. The row always springs back — [onSwiped]
 * only asks the caller to confirm, so an accidental swipe can't lose a station.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDeleteBox(
    onSwiped: () -> Unit,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // "Right" means the physical right, so the direction flips in right-to-left layouts.
    val rightSwipe = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        SwipeToDismissBoxValue.EndToStart
    } else {
        SwipeToDismissBoxValue.StartToEnd
    }
    // The state is remembered once, so read the latest callbacks through these.
    val currentFavorite by rememberUpdatedState(onFavorite)
    val currentDelete by rememberUpdatedState(onSwiped)
    // A quick flick passes the distance threshold on speed alone, so the distance
    // actually dragged is checked again on release.
    var width by remember { mutableIntStateOf(0) }
    val stateRef = remember { arrayOfNulls<SwipeToDismissBoxState>(1) }
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            val dragged = abs(stateRef[0]?.requireOffset() ?: 0f)
            if (width > 0 && dragged >= width * SWIPE_FRACTION) {
                if (value == rightSwipe) currentFavorite()
                else if (value != SwipeToDismissBoxValue.Settled) currentDelete()
            }
            false
        },
        positionalThreshold = { totalDistance -> totalDistance * SWIPE_FRACTION }
    )
    stateRef[0] = state
    SwipeToDismissBox(
        state = state,
        modifier = modifier.onSizeChanged { width = it.width },
        backgroundContent = {
            // Nothing behind a resting card: the colour would show as a frame around it.
            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                val favouriting = state.dismissDirection == rightSwipe
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (favouriting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        .padding(horizontal = 24.dp),
                    contentAlignment = if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd)
                        Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    Icon(
                        when {
                            !favouriting -> Icons.Default.Delete
                            isFavorite -> Icons.Default.FavoriteBorder
                            else -> Icons.Default.Favorite
                        },
                        contentDescription = tr(if (favouriting) "Favourite" else "Delete"),
                        tint = if (favouriting) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError
                    )
                }
            }
        },
        content = { content() }
    )
}
