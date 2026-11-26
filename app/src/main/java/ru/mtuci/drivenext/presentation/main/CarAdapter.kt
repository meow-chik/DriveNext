package ru.mtuci.drivenext.presentation.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import com.bumptech.glide.Glide

import androidx.recyclerview.widget.RecyclerView

import com.google.android.material.button.MaterialButton

import java.text.NumberFormat
import java.util.Locale

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.data.model.Car

class CarAdapter(
    private val onDetailsClick: (Car) -> Unit,
    private val onBookClick: (Car) -> Unit
) : RecyclerView.Adapter<CarAdapter.CarViewHolder>() {

    private val cars = mutableListOf<Car>()

    private val priceFormatter =
        NumberFormat.getNumberInstance(Locale("ru", "RU"))

    fun submitList(newCars: List<Car>) {
        cars.clear()
        cars.addAll(newCars)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CarViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_car, parent, false)

        return CarViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: CarViewHolder,
        position: Int
    ) {
        val car = cars[position]

        holder.name.text = "${car.brand} ${car.model}"

        holder.info.text =
            "${car.year} · ${car.transmission} · " +
                    "${car.fuelType} · ${car.seats} мест"

        holder.price.text =
            "${priceFormatter.format(car.pricePerDay)} ₽"

        holder.detailsButton.setOnClickListener {
            onDetailsClick(car)
        }

        holder.bookButton.setOnClickListener {
            onBookClick(car)
        }

        Glide.with(holder.image)
            .load(car.imageUrl)
            .placeholder(R.drawable.ic_drivenext_car)
            .error(R.drawable.ic_drivenext_car)
            .into(holder.image)

    }

    override fun getItemCount(): Int = cars.size

    class CarViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val name: TextView =
            itemView.findViewById(R.id.carName)

        val info: TextView =
            itemView.findViewById(R.id.carInfo)

        val price: TextView =
            itemView.findViewById(R.id.carPrice)

        val detailsButton: MaterialButton =
            itemView.findViewById(R.id.carDetailsButton)

        val bookButton: MaterialButton =
            itemView.findViewById(R.id.carBookButton)

        val image: ImageView =
            itemView.findViewById(R.id.carImage)
    }
}
