package ru.mtuci.drivenext.presentation.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView

import androidx.recyclerview.widget.RecyclerView

import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.data.model.Car


class MyCarAdapter(
    private val onEditClick: (Car) -> Unit,
    private val onPhotoClick: (Car) -> Unit,
    private val onAvailabilityClick: (Car) -> Unit
) : RecyclerView.Adapter<MyCarAdapter.Holder>() {

    private val cars = mutableListOf<Car>()

    fun submitList(newCars: List<Car>) {
        cars.clear()
        cars.addAll(newCars)
        notifyDataSetChanged()
    }

    override fun getItemCount() = cars.size

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_my_car, parent, false)

        return Holder(view)
    }

    override fun onBindViewHolder(
        holder: Holder,
        position: Int
    ) {
        val car = cars[position]

        holder.name.text = "${car.brand} ${car.model}"
        holder.price.text = "${car.pricePerDay} ₽/сутки"

        holder.status.text =
            if (car.isAvailable) "В каталоге"
            else "Скрыт из каталога"

        holder.availability.text =
            if (car.isAvailable) "Скрыть из каталога"
            else "Вернуть в каталог"

        holder.photo.text =
            if (car.imageUrl.isNullOrBlank()) {
                "Загрузить фотографию"
            } else {
                "Изменить фотографию"
            }

        Glide.with(holder.image)
            .load(car.imageUrl)
            .placeholder(R.drawable.ic_drivenext_car)
            .error(R.drawable.ic_drivenext_car)
            .into(holder.image)

        holder.photo.setOnClickListener {
            onPhotoClick(car)
        }

        holder.availability.setOnClickListener {
            onAvailabilityClick(car)
        }

        holder.edit.setOnClickListener {
            onEditClick(car)
        }
    }

    class Holder(view: View) :
        RecyclerView.ViewHolder(view) {

        val image: ImageView =
            view.findViewById(R.id.myCarImage)

        val name: TextView =
            view.findViewById(R.id.myCarName)

        val price: TextView =
            view.findViewById(R.id.myCarPrice)

        val status: TextView =
            view.findViewById(R.id.myCarStatus)

        val photo: MaterialButton =
            view.findViewById(R.id.myCarPhotoButton)

        val availability: MaterialButton =
            view.findViewById(R.id.myCarAvailabilityButton)

        val edit: MaterialButton =
            view.findViewById(R.id.myCarEditButton)
    }
}
