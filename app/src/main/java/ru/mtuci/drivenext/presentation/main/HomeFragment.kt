package ru.mtuci.drivenext.presentation.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import ru.mtuci.drivenext.CarDetailsActivity
import ru.mtuci.drivenext.SearchResultsActivity

import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.google.android.material.button.MaterialButton

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.data.model.Car
import ru.mtuci.drivenext.data.repository.CarRepository

class HomeFragment : Fragment() {

    private val repository = CarRepository()

    private var allCars: List<Car> = emptyList()

    private lateinit var adapter: CarAdapter
    private lateinit var searchView: SearchView

    private lateinit var progress: ProgressBar
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var errorContainer: View
    private lateinit var errorText: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_home,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        searchView = view.findViewById(R.id.carSearchView)
        progress = view.findViewById(R.id.carsProgress)
        recyclerView = view.findViewById(R.id.carsRecyclerView)
        emptyText = view.findViewById(R.id.carsEmptyText)

        errorContainer =
            view.findViewById(R.id.carsErrorContainer)

        errorText = view.findViewById(R.id.carsErrorText)

        val retryButton =
            view.findViewById<MaterialButton>(
                R.id.carsRetryButton
            )


        adapter = CarAdapter(
            onDetailsClick = { car ->
                openCarDetails(car)
            },
            onBookClick = { car ->
                openCarDetails(car)
            }
        )

        recyclerView.layoutManager =
            LinearLayoutManager(requireContext())

        recyclerView.adapter = adapter

        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {

                override fun onQueryTextSubmit(
                    query: String?
                ): Boolean {

                    val intent = Intent(
                        requireContext(),
                        SearchResultsActivity::class.java
                    )

                    intent.putExtra(
                        SearchResultsActivity.EXTRA_QUERY,
                        query.orEmpty().trim()
                    )

                    searchView.clearFocus()
                    startActivity(intent)

                    return true
                }


                override fun onQueryTextChange(
                    newText: String?
                ): Boolean {
                    filterCars(newText.orEmpty())
                    return true
                }
            }
        )

        retryButton.setOnClickListener {
            loadCars()
        }

        loadCars()
    }

    private fun loadCars() {

        progress.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE
        emptyText.visibility = View.GONE
        errorContainer.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {

            try {
                allCars = repository.getAvailableCars()

                progress.visibility = View.GONE

                filterCars(
                    searchView.query.toString()
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                progress.visibility = View.GONE
                recyclerView.visibility = View.GONE
                emptyText.visibility = View.GONE
                errorContainer.visibility = View.VISIBLE

                errorText.text =
                    "Не удалось загрузить данные. " +
                            "Попробуйте снова."
            }
        }
    }

    private fun filterCars(query: String) {

        val normalizedQuery = query.trim()

        val filteredCars = allCars.filter { car ->

            car.brand.contains(
                normalizedQuery,
                ignoreCase = true
            ) || car.model.contains(
                normalizedQuery,
                ignoreCase = true
            )
        }

        adapter.submitList(filteredCars)

        if (filteredCars.isEmpty()) {

            recyclerView.visibility = View.GONE
            emptyText.visibility = View.VISIBLE

            emptyText.text =
                if (normalizedQuery.isBlank()) {
                    "Автомобилей пока нет"
                } else {
                    "По вашему запросу ничего не найдено"
                }

        } else {

            emptyText.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    private fun openCarDetails(car: Car) {
        val intent = Intent(
            requireContext(),
            CarDetailsActivity::class.java
        )

        intent.putExtra(
            CarDetailsActivity.EXTRA_CAR_ID,
            car.id
        )

        startActivity(intent)
    }

    override fun onDestroyView() {
        recyclerView.adapter = null
        super.onDestroyView()
    }
}
