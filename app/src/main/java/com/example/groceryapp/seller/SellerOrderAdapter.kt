package com.example.groceryapp.seller

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.groceryapp.databinding.ItemOrderBinding
import com.example.groceryapp.model.Order
import com.example.groceryapp.ui.bindDeliveryInfo
import com.example.groceryapp.ui.bindOrderStatus
import com.example.groceryapp.ui.feeLine
import com.example.groceryapp.ui.formatMoney
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * One card per incoming order (seller side): buyer, time, items, delivery/pickup details, total,
 * a status badge and the button(s) for the next step:
 *
 *  - Waiting for approval → [Reject] [Accept]
 *  - Preparing            → [Ready for pickup] or [Out for delivery]
 *  - Ready / Delivering   → [Mark as picked up] or [Mark as delivered]
 *  - Finished orders      → no buttons
 *
 * @param onAccept  Called when the seller accepts a pending order.
 * @param onReject  Called when the seller rejects a pending order.
 * @param onAdvance Called when the seller moves an accepted order to its next status.
 */
class SellerOrderAdapter(
    private val onAccept: (Order) -> Unit,
    private val onReject: (Order) -> Unit,
    private val onAdvance: (Order) -> Unit
) : RecyclerView.Adapter<SellerOrderAdapter.VH>() {

    private val items = mutableListOf<Order>()
    private val timeFormat = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())

    /** Replaces the list (called on every Firebase update). */
    fun submitList(newItems: List<Order>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    inner class VH(val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val order = items[position]
        val b = holder.binding

        b.tvBuyer.text = order.buyerName.ifBlank { "Customer" }
        b.tvTime.text = timeFormat.format(Date(order.timestamp))
        b.tvItems.text = order.items.values.joinToString("\n") { "${it.quantity} × ${it.name}" }
        bindDeliveryInfo(b.tvDelivery, order, openMap = true) // seller can open the delivery spot in Maps
        b.tvFee.text = feeLine(order)
        b.tvTotal.text = formatMoney(order.total)
        bindOrderStatus(b.tvStatus, order.status)

        // Views are recycled, so every branch sets the visibility of both buttons explicitly.
        val next = order.nextStatus()
        when {
            order.status == Order.STATUS_PENDING -> {
                b.actionRow.visibility = View.VISIBLE
                b.btnReject.visibility = View.VISIBLE
                b.btnAccept.visibility = View.VISIBLE
                b.btnAccept.text = "Accept"
                b.btnAccept.setOnClickListener { onAccept(order) }
                b.btnReject.setOnClickListener { onReject(order) }
            }
            next != null -> {
                b.actionRow.visibility = View.VISIBLE
                b.btnReject.visibility = View.GONE
                b.btnAccept.visibility = View.VISIBLE
                b.btnAccept.text = nextStepLabel(next)
                b.btnAccept.setOnClickListener { onAdvance(order) }
            }
            else -> b.actionRow.visibility = View.GONE // delivered / rejected / cancelled
        }
    }

    override fun getItemCount() = items.size

    /** Button text for moving the order to [next]. */
    private fun nextStepLabel(next: String) = when (next) {
        Order.STATUS_READY -> "Ready for pickup"
        Order.STATUS_DELIVERING -> "Out for delivery"
        else -> "Mark as completed"
    }
}
