package com.aoturbo.app.ui

import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.data.repository.CatalogState
import com.aoturbo.app.domain.model.AppDexInfo

/** What the screens see when AOTurbo is connected and has checked [apps]. */
fun connectedState(apps: List<AppDexInfo>) = MainUiState(
    connection = ConnectionState.CONNECTED,
    catalog = CatalogState(apps = apps, isLoaded = true)
)
