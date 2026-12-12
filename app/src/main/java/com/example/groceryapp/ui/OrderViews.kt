package com.example.groceryapp.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.groceryapp.R
import com.example.groceryapp.delivery.formatKm
import com.example.groceryapp.model.Order

// Shared order-card helpers used by both the buyer (My orders) and the seller (Orders) lists.

/** "Subtotal EGP 120.00 · Delivery EGP 25.00" (or "· Pickup" for pickup orders). */
fun feeLine(order: Order): String {
    val delivery = when {
        order.isPickup() -> "Pickup"
        order.deliveryFee <= 0.0 -> "Delivery free"
        else -> "Delivery ${formatMoney(order.deliveryFee)}"
    }
    return "Subtotal ${formatMoney(order.subtotal)} · $delivery"
}

/**
 * Shows how the order gets to the buyer: "🏪 Pickup from the shop" or "🛵 Delivery to <address> (4.3 km)".
 * With [openMap], tapping a delivery order opens the exact delivery spot in a maps app.
 */
fun bindDeliveryInfo(tv: TextView, order: Order, openMap: Boolean = false) {
    tv.setOnClickListener(null)
    tv.isClickable = false
    if (order.isPickup()) {
        tv.text = "🏪 Pickup from the shop"
        return
    }
    val distance = when {
        order.distanceKm > 0 -> " (${formatKm(order.distanceKm)})"
        order.distanceZone.isNotBlank() -> " (${legacyZoneLabel(order.distanceZone)})" // older orders
        else -> ""
    }
    val address = order.deliveryAddress.ifBlank { "address not given" }
    val lat = order.deliveryLat
    val lng = order.deliveryLng
    if (openMap && lat != null && lng != null) {
        tv.text = "🛵 Delivery to $address$distance\n📍 Tap to open the location in Maps"
        tv.setOnClickListener {
            val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(Delivery)")
            try {
                tv.context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (e: ActivityNotFoundException) {
                android.widget.Toast.makeText(tv.context, "No maps app installed", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    } else {
        tv.text = "🛵 Delivery to $address$distance"
    }
}

/** Labels of the distance zones buyers picked before the distance was measured (older orders only). */
private fun legacyZoneLabel(key: String): String = when (key) {
    "near" -> "Under 2 km"
    "medium" -> "2–5 km"
    "far" -> "5–10 km"
    else -> key
}

/** Human-readable name of a status, as shown on the badge and in notifications. */
fun statusLabel(status: String): String = when (status) {
    Order.STATUS_PENDING -> "Waiting for approval"
    Order.STATUS_PREPARING, Order.STATUS_ACCEPTED -> "Preparing"
    Order.STATUS_READY -> "Ready for pickup"
    Order.STATUS_DELIVERING -> "Delivering"
    Order.STATUS_DELIVERED -> "Delivered"
    Order.STATUS_REJECTED -> "Rejected"
    Order.STATUS_CANCELLED -> "Cancelled"
    else -> status
}

/**
 * Shows an order status as a coloured badge (shared by the seller and buyer order lists):
 * orange = waiting / in progress, green = ready or finished, red = rejected / cancelled.
 */
fun bindOrderStatus(tv: TextView, status: String) {
    val ctx = tv.context
    tv.text = statusLabel(status)
    when (status) {
        Order.STATUS_READY, Order.STATUS_DELIVERING, Order.STATUS_DELIVERED -> {
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.green_primary))
            tv.setBackgroundResource(R.drawable.badge_in_stock)
        }
        Order.STATUS_REJECTED, Order.STATUS_CANCELLED -> {
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.danger))
            tv.setBackgroundResource(R.drawable.badge_out_of_stock)
        }
        else -> { // pending, preparing
            tv.setTextColor(0xFFE65100.toInt())
            tv.setBackgroundResource(R.drawable.badge_pending)
        }
    }
}
