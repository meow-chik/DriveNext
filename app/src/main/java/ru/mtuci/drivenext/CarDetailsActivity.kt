package ru.mtuci.drivenext

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import android.widget.ImageView
import com.bumptech.glide.Glide

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import com.google.android.material.button.MaterialButton

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import java.text.NumberFormat
import java.util.Locale

import ru.mtuci.drivenext.data.model.Car
import ru.mtuci.drivenext.data.repository.CarRepository

class CarDetailsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CAR_ID = "car_id"
    }

    private val repository = CarRepository()

    private lateinit var progress: ProgressBar
    private lateinit var content: View
    private lateinit var errorContainer: View
    private lateinit var errorText: TextView
    private lateinit var rentButton: MaterialButton

    private var currentCar: Car? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_car_details)

        progress = findViewById(R.id.detailsProgress)
        content = findViewById(R.id.detailsContent)
        errorContainer = findViewById(
            R.id.detailsErrorContainer
        )
        errorText = findViewById(R.id.detailsErrorText)
        rentButton = findViewById(R.id.detailsRentButton)

        findViewById<View>(
            R.id.detailsBackButton
        ).setOnClickListener {
            finish()
        }

        findViewById<View>(
            R.id.detailsRetryButton
        ).setOnClickListener {
            loadCar()
        }


        rentButton.setOnClickListener {
            currentCar?.let { car ->

                val intent = Intent(
                    this,
                    BookingActivity::class.java
                )

                intent.putExtra(
                    BookingActivity.EXTRA_CAR_ID,
                    car.id
                )

                startActivity(intent)
            }
        }


        loadCar()
    }

    private fun loadCar() {
        val carId = intent.getStringExtra(EXTRA_CAR_ID)

        if (carId.isNullOrBlank()) {
            showError("Не указан автомобиль.")
            return
        }

        progress.visibility = View.VISIBLE
        content.visibility = View.GONE
        errorContainer.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val car = repository.getCarById(carId)

                currentCar = car
                showCar(car)

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "DriveNextCars",
                    "Ошибка загрузки деталей автомобиля",
                    e
                )

                showError(
                    "Не удалось загрузить автомобиль. " +
                            "Попробуйте снова."
                )
            }
        }
    }

    private fun showCar(car: Car) {

        val formatter = NumberFormat.getNumberInstance(
            Locale("ru", "RU")
        )

        val image = findViewById<ImageView>(
            R.id.detailsCarImage
        )

        Glide.with(this)
            .load(car.imageUrl)
            .placeholder(R.drawable.ic_drivenext_car)
            .error(R.drawable.ic_drivenext_car)
            .into(image)


        findViewById<TextView>(
            R.id.detailsCarName
        ).text = "${car.brand} ${car.model}"

        findViewById<TextView>(
            R.id.detailsAvailability
        ).text = if (car.isAvailable) {
            "Доступен"
        } else {
            "Недоступен"
        }

        findViewById<TextView>(
            R.id.detailsYear
        ).text = "Год выпуска: ${car.year}"

        findViewById<TextView>(
            R.id.detailsTransmission
        ).text = "Коробка передач: ${car.transmission}"

        findViewById<TextView>(
            R.id.detailsFuel
        ).text = "Топливо: ${car.fuelType}"

        findViewById<TextView>(
            R.id.detailsSeats
        ).text = "Количество мест: ${car.seats}"

        findViewById<TextView>(
            R.id.detailsDescription
        ).text = car.description
            ?.takeIf { it.isNotBlank() }
            ?: "Описание пока не добавлено."

        findViewById<TextView>(
            R.id.detailsPrice
        ).text = "${formatter.format(car.pricePerDay)} ₽"

        rentButton.isEnabled = car.isAvailable

        progress.visibility = View.GONE
        errorContainer.visibility = View.GONE
        content.visibility = View.VISIBLE
    }

    private fun showError(message: String) {
        currentCar = null

        progress.visibility = View.GONE
        content.visibility = View.GONE
        errorContainer.visibility = View.VISIBLE

        errorText.text = message
    }
}
