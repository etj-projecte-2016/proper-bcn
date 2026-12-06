package com.example.properbcn.ui.navigation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.example.properbcn.R
import com.example.properbcn.data.repository.MetroCatalogRepositoryProvider
import com.example.properbcn.ui.home.ProperBcnTheme
import com.example.properbcn.ui.stations.StationsScreen
import com.example.properbcn.ui.stations.StationsViewModel

class StationsFragment : Fragment() {
    private val viewModel: StationsViewModel by viewModels {
        StationsViewModel.Factory(MetroCatalogRepositoryProvider.create(requireContext()))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent { ProperBcnTheme { StationsScreen(viewModel) } }
    }
}
