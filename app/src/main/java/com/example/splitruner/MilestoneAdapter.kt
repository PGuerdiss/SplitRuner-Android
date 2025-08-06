package com.example.splitruner

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MilestoneAdapter(
    private val onDeleteClicked: (Milestone) -> Unit
) : RecyclerView.Adapter<MilestoneAdapter.MilestoneViewHolder>() {

    private var milestones: List<Milestone> = emptyList()

    class MilestoneViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val nameTextView: TextView = itemView.findViewById(R.id.tvMilestoneName)
        val imageView: ImageView = itemView.findViewById(R.id.ivMilestoneImage)
        val deleteButton: ImageButton = itemView.findViewById(R.id.btnDeleteMilestone)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MilestoneViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.milestone_item, parent, false)
        return MilestoneViewHolder(view)
    }

    override fun onBindViewHolder(holder: MilestoneViewHolder, position: Int) {
        val currentMilestone = milestones[position]
        holder.nameTextView.text = currentMilestone.name

        if (!currentMilestone.imageUri.isNullOrEmpty()) {
            holder.imageView.setImageURI(Uri.parse(currentMilestone.imageUri))
        } else {
            holder.imageView.setImageResource(R.mipmap.ic_launcher) // Imagem padrão
        }

        holder.deleteButton.setOnClickListener {
            onDeleteClicked(currentMilestone)
        }
    }

    override fun getItemCount() = milestones.size

    fun setData(newMilestones: List<Milestone>) {
        this.milestones = newMilestones
        notifyDataSetChanged() // Para uma lista grande, usaríamos DiffUtil aqui.
    }
}