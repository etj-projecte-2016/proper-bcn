package com.example.properbcn.ui.navigation

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.properbcn.R
import com.example.properbcn.data.repository.MetroCatalogRepositoryProvider
import com.example.properbcn.domain.model.MetroLine
import com.example.properbcn.domain.model.MetroStation
import com.example.properbcn.ui.stations.StationAdapter
import com.example.properbcn.ui.stations.StationsUiState
import com.example.properbcn.ui.stations.StationsViewModel
import kotlinx.coroutines.launch

class StationsFragment : Fragment() {
    private val viewModel: StationsViewModel by viewModels {
        StationsViewModel.Factory(MetroCatalogRepositoryProvider.create(requireContext()))
    }

    private var stationAdapter: StationAdapter? = null
    private var searchWatcher: TextWatcher? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_stations, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val root = view.findViewById<View>(R.id.stations_root)
        applySystemBarInsets(root)

        val recycler = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.stations_recycler)
        val adapter = StationAdapter(::onStationSelected)
        stationAdapter = adapter
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
        recycler.itemAnimator = null

        view.findViewById<View>(R.id.clear_station_filters).setOnClickListener {
            viewModel.clearFilters()
            view.findViewById<android.widget.EditText>(R.id.station_search).setText("")
        }
        view.findViewById<View>(R.id.retry_station_sync).setOnClickListener {
            viewModel.refreshCatalog(force = true)
        }

        val search = view.findViewById<android.widget.EditText>(R.id.station_search)
        searchWatcher = object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setQuery(text?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        }.also(search::addTextChangedListener)
        search.setOnFocusChangeListener { focusedView, hasFocus ->
            focusedView.animate().translationZ(if (hasFocus) 4f else 0f).setDuration(180L).start()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: StationsUiState) {
        stationAdapter?.submitLines(state.lines)
        stationAdapter?.submitList(state.stations)

        val root = view ?: return
        val recycler = root.findViewById<View>(R.id.stations_recycler)
        val progress = root.findViewById<View>(R.id.stations_progress)
        val empty = root.findViewById<View>(R.id.stations_empty_state)
        val error = root.findViewById<View>(R.id.stations_error_state)
        val offline = root.findViewById<TextView>(R.id.offline_banner)
        val search = root.findViewById<android.widget.EditText>(R.id.station_search)
        val hasStations = state.stations.isNotEmpty()

        if (search.text.toString() != state.query) {
            search.setText(state.query)
            search.setSelection(search.text.length)
        }

        progress.visibility = if (state.isLoading) View.VISIBLE else View.GONE
        recycler.visibility = if (hasStations && !state.isLoading) View.VISIBLE else View.GONE
        empty.visibility = if (!state.isLoading && !hasStations && state.errorMessage == null) View.VISIBLE else View.GONE
        error.visibility = if (!state.isLoading && !hasStations && state.errorMessage != null) View.VISIBLE else View.GONE
        offline.visibility = if (state.isOffline && hasStations) View.VISIBLE else View.GONE
        offline.text = state.errorMessage
        root.findViewById<TextView>(R.id.stations_error_message).text = state.errorMessage

        renderLineFilters(root.findViewById(R.id.line_filter_container), state.lines, state.selectedLineId)
    }

    private fun renderLineFilters(container: LinearLayout, lines: List<MetroLine>, selectedLineId: Int?) {
        container.removeAllViews()
        addFilterChip(container, "Todas", null, selectedLineId == null, Color.rgb(232, 233, 242))
        lines.sortedBy { it.id }.forEach { line ->
            addFilterChip(container, line.name, line.id, selectedLineId == line.id, lineColor(line))
        }
    }

    private fun addFilterChip(
        container: LinearLayout,
        label: String,
        lineId: Int?,
        selected: Boolean,
        color: Int
    ) {
        val chip = TextView(requireContext()).apply {
            text = label
            textSize = 13f
            gravity = android.view.Gravity.CENTER
            minHeight = dp(36)
            setPadding(dp(16), 0, dp(16), 0)
            isClickable = true
            isFocusable = true
            contentDescription = if (selected) "$label, seleccionado" else label
            setTextColor(if (selected) contrastColor(color) else Color.rgb(69, 70, 79))
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(if (selected) color else ColorUtils.setAlphaComponent(color, 42))
            }
            setOnClickListener { viewModel.selectLine(lineId) }
        }
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36))
        params.marginEnd = dp(8)
        container.addView(chip, params)
    }

    private fun onStationSelected(station: MetroStation) {
        // Typed callback prepared for the future station/detail flow. No navigation is invented yet.
        stationAdapter?.setSelectedStation(station.id)
    }

    private fun lineColor(line: MetroLine): Int = try {
        Color.parseColor("#${line.colorHex ?: "495DFE"}")
    } catch (_: IllegalArgumentException) {
        Color.rgb(73, 93, 254)
    }

    private fun contrastColor(background: Int): Int =
        if (ColorUtils.calculateLuminance(background) > 0.55) Color.rgb(17, 19, 24) else Color.WHITE

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun applySystemBarInsets(root: View) {
        val initialTop = root.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.setPadding(view.paddingLeft, initialTop + top, view.paddingRight, view.paddingBottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    override fun onDestroyView() {
        view?.findViewById<android.widget.EditText>(R.id.station_search)?.let { editText ->
            searchWatcher?.let(editText::removeTextChangedListener)
        }
        view?.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.stations_recycler)?.adapter = null
        stationAdapter = null
        searchWatcher = null
        super.onDestroyView()
    }
}
