package ru.mtuci.drivenext

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView

import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.model.Car
import ru.mtuci.drivenext.data.repository.CarRepository
import ru.mtuci.drivenext.data.repository.CarImageRepository
import ru.mtuci.drivenext.presentation.main.MyCarAdapter

class MyCarsActivity : AppCompatActivity() {

    private val carRepository = CarRepository()
    private val imageRepository = CarImageRepository()

    private lateinit var adapter: MyCarAdapter
    private lateinit var progress: ProgressBar
    private lateinit var message: TextView
    private lateinit var recycler: RecyclerView

    private var selectedCar: Car? = null
    private var isBusy = false

    private val photoPicker =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->

            val car = selectedCar
            selectedCar = null

            if (uri != null && car != null) {
                uploadPhoto(car, uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_cars)

        progress = findViewById(R.id.myCarsProgress)
        message = findViewById(R.id.myCarsMessage)
        recycler = findViewById(R.id.myCarsRecycler)


        adapter = MyCarAdapter(
            onEditClick = { car ->
                if (!isBusy) {
                    val intent = Intent(
                        this,
                        CarFormActivity::class.java
                    )

                    intent.putExtra(
                        CarFormActivity.EXTRA_CAR_ID,
                        car.id
                    )

                    startActivity(intent)
                }
            },

            onPhotoClick = { car ->
                if (!isBusy) {
                    selectedCar = car
                    photoPicker.launch("image/*")
                }
            },

            onAvailabilityClick = { car ->
                if (!isBusy) {
                    confirmAvailability(car)
                }
            }
        )


        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<View>(
            R.id.myCarsBack
        ).setOnClickListener {
            finish()
        }

        findViewById<View>(
            R.id.myCarsAddButton
        ).setOnClickListener {
            if (!isBusy) {
                startActivity(
                    Intent(this, CarFormActivity::class.java)
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()

        if (!isBusy) {
            loadCars()
        }
    }

    private fun loadCars() {
        if (isBusy) return

        progress.visibility = View.VISIBLE
        message.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val cars = carRepository.getMyCars()

                adapter.submitList(cars)

                message.text =
                    "У вас пока нет автомобилей"

                message.visibility =
                    if (cars.isEmpty()) View.VISIBLE
                    else View.GONE

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e("DriveNextCars", "Ошибка списка", e)

                adapter.submitList(emptyList())
                message.text =
                    "Не удалось загрузить автомобили. " +
                            "Откройте раздел повторно."
                message.visibility = View.VISIBLE

            } finally {
                progress.visibility = View.GONE
            }
        }
    }

    private fun uploadPhoto(car: Car, uri: Uri) {
        if (isBusy) return

        isBusy = true
        progress.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val imageUrl = imageRepository.uploadPhoto(
                    applicationContext,
                    car.id,
                    uri
                )

                carRepository.updateCarImage(
                    car.id,
                    imageUrl
                )

                AlertDialog.Builder(this@MyCarsActivity)
                    .setTitle("Фотография загружена")
                    .setMessage(
                        "Изображение автомобиля обновлено."
                    )
                    .setPositiveButton("ОК", null)
                    .show()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "DriveNextCars",
                    "Ошибка загрузки фотографии",
                    e
                )

                showError(
                    e.message ?: "Неизвестная ошибка"
                )

            } finally {
                isBusy = false
                progress.visibility = View.GONE
                loadCars()
            }
        }
    }

    private fun confirmAvailability(car: Car) {
        val available = !car.isAvailable

        AlertDialog.Builder(this)
            .setTitle(
                if (available) {
                    "Вернуть автомобиль в каталог?"
                } else {
                    "Скрыть автомобиль?"
                }
            )
            .setMessage(
                if (available) {
                    "Автомобиль снова станет доступен " +
                            "для новых заявок."
                } else {
                    "Новые заявки на автомобиль " +
                            "будут недоступны."
                }
            )
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Продолжить") { _, _ ->
                changeAvailability(car.id, available)
            }
            .show()
    }

    private fun changeAvailability(
        carId: String,
        available: Boolean
    ) {
        if (isBusy) return

        isBusy = true
        progress.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                carRepository.setCarAvailability(
                    carId,
                    available
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "DriveNextCars",
                    "Ошибка изменения доступности",
                    e
                )

                showError(
                    e.message ?: "Неизвестная ошибка"
                )

            } finally {
                isBusy = false
                progress.visibility = View.GONE
                loadCars()
            }
        }
    }

    private fun showError(text: String) {
        AlertDialog.Builder(this)
            .setTitle("Ошибка")
            .setMessage(text)
            .setPositiveButton("ОК", null)
            .show()
    }
}
