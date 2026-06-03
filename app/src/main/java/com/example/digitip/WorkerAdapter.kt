package com.example.digitip

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class WorkerAdapter(private val workerList: List<WorkerList.Worker>) : RecyclerView.Adapter<WorkerAdapter.WorkerViewHolder>() {

    class WorkerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val nameTextView: TextView = itemView.findViewById(R.id.workerName)
        val workerIdTextView: TextView = itemView.findViewById(R.id.workerId)
        val phoneTextView: TextView = itemView.findViewById(R.id.workerPhone)
        val addressTextView: TextView = itemView.findViewById(R.id.workerAddress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkerViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.worker_item, parent, false)
        return WorkerViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: WorkerViewHolder, position: Int) {
        val worker = workerList[position]
        holder.nameTextView.text = "Name: ${worker.name}"
        holder.workerIdTextView.text = "Worker ID: ${worker.workerId}"
        holder.phoneTextView.text = "Phone: ${worker.phone}"
        holder.addressTextView.text = "Address: ${worker.address}"
    }

    override fun getItemCount(): Int = workerList.size
}

