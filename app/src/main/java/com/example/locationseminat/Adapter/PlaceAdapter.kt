package com.example.locationseminat.Adapter

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.locationseminat.MapsActivity
import com.example.locationseminat.databinding.RecyclerRowBinding
import com.i.locationapp.model.Place


class PlaceAdapter(var placeList: List<Place>) : RecyclerView.Adapter<PlaceAdapter.PlaceHolder>() {

    // ✅ Filter üçün tam siyahını saxla
    private var fullList: List<Place> = placeList

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaceHolder {
        val recyclerRowBinding = RecyclerRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PlaceHolder(recyclerRowBinding)
    }

    override fun onBindViewHolder(holder: PlaceHolder, position: Int) {
        holder.recyclerRowBinding.recyclerViewText.text = placeList[position].name
        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, MapsActivity::class.java)
            intent.putExtra("place", placeList[position])
            intent.putExtra("info", "old")
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount() = placeList.size

    // ✅ Axtarış funksiyası
    fun filter(query: String) {
        placeList = if (query.isEmpty()) {
            fullList
        } else {
            fullList.filter {
                it.name.lowercase().contains(query.lowercase())
            }
        }
        notifyDataSetChanged()
    }

    class PlaceHolder(var recyclerRowBinding: RecyclerRowBinding) :
        RecyclerView.ViewHolder(recyclerRowBinding.root)
}