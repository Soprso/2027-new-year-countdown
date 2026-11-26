package com.shadowstudiolabs.newyear2027.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.core.theme.Gold
import com.shadowstudiolabs.newyear2027.core.theme.Pearl

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
        snackbar = { data ->
            Snackbar(
                snackbarData = data,
                modifier = Modifier.padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                containerColor = Color(0xFF1B1838),
                contentColor = Pearl,
                actionColor = Gold
            )
        }
    )
}
