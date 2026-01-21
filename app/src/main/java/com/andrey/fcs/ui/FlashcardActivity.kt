package com.andrey.fcs.ui

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.MotionEvent
import com.andrey.fcs.databinding.ActivityFlashcardBinding
import com.andrey.fcs.data.PrefsManager
import com.opencsv.CSVReader
import java.io.FileReader

class FlashcardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFlashcardBinding
    private lateinit var prefs: PrefsManager

    private var flashcards = listOf<Pair<String, String>>()
    private var currentIndex = 0
    private var showingAnswer = false

    private lateinit var folderName: String
    private lateinit var fileName: String

    // modos
    private var onlyFavoritesMode = false
    private var randomMode = false
    private var randomOrder = mutableListOf<Int>()

    // para swipe manual
    private var downX: Float = 0f
    private val SWIPE_THRESHOLD = 120f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityFlashcardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PrefsManager(this)

        val filePath = intent.getStringExtra("filePath") ?: return
        folderName = intent.getStringExtra("folderName") ?: ""
        fileName = intent.getStringExtra("fileName") ?: ""

        flashcards = readCsv(filePath)

        setupListeners()
        showCard()
    }

    // ---------------------------------------------------------
    // LISTENERS
    // ---------------------------------------------------------
    private fun setupListeners() {

        // Swipe manual sobre la tarjeta
        binding.cardContainer.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    false
                }
                MotionEvent.ACTION_UP -> {
                    val diffX = event.x - downX

                    if (kotlin.math.abs(diffX) > SWIPE_THRESHOLD) {
                        if (diffX > 0) goPrev() else goNext()
                        true
                    } else false
                }
                else -> false
            }
        }


        // Flip al tocar
        binding.cardContainer.setOnClickListener {
            showingAnswer = !showingAnswer
            flipCard()
        }

        binding.btnNext.setOnClickListener { goNext() }
        binding.btnPrev.setOnClickListener { goPrev() }

        binding.btnFav.setOnClickListener {
            toggleFavorite()
            showCard()
        }

        binding.btnModeFavs.setOnClickListener {
            onlyFavoritesMode = !onlyFavoritesMode
            currentIndex = 0
            showCard()
        }

        binding.btnModeRandom.setOnClickListener {
            randomMode = !randomMode
            if (randomMode) {
                randomOrder = (flashcards.indices).shuffled().toMutableList()
                currentIndex = 0
            }
            showCard()
        }

        binding.btnSearch.setOnClickListener {
            val edit = android.widget.EditText(this).apply {
                hint = "Número de tarjeta"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setTextColor(android.graphics.Color.WHITE)
            }

            android.app.AlertDialog.Builder(this)
                .setTitle("Ir a tarjeta")
                .setView(edit)
                .setPositiveButton("Ir") { _, _ ->
                    val input = edit.text.toString().toIntOrNull()
                    if (input != null) {
                        jumpToCard(input - 1)
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

    }

    // ---------------------------------------------------------
    // NAVEGACIÓN ENTRE TARJETAS
    // ---------------------------------------------------------
    private fun goNext() {
        val maxIndex = getActiveList().size - 1
        if (currentIndex < maxIndex) {
            currentIndex++
            showingAnswer = false
            animateCard(+1)
            showCard()
        }
    }

    private fun goPrev() {
        if (currentIndex > 0) {
            currentIndex--
            showingAnswer = false
            animateCard(-1)
            showCard()
        }
    }

    // ---------------------------------------------------------
    // LÓGICA DE MODOS
    // ---------------------------------------------------------
    private fun getActiveList(): List<Int> {
        val favorites = prefs.getFavoritesForFile(folderName, fileName)

        return when {
            onlyFavoritesMode -> favorites
            randomMode -> randomOrder
            else -> flashcards.indices.toList()
        }
    }

    private fun getCurrentRealIndex(): Int {
        val list = getActiveList()
        // por seguridad si algo raro pasa con índices
        if (list.isEmpty()) return 0
        return list[currentIndex.coerceIn(0, list.size - 1)]
    }

    // ---------------------------------------------------------
    // MOSTRAR TARJETA
    // ---------------------------------------------------------
    private fun showCard() {
        if (flashcards.isEmpty()) {
            binding.txtCounter.text = "0 / 0"
            binding.txtCard.text = "No hay tarjetas"
            binding.txtSideIndicator.text = ""
            return
        }

        val activeList = getActiveList()
        if (activeList.isEmpty()) {
            binding.txtCounter.text = "0 / 0"
            binding.txtCard.text = "No hay tarjetas en este modo"
            binding.txtSideIndicator.text = ""
            return
        }

        val realIndex = getCurrentRealIndex()
        val (q, a) = flashcards[realIndex]

        // Contador
        binding.txtCounter.text = "${currentIndex + 1} / ${activeList.size}"

        // Favoritos
        val favorites = prefs.getFavoritesForFile(folderName, fileName)
        val isFav = favorites.contains(realIndex)
        binding.btnFav.text = if (isFav) "\uD83D\uDCDD" else "⚠️"

        // Indicador de lado
        binding.txtSideIndicator.text = if (showingAnswer) "✅" else "❓"


        // Contenido de la tarjeta
        binding.txtCard.text = if (showingAnswer) a else q

        binding.txtModeIndicator.text =
            when {
                onlyFavoritesMode -> "Modo Repaso"
                randomMode -> "Modo Aleatorio"
                else -> ""
            }

    }


    // ---------------------------------------------------------
    // FAVORITOS
    // ---------------------------------------------------------
    private fun toggleFavorite() {
        val realIndex = getCurrentRealIndex()
        val favorites = prefs.getFavoritesForFile(folderName, fileName)

        if (favorites.contains(realIndex)) {
            prefs.removeFavorite(folderName, fileName, realIndex)
        } else {
            prefs.addFavorite(folderName, fileName, realIndex)
        }
    }

    // ---------------------------------------------------------
    // CSV
    // ---------------------------------------------------------
    private fun readCsv(path: String): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()

        try {
            val reader = CSVReader(FileReader(path))
            val rows = reader.readAll()

            for (row in rows) {
                if (row.size >= 2) list.add(row[0] to row[1])
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return list
    }

    // ---------------------------------------------------------
    // ANIMACIONES
    // ---------------------------------------------------------
    private fun animateCard(direction: Int) {
        val card = binding.cardContainer

        // direction = +1 → NEXT → desliza a la izquierda
        // direction = -1 → PREV → desliza a la derecha

        card.animate()
            .translationX(-direction * 300f)   // ← invertido aquí
            .alpha(0f)
            .setDuration(150)
            .withEndAction {
                card.translationX = direction * 300f   // ← invertido aquí
                card.animate()
                    .translationX(0f)
                    .alpha(1f)
                    .setDuration(150)
                    .start()
            }
            .start()
    }


    private fun flipCard() {
        val card = binding.txtCard

        card.animate()
            .rotationY(90f)
            .setDuration(150)
            .withEndAction {
                showCard()
                card.rotationY = -90f
                card.animate()
                    .rotationY(0f)
                    .setDuration(150)
                    .start()
            }
            .start()
    }
    private fun jumpToCard(index: Int) {
        val activeList = getActiveList()

        if (activeList.isEmpty()) return

        val maxIndex = activeList.size - 1
        currentIndex = index.coerceIn(0, maxIndex)

        showingAnswer = false
        showCard()
    }

}
