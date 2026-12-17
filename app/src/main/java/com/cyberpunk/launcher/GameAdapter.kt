package com.cyberpunk.launcher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GameAdapter(
    private var games: List<GameEntry>,
    private val onOpen: (GameEntry) -> Unit,
    private val onPlay: (GameEntry) -> Unit
) : RecyclerView.Adapter<GameAdapter.Holder>() {

    fun submit(list: List<GameEntry>) {
        games = list
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.game_title)
        val path: TextView = view.findViewById(R.id.game_path)
        val badge: TextView = view.findViewById(R.id.game_badge)
        val play: ImageButton = view.findViewById(R.id.game_play)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_game, parent, false)
        return Holder(view)
    }

    override fun getItemCount(): Int = games.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val game = games[position]
        holder.title.text = game.title
        holder.path.text = (game.bundle ?: game.launchFile ?: game.root).absolutePath
        when (game.type) {
            GameType.WINDOWS -> {
                holder.badge.text = holder.itemView.context.getString(R.string.badge_windows)
                holder.badge.setBackgroundResource(R.drawable.badge_windows)
                holder.badge.setTextColor(holder.itemView.context.getColor(R.color.neon_yellow))
            }
            GameType.MAC -> {
                holder.badge.text = holder.itemView.context.getString(R.string.badge_mac)
                holder.badge.setBackgroundResource(R.drawable.badge_mac)
                holder.badge.setTextColor(holder.itemView.context.getColor(R.color.neon_cyan))
            }
        }
        holder.itemView.setOnClickListener { onOpen(game) }
        holder.play.setOnClickListener { onPlay(game) }
    }
}
