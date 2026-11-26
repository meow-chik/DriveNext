package ru.mtuci.drivenext

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.google.android.material.button.MaterialButton

import io.github.jan.supabase.gotrue.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.model.Booking
import ru.mtuci.drivenext.data.model.Car
import ru.mtuci.drivenext.data.remote.SupabaseProvider
import ru.mtuci.drivenext.data.repository.BookingRepository
import ru.mtuci.drivenext.data.repository.CarRepository
import ru.mtuci.drivenext.presentation.main.BookingAdapter
import ru.mtuci.drivenext.presentation.main.BookingItem

class MyBookingsActivity : AppCompatActivity() {

    private val bookingRepository = BookingRepository()
    private val carRepository = CarRepository()

    private lateinit var adapter: BookingAdapter
    private lateinit var rentalsTab: MaterialButton
    private lateinit var incomingTab: MaterialButton
    private lateinit var recycler: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var emptyText: TextView
    private lateinit var errorContainer: View

    private var allBookings = emptyList<Booking>()
    private var carsById = emptyMap<String, Car>()

    private var userId = ""
    private var showIncoming = false
    private var isBusy = false
    private var loadVersion = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_bookings)

        userId = SupabaseProvider.client.auth
            .currentSessionOrNull()?.user?.id.orEmpty()

        if (userId.isBlank()) {
            finish()
            return
        }

        rentalsTab = findViewById(R.id.myRentalsTab)
        incomingTab = findViewById(R.id.incomingTab)
        recycler = findViewById(R.id.myBookingsRecycler)
        progress = findViewById(R.id.myBookingsProgress)
        emptyText = findViewById(R.id.myBookingsEmpty)
        errorContainer = findViewById(R.id.myBookingsError)

        showIncoming = savedInstanceState
            ?.getBoolean("show_incoming") ?: false

        adapter = BookingAdapter { booking, status ->
            confirmAction(booking, status)
        }

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<View>(
            R.id.myBookingsBack
        ).setOnClickListener {
            finish()
        }

        rentalsTab.setOnClickListener {
            showIncoming = false
            displayBookings()
        }

        incomingTab.setOnClickListener {
            showIncoming = true
            displayBookings()
        }

        findViewById<View>(
            R.id.myBookingsRetry
        ).setOnClickListener {
            loadBookings()
        }

        updateTabs()
    }

    override fun onResume() {
        super.onResume()
        if (!isBusy) {
            loadBookings()
        }
    }

    private fun loadBookings() {
        if (isBusy) return

        val version = ++loadVersion

        progress.visibility = View.VISIBLE
        errorContainer.visibility = View.GONE
        emptyText.visibility = View.GONE
        recycler.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val bookings = bookingRepository.getBookings()
                val cars = carRepository.getVisibleCars()

                if (version != loadVersion) return@launch

                allBookings = bookings
                carsById = cars.associateBy { it.id }

                progress.visibility = View.GONE
                displayBookings()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "DriveNextBookings",
                    "Ошибка загрузки бронирований",
                    e
                )

                progress.visibility = View.GONE
                recycler.visibility = View.GONE
                emptyText.visibility = View.GONE
                errorContainer.visibility = View.VISIBLE
            }
        }
    }

    private fun displayBookings() {
        updateTabs()

        if (progress.visibility == View.VISIBLE ||
            errorContainer.visibility == View.VISIBLE
        ) return

        val selected = allBookings.filter { booking ->
            if (showIncoming) {
                carsById[booking.carId]?.ownerId == userId &&
                        booking.renterId != userId
            } else {
                booking.renterId == userId
            }
        }

        val items = selected.map { booking ->
            val car = carsById[booking.carId]

            BookingItem(
                booking = booking,
                carName = if (car != null) {
                    "${car.brand} ${car.model}"
                } else {
                    "Автомобиль"
                },
                isOwner = showIncoming
            )
        }

        adapter.submitList(items)

        emptyText.visibility =
            if (items.isEmpty()) View.VISIBLE else View.GONE

        recycler.visibility =
            if (items.isEmpty()) View.GONE else View.VISIBLE

        emptyText.text = if (showIncoming) {
            "Входящих заявок пока нет"
        } else {
            "У вас пока нет бронирований"
        }
    }

    private fun updateTabs() {
        val purple = getColor(R.color.purple_primary)
        val light = android.graphics.Color.rgb(
            234, 228, 248
        )
        val white = android.graphics.Color.WHITE

        rentalsTab.backgroundTintList =
            android.content.res.ColorStateList.valueOf(
                if (showIncoming) light else purple
            )

        incomingTab.backgroundTintList =
            android.content.res.ColorStateList.valueOf(
                if (showIncoming) purple else light
            )

        rentalsTab.setTextColor(
            if (showIncoming) purple else white
        )

        incomingTab.setTextColor(
            if (showIncoming) white else purple
        )
    }

    private fun confirmAction(
        booking: Booking,
        newStatus: String
    ) {
        if (isBusy) return

        val title = when (newStatus) {
            "confirmed" -> "Подтвердить аренду?"
            "rejected" -> "Отклонить заявку?"
            "cancelled" -> "Отменить аренду?"
            else -> return
        }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(
                "Изменить статус бронирования?"
            )
            .setNegativeButton("Назад", null)
            .setPositiveButton("Да") { _, _ ->
                changeStatus(booking.id, newStatus)
            }
            .show()
    }

    private fun changeStatus(
        bookingId: String,
        newStatus: String
    ) {
        if (isBusy) return

        isBusy = true
        progress.visibility = View.VISIBLE
        recycler.visibility = View.GONE
        emptyText.visibility = View.GONE

        lifecycleScope.launch {
            try {
                bookingRepository.changeStatus(
                    bookingId, newStatus
                )

                val bookings = bookingRepository.getBookings()
                val cars = carRepository.getVisibleCars()

                allBookings = bookings
                carsById = cars.associateBy { it.id }

                progress.visibility = View.GONE
                errorContainer.visibility = View.GONE
                displayBookings()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "DriveNextBookings",
                    "Ошибка изменения статуса",
                    e
                )

                AlertDialog.Builder(this@MyBookingsActivity)
                    .setTitle("Не удалось выполнить действие")
                    .setMessage(
                        "Проверьте актуальный статус заявки.\n\n" +
                                (e.message ?: "Неизвестная ошибка")
                    )
                    .setPositiveButton("ОК", null)
                    .show()

                progress.visibility = View.GONE

            } finally {
                isBusy = false
                loadBookings()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("show_incoming", showIncoming)
        super.onSaveInstanceState(outState)
    }
}
