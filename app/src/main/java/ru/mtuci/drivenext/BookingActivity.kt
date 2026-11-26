package ru.mtuci.drivenext

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import com.google.android.material.button.MaterialButton
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.text.NumberFormat
import java.util.Locale

import ru.mtuci.drivenext.data.model.Car
import ru.mtuci.drivenext.data.repository.CarRepository
import ru.mtuci.drivenext.data.repository.BookingRepository

class BookingActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CAR_ID = "car_id"
    }

    private val carRepository = CarRepository()
    private val bookingRepository = BookingRepository()

    private val formatter =
        DateTimeFormatter.ofPattern("dd.MM.yyyy")

    private val moneyFormatter =
        NumberFormat.getNumberInstance(Locale("ru", "RU")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }

    private var car: Car? = null
    private var startDate: LocalDate? = null
    private var endDate: LocalDate? = null
    private var isSubmitting = false

    private lateinit var progress: ProgressBar
    private lateinit var content: View
    private lateinit var errorText: TextView
    private lateinit var datesText: TextView
    private lateinit var durationText: TextView
    private lateinit var totalText: TextView
    private lateinit var submitButton: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking)

        progress = findViewById(R.id.bookingProgress)
        content = findViewById(R.id.bookingContent)
        errorText = findViewById(R.id.bookingError)
        datesText = findViewById(R.id.bookingDatesText)
        durationText = findViewById(R.id.bookingDuration)
        totalText = findViewById(R.id.bookingTotalPrice)
        submitButton = findViewById(R.id.bookingSubmitButton)

        findViewById<View>(
            R.id.bookingBackButton
        ).setOnClickListener {
            finish()
        }

        findViewById<View>(
            R.id.bookingDatesCard
        ).setOnClickListener {
            showDatePicker()
        }

        submitButton.setOnClickListener {
            submitBooking()
        }

        savedInstanceState?.let { state ->
            state.getString("start_date")?.let {
                startDate = LocalDate.parse(it)
            }
            state.getString("end_date")?.let {
                endDate = LocalDate.parse(it)
            }
        }

        loadCar()
    }

    private fun loadCar() {
        val carId = intent.getStringExtra(EXTRA_CAR_ID)

        if (carId.isNullOrBlank()) {
            showError("Автомобиль не выбран.")
            return
        }

        progress.visibility = View.VISIBLE
        content.visibility = View.GONE
        errorText.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val result = carRepository.getCarById(carId)
                car = result

                findViewById<TextView>(
                    R.id.bookingCarName
                ).text = "${result.brand} ${result.model}"

                findViewById<TextView>(
                    R.id.bookingDailyPrice
                ).text = "${money(result.pricePerDay)} за сутки"

                findViewById<TextView>(
                    R.id.bookingPricePerDay
                ).text = "Стоимость за сутки: " +
                        money(result.pricePerDay)

                progress.visibility = View.GONE
                content.visibility = View.VISIBLE

                updatePrice()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e("DriveNextBooking", "Ошибка загрузки", e)
                showError(
                    "Не удалось загрузить автомобиль. " +
                            "Вернитесь назад и попробуйте снова."
                )
            }
        }
    }

    private fun showDatePicker() {
        if (isSubmitting) return

        val todayUtc =
            MaterialDatePicker.todayInUtcMilliseconds()

        val constraints = CalendarConstraints.Builder()
            .setValidator(
                DateValidatorPointForward.from(todayUtc)
            )
            .build()

        val builder = MaterialDatePicker.Builder
            .dateRangePicker()
            .setTitleText("Выберите период аренды")
            .setCalendarConstraints(constraints)

        if (startDate != null && endDate != null) {
            builder.setSelection(
                androidx.core.util.Pair(
                    toUtcMillis(startDate!!),
                    toUtcMillis(endDate!!)
                )
            )
        }

        val picker = builder.build()

        picker.addOnPositiveButtonClickListener { selection ->
            val start = fromUtcMillis(selection.first)
            val end = fromUtcMillis(selection.second)

            if (start == null || end == null) {
                return@addOnPositiveButtonClickListener
            }

            startDate = start
            endDate = end
            updatePrice()
        }

        picker.show(
            supportFragmentManager,
            "booking_date_picker"
        )
    }

    private fun fromUtcMillis(value: Long?): LocalDate? {
        return value?.let {
            Instant.ofEpochMilli(it)
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
        }
    }

    private fun toUtcMillis(date: LocalDate): Long {
        return date.atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    }

    private fun updatePrice() {
        val selectedCar = car
        val start = startDate
        val end = endDate

        if (selectedCar == null || start == null || end == null) {
            datesText.text = "Нажмите, чтобы выбрать период"
            durationText.text = "Продолжительность: —"
            totalText.text = "Выберите даты"
            submitButton.isEnabled = false
            return
        }

        val days = ChronoUnit.DAYS
            .between(start, end.plusDays(1))

        if (start.isBefore(LocalDate.now()) || days <= 0) {
            datesText.text = "Выберите будущий период"
            durationText.text = "Продолжительность: —"
            totalText.text = "Некорректные даты"
            submitButton.isEnabled = false
            return
        }

        datesText.text =
            "${start.format(formatter)} — ${end.format(formatter)}"

        durationText.text = "Продолжительность: $days сут."

        totalText.text = money(selectedCar.pricePerDay * days)

        submitButton.isEnabled =
            selectedCar.isAvailable && !isSubmitting
    }

    private fun submitBooking() {
        if (isSubmitting) return

        val selectedCar = car ?: return
        val start = startDate ?: return
        val lastDay = endDate ?: return

        if (start.isBefore(LocalDate.now()) ||
            lastDay.isBefore(start)
        ) {
            updatePrice()
            return
        }

        // Конец периода в БД исключительный
        val endExclusive = lastDay.plusDays(1)

        isSubmitting = true
        submitButton.isEnabled = false
        submitButton.text = "Отправляем..."

        lifecycleScope.launch {
            try {
                bookingRepository.createBooking(
                    carId = selectedCar.id,
                    startDate = start.toString(),
                    endDate = endExclusive.toString()
                )

                AlertDialog.Builder(this@BookingActivity)
                    .setTitle("Заявка отправлена")
                    .setMessage(
                        "Заявка на аренду создана. " +
                                "Ожидайте подтверждения владельца."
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
                    "DriveNextBooking",
                    "Ошибка создания заявки",
                    e
                )

                AlertDialog.Builder(this@BookingActivity)
                    .setTitle("Не удалось оформить аренду")
                    .setMessage(
                        "Заявка не была подтверждена приложением. " +
                                "Проверьте бронирования перед повтором.\n\n" +
                                (e.message ?: "Неизвестная ошибка")
                    )
                    .setPositiveButton("ОК", null)
                    .show()

            } finally {
                isSubmitting = false
                submitButton.text = "Отправить заявку"
                updatePrice()
            }
        }
    }

    private fun money(amount: Double): String {
        return "${moneyFormatter.format(amount)} ₽"
    }

    private fun showError(message: String) {
        progress.visibility = View.GONE
        content.visibility = View.GONE
        errorText.visibility = View.VISIBLE
        errorText.text = message
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("start_date", startDate?.toString())
        outState.putString("end_date", endDate?.toString())
        super.onSaveInstanceState(outState)
    }
}
