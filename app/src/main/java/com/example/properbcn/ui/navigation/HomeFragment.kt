package com.example.properbcn.ui.navigation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.properbcn.R
import com.example.properbcn.data.repository.MetroRepositoryProvider
import com.example.properbcn.ui.home.HomeScreen
import com.example.properbcn.ui.home.ProperBcnTheme
import com.example.properbcn.ui.metro.MetroViewModel

class HomeFragment : Fragment() {
    private val viewModel: MetroViewModel by activityViewModels {
        MetroViewModel.Factory(MetroRepositoryProvider.create())
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            ProperBcnTheme {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenSettings = { findNavController().navigate(R.id.settingsFragment) }
                )
            }
        }
    }
}
