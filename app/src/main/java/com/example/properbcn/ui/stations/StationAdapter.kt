package com.example.properbcn.ui.stations

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.properbcn.R
import com.example.properbcn.domain.model.MetroLine
import com.example.properbcn.domain.model.MetroStation
import android.graphics.drawable.GradientDrawable
import kotlin.math.abs

class StationAdapter(
    private val onStationClicked: (MetroStation) -> Unit
) : ListAdapter<MetroStation, StationAdapter.StationViewHolder>(DIFF_CALLBACK) {
    private var lineById: Map<Int, MetroLine> = emptyMap()
    private var selectedStationId: Int? = null

    fun submitLines(lines: List<MetroLine>) {
        val newLineById = lines.associateBy { it.id }
        if (newLineById != lineById) {
            lineById = newLineById
            notifyDataSetChanged()
        }
    }

    fun setSelectedStation(stationId: Int?) {
        val previous = selectedStationId
        selectedStationId = stationId
        if (previous != null) currentList.indexOfFirst { it.id == previous }.takeIf { it >= 0 }?.let(::notifyItemChanged)
        if (stationId != null) currentList.indexOfFirst { it.id == stationId }.takeIf { it >= 0 }?.let(::notifyItemChanged)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StationViewHolder =
        StationViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.station_row, parent, false)
        )

    override fun onBindViewHolder(holder: StationViewHolder, position: Int) {
        holder.bind(getItem(position), getItem(position).id == selectedStationId)
    }

    inner class StationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val icon: TextView = itemView.findViewById(R.id.station_icon)
        private val name: TextView = itemView.findViewById(R.id.station_name)
        private val meta: TextView = itemView.findViewById(R.id.station_meta)
        private val badges: LinearLayout = itemView.findViewById(R.id.station_badges)
        private val row: View = itemView.findViewById(R.id.station_row)

        fun bind(station: MetroStation, selected: Boolean) {
            name.text = station.name
            name.typeface = stationTypeface(station.id)
            meta.text = stationMeta(station)
            icon.background = roundedBackground(itemView.context, stationAccent(station), 22f)
            icon.setTextColor(contrastColor(stationAccent(station)))
            row.background = roundedBackground(
                itemView.context,
                if (selected) selectedBackground(station.id) else stationBackground(station.id),
                cornerRadiusFor(station.id)
            )
            row.contentDescription = "Estación ${station.name}. ${meta.text}"
            bindBadges(station)
            row.setOnClickListener {
                onStationClicked(station)
                animateSelection(row)
            }
            ViewCompat.setAccessibilityDelegate(row, null)
        }

        private fun bindBadges(station: MetroStation) {
            badges.removeAllViews()
            station.lines
                .distinctBy { it.lineId }
                .sortedBy { it.lineId }
                .forEach { relation ->
                    val line = lineById[relation.lineId]
                    val badge = TextView(itemView.context).apply {
                        text = line?.name ?: "L${relation.lineId}"
                        textSize = 10f
                        setTypeface(typeface, Typeface.BOLD)
                        gravity = android.view.Gravity.CENTER
                        setTextColor(contrastColor(lineColor(line)))
                        background = roundedBackground(itemView.context, lineColor(line), 14f)
                        minWidth = dp(28)
                        minHeight = dp(22)
                        setPadding(dp(6), 0, dp(6), 0)
                        contentDescription = "Línea ${text}"
                    }
                    val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(22))
                    params.marginEnd = dp(4)
                    badges.addView(badge, params)
                }
        }

        private fun animateSelection(target: View) {
            if (animationsDisabled(target.context)) return
            target.animate().cancel()
            target.scaleX = 1f
            target.scaleY = 1f
            target.animate()
                .scaleX(0.975f)
                .scaleY(0.975f)
                .setDuration(500L)
                .withEndAction {
                    target.animate().scaleX(1f).scaleY(1f).setDuration(500L).start()
                }
                .start()
        }

        private fun dp(value: Int): Int = (value * itemView.resources.displayMetrics.density).toInt()
    }

    private fun stationMeta(station: MetroStation): String = when {
        station.lines.size == 1 -> "1 línea · ${station.lines.first().destination ?: "Metro"}"
        station.lines.isEmpty() -> "Metro"
        else -> "${station.lines.size} líneas · Intercambio"
    }

    private fun lineColor(line: MetroLine?): Int = try {
        Color.parseColor("#${line?.colorHex ?: "495DFE"}")
    } catch (_: IllegalArgumentException) {
        Color.rgb(73, 93, 254)
    }

    private fun stationAccent(station: MetroStation): Int = lineColor(lineById[station.lines.firstOrNull()?.lineId])

    private fun stationBackground(stationId: Int): Int = when (abs(stationId) % 6) {
        0 -> Color.rgb(223, 234, 255)
        1 -> Color.rgb(238, 229, 255)
        2 -> Color.rgb(255, 232, 220)
        3 -> Color.rgb(223, 243, 240)
        4 -> Color.rgb(251, 226, 236)
        else -> Color.rgb(234, 228, 255)
    }

    private fun selectedBackground(stationId: Int): Int =
        ColorUtils.blendARGB(stationBackground(stationId), Color.WHITE, 0.28f)

    private fun cornerRadiusFor(stationId: Int): Float = when (abs(stationId) % 4) {
        0 -> 30f
        1 -> 34f
        2 -> 38f
        else -> 42f
    }

    private fun roundedBackground(context: Context, color: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp * context.resources.displayMetrics.density
        }

    private fun contrastColor(background: Int): Int =
        if (ColorUtils.calculateLuminance(background) > 0.55) Color.rgb(17, 19, 24) else Color.WHITE

    private fun stationTypeface(stationId: Int): Typeface = when (abs(stationId) % 5) {
        0 -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
        1 -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        2 -> Typeface.create("sans-serif", Typeface.BOLD)
        3 -> Typeface.create("sans-serif-rounded", Typeface.NORMAL)
        else -> Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private fun animationsDisabled(context: Context): Boolean =
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            1f
        ) == 0f

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<MetroStation>() {
            override fun areItemsTheSame(oldItem: MetroStation, newItem: MetroStation): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: MetroStation, newItem: MetroStation): Boolean =
                oldItem == newItem
        }
    }
}
