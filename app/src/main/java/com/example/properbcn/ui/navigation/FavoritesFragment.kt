package com.example.properbcn.ui.navigation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.properbcn.data.repository.MetroCatalogRepositoryProvider
import com.example.properbcn.ui.home.ProperBcnTheme
import com.example.properbcn.ui.stations.FavoritesScreen
import com.example.properbcn.ui.stations.FavoritesViewModel

class FavoritesFragment : Fragment() {
    private val viewModel: FavoritesViewModel by viewModels {
        FavoritesViewModel.Factory(MetroCatalogRepositoryProvider.create(requireContext()))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent { ProperBcnTheme { FavoritesScreen(viewModel, Modifier) } }
    }
}
