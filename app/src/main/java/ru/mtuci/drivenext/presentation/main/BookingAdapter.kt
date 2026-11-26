package ru.mtuci.drivenext.presentation.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

import androidx.recyclerview.widget.RecyclerView

import com.google.android.material.button.MaterialButton

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.data.model.Booking

data class BookingItem(
    val booking: Booking,
    val carName: String,
    val isOwner: Boolean
)

class BookingAdapter(
    private val onAction: (Booking, String) -> Unit
) : RecyclerView.Adapter<BookingAdapter.Holder>() {

    private val items = mutableListOf<BookingItem>()

    private val dateFormat =
        DateTimeFormatter.ofPattern("dd.MM.yyyy")

    private val moneyFormat =
        NumberFormat.getNumberInstance(
            Locale("ru", "RU")
        )

    fun submitList(newItems: List<BookingItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_booking, parent, false)
        return Holder(view)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(
        holder: Holder,
        position: Int
    ) {
        val item = items[position]
        val booking = item.booking

        holder.car.text = item.carName

        holder.status.text = when (booking.status) {
            "pending" -> "Ожидает подтверждения"
            "confirmed" -> "Подтверждено"
            "rejected" -> "Отклонено"
            "cancelled" -> "Отменено"
            "completed" -> "Завершено"
            else -> booking.status
        }

        val start = LocalDate.parse(booking.startDate)
        val endExclusive = LocalDate.parse(booking.endDate)
        val lastDay = endExclusive.minusDays(1)

        holder.dates.text =
            "${start.format(dateFormat)} — " +
                    lastDay.format(dateFormat)

        val days = ChronoUnit.DAYS.between(
            start, endExclusive
        )

        holder.duration.text = "$days сут."

        holder.price.text =
            "${moneyFormat.format(booking.totalPrice)} ₽"

        val isPending = booking.status == "pending"
        val canCancel = !item.isOwner &&
                booking.status in listOf(
            "pending", "confirmed"
        ) &&
                start.isAfter(LocalDate.now())

        holder.actions.visibility =
            if ((item.isOwner && isPending) || canCancel) {
                View.VISIBLE
            } else {
                View.GONE
            }

        if (item.isOwner && isPending) {
            holder.primary.visibility = View.VISIBLE
            holder.secondary.visibility = View.VISIBLE

            holder.primary.text = "Подтвердить"
            holder.secondary.text = "Отклонить"

            holder.primary.setOnClickListener {
                onAction(booking, "confirmed")
            }

            holder.secondary.setOnClickListener {
                onAction(booking, "rejected")
            }

        } else if (canCancel) {
            holder.primary.visibility = View.GONE
            holder.secondary.visibility = View.VISIBLE

            holder.secondary.text = "Отменить"

            holder.secondary.setOnClickListener {
                onAction(booking, "cancelled")
            }

        } else {
            holder.primary.visibility = View.GONE
            holder.secondary.visibility = View.GONE
        }
    }

    class Holder(view: View) :
        RecyclerView.ViewHolder(view) {

        val car: TextView =
            view.findViewById(R.id.bookingItemCar)

        val status: TextView =
            view.findViewById(R.id.bookingItemStatus)

        val dates: TextView =
            view.findViewById(R.id.bookingItemDates)

        val duration: TextView =
            view.findViewById(R.id.bookingItemDuration)

        val price: TextView =
            view.findViewById(R.id.bookingItemPrice)

        val actions: LinearLayout =
            view.findViewById(R.id.bookingItemActions)

        val primary: MaterialButton =
            view.findViewById(R.id.bookingItemPrimaryButton)

        val secondary: MaterialButton =
            view.findViewById(R.id.bookingItemSecondaryButton)
    }
}
