package com.fjnu.mobilesoft.exp3

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/** 列表数据：名称 + 图片资源 */
data class AnimalItem(val name: String, val imageRes: Int)

/**
 * RecyclerView 的适配器：使用 ViewHolder 复用列表项视图。
 * 通过 bindingAdapterPosition 保证点击的对象正确，不会因复用而错位。
 */
class AnimalAdapter(
    private val data: MutableList<AnimalItem>,
    private val onItemClick: (AnimalItem, Int) -> Unit
) : RecyclerView.Adapter<AnimalAdapter.AnimalViewHolder>() {

    class AnimalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvAnimalName)
        val ivAnimal: ImageView = itemView.findViewById(R.id.ivAnimal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnimalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_animal, parent, false)
        return AnimalViewHolder(view)
    }

    override fun onBindViewHolder(holder: AnimalViewHolder, position: Int) {
        val item = data[position]
        holder.tvName.text = item.name
        holder.ivAnimal.setImageResource(item.imageRes)
        holder.itemView.setOnClickListener {
            val currentPosition = holder.bindingAdapterPosition
            if (currentPosition != RecyclerView.NO_POSITION) {
                onItemClick(data[currentPosition], currentPosition)
            }
        }
    }

    override fun getItemCount(): Int = data.size
}
