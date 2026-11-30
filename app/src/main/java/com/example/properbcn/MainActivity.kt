package com.example.properbcn

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.example.properbcn.ui.home.FloatingNavigationBar
import com.example.properbcn.ui.home.HomeDestination
import com.example.properbcn.ui.home.ProperBcnTheme

class MainActivity : AppCompatActivity() {
    private lateinit var navController: NavController
    private lateinit var bottomNavigationHost: ComposeView
    private var selectedDestinationId by mutableIntStateOf(R.id.homeFragment)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController
        bottomNavigationHost = findViewById(R.id.bottom_navigation_host)
        bottomNavigationHost.setContent {
            ProperBcnTheme {
                FloatingNavigationBar(
                    selectedDestination = selectedDestinationId.toHomeDestination(),
                    onDestinationSelected = ::navigateToTopLevel,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            selectedDestinationId = destination.id
            bottomNavigationHost.visibility = if (destination.id == R.id.settingsFragment) View.GONE else View.VISIBLE
        }
    }

    private fun navigateToTopLevel(destination: HomeDestination) {
        val destinationId = destination.toDestinationId()
        if (navController.currentDestination?.id == destinationId) return

        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setRestoreState(true)
            .setPopUpTo(navController.graph.startDestinationId, false, true)
            .build()
        navController.navigate(destinationId, null, options)
    }

    private fun Int.toHomeDestination(): HomeDestination = when (this) {
        R.id.stationsFragment -> HomeDestination.Stations
        R.id.favoritesFragment -> HomeDestination.Favorites
        else -> HomeDestination.Home
    }

    private fun HomeDestination.toDestinationId(): Int = when (this) {
        HomeDestination.Home -> R.id.homeFragment
        HomeDestination.Stations -> R.id.stationsFragment
        HomeDestination.Favorites -> R.id.favoritesFragment
    }
}
