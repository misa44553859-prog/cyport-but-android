package com.cyberpunk.launcher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class GameAdapter(

    private val prefs: Prefs,
    private val onOpen: (GameEntry) -> Unit,
    private val onPlay: (GameEntry) -> Unit,
    private val onLongPress: (GameEntry) -> Unit
) : ListAdapter<GameEntry, GameAdapter.Holder>(DIFF) {

    fun submit(list: List<GameEntry>) = submitList(list)

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.game_title)
        val path: TextView = view.findViewById(R.id.game_path)
        val meta: TextView = view.findViewById(R.id.game_meta)
        val badge: TextView = view.findViewById(R.id.game_badge)
        val pin: TextView = view.findViewById(R.id.game_pin)
        val accent: View = view.findViewById(R.id.game_accent)
        val play: ImageButton = view.findViewById(R.id.game_play)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_game, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val game = getItem(position)
        val ctx = holder.itemView.context
        holder.title.text = game.title
        holder.path.text = game.id
        val launches = prefs.launchCount(game.id)
        val size = formatSize(ctx, game.sizeBytes)
        holder.meta.text = if (launches > 0) {
            ctx.getString(R.string.card_meta_with_launches, size, launches)
        } else {
            ctx.getString(R.string.card_meta, size)
        }

        val pinned = prefs.pinnedGame == game.id
        holder.pin.visibility = if (pinned) View.VISIBLE else View.GONE

        when (game.type) {
            GameType.WINDOWS -> {
                holder.badge.text = ctx.getString(R.string.badge_windows)
                holder.badge.setBackgroundResource(R.drawable.badge_windows)
                holder.badge.setTextColor(ctx.getColor(R.color.neon_yellow))
                holder.accent.setBackgroundColor(ctx.getColor(R.color.neon_yellow))
            }
            GameType.MAC -> {
                holder.badge.text = ctx.getString(R.string.badge_mac)
                holder.badge.setBackgroundResource(R.drawable.badge_mac)
                holder.badge.setTextColor(ctx.getColor(R.color.neon_cyan))
                holder.accent.setBackgroundColor(ctx.getColor(R.color.neon_cyan))
            }
        }
        holder.itemView.setOnClickListener { onOpen(game) }
        holder.itemView.setOnLongClickListener {
            onLongPress(game)
            true
        }
        holder.play.setOnClickListener { onPlay(game) }
    }

    private fun formatSize(ctx: android.content.Context, bytes: Long): String = when {
        bytes < 0 -> ctx.getString(R.string.size_unknown)
        bytes >= 1L shl 30 -> String.format("%.1f ГБ", bytes / 1073741824.0)
        bytes >= 1L shl 20 -> String.format("%.0f МБ", bytes / 1048576.0)
        bytes >= 1L shl 10 -> String.format("%.0f КБ", bytes / 1024.0)
        else -> "$bytes Б"
    }
}

private val DIFF = object : DiffUtil.ItemCallback<GameEntry>() {
    override fun areItemsTheSame(oldItem: GameEntry, newItem: GameEntry) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: GameEntry, newItem: GameEntry) = oldItem == newItem
}
