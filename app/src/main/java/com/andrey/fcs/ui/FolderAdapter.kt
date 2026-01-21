package com.andrey.fcs.ui

import androidx.recyclerview.widget.RecyclerView
import com.andrey.fcs.databinding.ItemFolderBinding
import android.view.ViewGroup
import android.view.LayoutInflater
class FolderAdapter(
    private val folders: List<String>,
    private val onClick: (String)-> Unit
) : RecyclerView.Adapter<FolderAdapter.FolderViewHolder>() {

    inner class FolderViewHolder(val binding: ItemFolderBinding)
        : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FolderViewHolder {
        val binding = ItemFolderBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FolderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int){
        val folderName=folders[position]
        holder.binding.txtFolderName.text=folderName

        holder.binding.root.setOnClickListener{
            onClick(folderName)
        }
    }

    override fun getItemCount()=folders.size

}