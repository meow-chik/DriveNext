package ru.mtuci.drivenext

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ProgressBar
import android.widget.Toast

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.repository.AddCarRepository

class AddCarActivity : AppCompatActivity() {

    private val repository = AddCarRepository()

    private lateinit var brandInput: TextInputEditText
    private lateinit var modelInput: TextInputEditText
    private lateinit var yearInput: TextInputEditText
    private lateinit var seatsInput: TextInputEditText
    private lateinit var priceInput: TextInputEditText
    private lateinit var descriptionInput: TextInputEditText

    private lateinit var transmissionInput:
            MaterialAutoCompleteTextView

    private lateinit var fuelInput:
            MaterialAutoCompleteTextView

    private lateinit var submitButton: MaterialButton
    private lateinit var progress: ProgressBar

    private var isSaving = false

    private val transmissions = listOf(
        "Автомат",
        "Механика",
        "Робот",
        "Вариатор"
    )

    private val fuels = listOf(
        "Бензин",
        "Дизель",
        "Гибрид",
        "Электро"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_add_car)

        brandInput = findViewById(R.id.addCarBrand)
        modelInput = findViewById(R.id.addCarModel)
        yearInput = findViewById(R.id.addCarYear)
        seatsInput = findViewById(R.id.addCarSeats)
        priceInput = findViewById(R.id.addCarPrice)

        descriptionInput =
            findViewById(R.id.addCarDescription)

        transmissionInput =
            findViewById(R.id.addCarTransmission)

        fuelInput = findViewById(R.id.addCarFuel)

        submitButton = findViewById(R.id.addCarSubmit)
        progress = findViewById(R.id.addCarProgress)

        // Выпадающий список коробок передач
        transmissionInput.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                transmissions
            )
        )

        // Выпадающий список топлива
        fuelInput.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                fuels
            )
        )

        findViewById<View>(
            R.id.addCarBack
        ).setOnClickListener {
            finish()
        }

        submitButton.setOnClickListener {
            saveCar()
        }
    }

    private fun saveCar() {
        if (isSaving) return

        val brand = brandInput.text.toString().trim()
        val model = modelInput.text.toString().trim()

        val year = yearInput.text.toString()
            .trim().toIntOrNull()

        val seats = seatsInput.text.toString()
            .trim().toIntOrNull()

        val price = priceInput.text.toString()
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()

        val transmission =
            transmissionInput.text.toString().trim()

        val fuel = fuelInput.text.toString().trim()

        val description =
            descriptionInput.text.toString().trim()

        // Проверка обязательных полей
        if (brand.isBlank()) {
            brandInput.error = "Введите марку"
            brandInput.requestFocus()
            return
        }

        if (model.isBlank()) {
            modelInput.error = "Введите модель"
            modelInput.requestFocus()
            return
        }

        if (year == null || year !in 1950..2100) {
            yearInput.error = "Некорректный год"
            yearInput.requestFocus()
            return
        }

        if (transmission !in transmissions) {
            showMessage("Выберите коробку передач")
            return
        }

        if (fuel !in fuels) {
            showMessage("Выберите тип топлива")
            return
        }

        if (seats == null || seats !in 1..9) {
            seatsInput.error = "Укажите от 1 до 9 мест"
            seatsInput.requestFocus()
            return
        }

        if (price == null ||
            !price.isFinite() ||
            price <= 0.0 ||
            price > 99999999.99
        ) {
            priceInput.error = "Некорректная цена"
            priceInput.requestFocus()
            return
        }

        // У NUMERIC(10,2) два знака после запятой
        val normalizedPrice =
            kotlin.math.round(price * 100.0) / 100.0

        isSaving = true

        submitButton.isEnabled = false
        submitButton.text = "Сохраняем..."
        progress.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                repository.addCar(
                    brand = brand,
                    model = model,
                    year = year,
                    pricePerDay = normalizedPrice,
                    transmission = transmission,
                    fuelType = fuel,
                    seats = seats,
                    description = description
                )

                AlertDialog.Builder(this@AddCarActivity)
                    .setTitle("Автомобиль добавлен")
                    .setMessage(
                        "$brand $model успешно размещён " +
                                "в каталоге DriveNext."
                    )
                    .setCancelable(false)
                    .setPositiveButton("Готово") { _, _ ->
                        finish()
                    }
                    .show()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "DriveNextAddCar",
                    "Ошибка добавления автомобиля",
                    e
                )

                AlertDialog.Builder(this@AddCarActivity)
                    .setTitle("Не удалось добавить автомобиль")
                    .setMessage(
                        e.message ?: "Неизвестная ошибка"
                    )
                    .setPositiveButton("ОК", null)
                    .show()

            } finally {
                isSaving = false
                submitButton.isEnabled = true
                submitButton.text = "Добавить автомобиль"
                progress.visibility = View.GONE
            }
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
