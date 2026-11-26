package ru.mtuci.drivenext

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView

import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.model.Car
import ru.mtuci.drivenext.data.repository.CarRepository
import ru.mtuci.drivenext.presentation.main.CarAdapter

class SearchResultsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_QUERY = "search_query"
    }

    private val repository = CarRepository()

    private lateinit var searchView: SearchView
    private lateinit var recycler: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var emptyText: TextView
    private lateinit var errorContainer: View
    private lateinit var errorText: TextView
    private lateinit var countText: TextView

    private lateinit var adapter: CarAdapter

    private var searchJob: Job? = null
    private var currentQuery = ""
    private var searchVersion = 0
    private var hasResumed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_results)

        searchView = findViewById(R.id.resultsSearchView)
        recycler = findViewById(R.id.resultsRecyclerView)
        progress = findViewById(R.id.resultsProgress)
        emptyText = findViewById(R.id.resultsEmpty)
        errorContainer = findViewById(
            R.id.resultsErrorContainer
        )
        errorText = findViewById(R.id.resultsErrorText)
        countText = findViewById(R.id.resultsCount)

        adapter = CarAdapter(
            onDetailsClick = { car ->
                openDetails(car)
            },
            onBookClick = { car ->
                openDetails(car)
            }
        )

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<View>(
            R.id.searchBackButton
        ).setOnClickListener {
            finish()
        }

        findViewById<View>(
            R.id.resultsRetryButton
        ).setOnClickListener {
            scheduleSearch(currentQuery, 0)
        }

        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {

                override fun onQueryTextSubmit(
                    query: String?
                ): Boolean {
                    scheduleSearch(query.orEmpty(), 0)
                    searchView.clearFocus()
                    return true
                }

                override fun onQueryTextChange(
                    newText: String?
                ): Boolean {
                    scheduleSearch(newText.orEmpty())
                    return true
                }
            }
        )

        val initialQuery = savedInstanceState
            ?.getString("query")
            ?: intent.getStringExtra(EXTRA_QUERY).orEmpty()

        searchView.setQuery(initialQuery, false)
        scheduleSearch(initialQuery, 0)
    }

    private fun scheduleSearch(
        query: String,
        delayMs: Long = 350L
    ) {
        currentQuery = query.trim()

        searchJob?.cancel()
        val version = ++searchVersion

        progress.visibility = View.VISIBLE
        recycler.visibility = View.GONE
        emptyText.visibility = View.GONE
        errorContainer.visibility = View.GONE

        searchJob = lifecycleScope.launch {
            try {
                delay(delayMs)

                val cars = repository.searchCars(currentQuery)

                if (version != searchVersion) {
                    return@launch
                }

                adapter.submitList(cars)

                progress.visibility = View.GONE

                countText.text =
                    "Найдено автомобилей: ${cars.size}" +
                            if (cars.size == 100) " (первые 100)" else ""

                recycler.visibility =
                    if (cars.isEmpty()) View.GONE else View.VISIBLE

                emptyText.visibility =
                    if (cars.isEmpty()) View.VISIBLE else View.GONE

                emptyText.text =
                    if (currentQuery.isBlank()) {
                        "В каталоге пока нет автомобилей"
                    } else {
                        "По вашему запросу ничего не найдено"
                    }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                if (version != searchVersion) {
                    return@launch
                }

                Log.e(
                    "DriveNextSearch",
                    "Ошибка поиска автомобилей",
                    e
                )

                progress.visibility = View.GONE
                recycler.visibility = View.GONE
                emptyText.visibility = View.GONE
                errorContainer.visibility = View.VISIBLE

                errorText.text =
                    "Не удалось выполнить поиск. " +
                            "Проверьте подключение и повторите."
            }
        }
    }

    private fun openDetails(car: Car) {
        val intent = Intent(
            this,
            CarDetailsActivity::class.java
        )

        intent.putExtra(
            CarDetailsActivity.EXTRA_CAR_ID,
            car.id
        )

        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()

        if (hasResumed) {
            scheduleSearch(currentQuery, 0)
        }

        hasResumed = true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("query", currentQuery)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        searchJob?.cancel()
        recycler.adapter = null
        super.onDestroy()
    }
}
