package ru.mtuci.drivenext

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ProgressBar

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText

import io.github.jan.supabase.gotrue.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.model.Car
import ru.mtuci.drivenext.data.remote.SupabaseProvider
import ru.mtuci.drivenext.data.repository.CarRepository

class EditCarActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CAR_ID = "car_id"
    }

    private val repository = CarRepository()

    private val transmissions = listOf(
        "Автомат", "Механика", "Робот", "Вариатор"
    )

    private val fuels = listOf(
        "Бензин", "Дизель", "Гибрид", "Электро"
    )

    private lateinit var brand: TextInputEditText
    private lateinit var model: TextInputEditText
    private lateinit var year: TextInputEditText
    private lateinit var seats: TextInputEditText
    private lateinit var price: TextInputEditText
    private lateinit var description: TextInputEditText

    private lateinit var transmission: MaterialAutoCompleteTextView
    private lateinit var fuel: MaterialAutoCompleteTextView

    private lateinit var submitButton: MaterialButton
    private lateinit var progress: ProgressBar

    private var currentCar: Car? = null
    private var isBusy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_car)

        brand = findViewById(R.id.addCarBrand)
        model = findViewById(R.id.addCarModel)
        year = findViewById(R.id.addCarYear)
        seats = findViewById(R.id.addCarSeats)
        price = findViewById(R.id.addCarPrice)
        description = findViewById(R.id.addCarDescription)

        transmission = findViewById(R.id.addCarTransmission)
        fuel = findViewById(R.id.addCarFuel)

        submitButton = findViewById(R.id.addCarSubmit)
        progress = findViewById(R.id.addCarProgress)

        findViewById<android.widget.TextView>(
            R.id.addCarScreenTitle
        ).text = "Редактировать автомобиль"

        submitButton.text = "Сохранить изменения"
        submitButton.isEnabled = false

        transmission.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                transmissions
            )
        )

        fuel.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                fuels
            )
        )

        findViewById<View>(R.id.addCarBack)
            .setOnClickListener { finish() }

        submitButton.setOnClickListener {
            saveChanges()
        }

        loadCar()
    }

    private fun loadCar() {
        val carId = intent.getStringExtra(EXTRA_CAR_ID)

        if (carId.isNullOrBlank()) {
            showError("Автомобиль не выбран.")
            return
        }

        isBusy = true
        progress.visibility = View.VISIBLE
        submitButton.isEnabled = false

        lifecycleScope.launch {
            try {
                val car = repository.getCarById(carId)

                val userId = SupabaseProvider.client.auth
                    .currentSessionOrNull()?.user?.id

                if (car.ownerId != userId) {
                    error("Вы не являетесь владельцем автомобиля")
                }

                currentCar = car

                brand.setText(car.brand)
                model.setText(car.model)
                year.setText(car.year.toString())
                seats.setText(car.seats.toString())
                price.setText(car.pricePerDay.toString())
                description.setText(car.description.orEmpty())

                transmission.setText(
                    car.transmission, false
                )
                fuel.setText(
                    car.fuelType, false
                )

                submitButton.isEnabled = true

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e("DriveNextEditCar", "Ошибка загрузки", e)

                showError(
                    "Не удалось загрузить автомобиль: " +
                            (e.message ?: "Неизвестная ошибка")
                )

            } finally {
                isBusy = false
                progress.visibility = View.GONE
            }
        }
    }

    private fun saveChanges() {
        if (isBusy) return

        val car = currentCar ?: return

        val brandValue = brand.text.toString().trim()
        val modelValue = model.text.toString().trim()
        val yearValue = year.text.toString().toIntOrNull()
        val seatsValue = seats.text.toString().toIntOrNull()

        val priceText = price.text.toString()
            .trim().replace(',', '.')

        val priceValue = priceText.toDoubleOrNull()

        val transmissionValue =
            transmission.text.toString().trim()

        val fuelValue = fuel.text.toString().trim()
        val descriptionValue =
            description.text.toString().trim()

        if (brandValue.isBlank()) {
            brand.error = "Введите марку"
            brand.requestFocus()
            return
        }

        if (modelValue.isBlank()) {
            model.error = "Введите модель"
            model.requestFocus()
            return
        }

        if (yearValue == null || yearValue !in 1950..2100) {
            year.error = "Некорректный год"
            year.requestFocus()
            return
        }

        if (seatsValue == null || seatsValue !in 1..9) {
            seats.error = "Укажите от 1 до 9 мест"
            seats.requestFocus()
            return
        }

        if (transmissionValue !in transmissions) {
            showError("Выберите коробку передач")
            return
        }

        if (fuelValue !in fuels) {
            showError("Выберите тип топлива")
            return
        }

        if (priceValue == null ||
            !priceValue.isFinite() ||
            priceValue <= 0 ||
            priceValue > 99999999.99
        ) {
            price.error = "Некорректная цена"
            price.requestFocus()
            return
        }

        val normalizedPrice =
            kotlin.math.round(priceValue * 100) / 100

        if (normalizedPrice <= 0) {
            price.error = "Цена должна быть больше нуля"
            return
        }

        isBusy = true
        submitButton.isEnabled = false
        submitButton.text = "Сохраняем..."
        progress.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                repository.updateCar(
                    carId = car.id,
                    brand = brandValue,
                    model = modelValue,
                    year = yearValue,
                    pricePerDay = normalizedPrice,
                    transmission = transmissionValue,
                    fuelType = fuelValue,
                    seats = seatsValue,
                    description = descriptionValue
                )

                AlertDialog.Builder(this@EditCarActivity)
                    .setTitle("Изменения сохранены")
                    .setMessage(
                        "Информация об автомобиле обновлена."
                    )
                    .setCancelable(false)
                    .setPositiveButton("Готово") { _, _ ->
                        finish()
                    }
                    .show()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e("DriveNextEditCar", "Ошибка сохранения", e)

                showError(
                    e.message ?: "Не удалось сохранить изменения"
                )

            } finally {
                isBusy = false
                submitButton.text = "Сохранить изменения"
                submitButton.isEnabled = currentCar != null
                progress.visibility = View.GONE
            }
        }
    }

    private fun showError(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Ошибка")
            .setMessage(message)
            .setPositiveButton("ОК", null)
            .show()
    }
}
