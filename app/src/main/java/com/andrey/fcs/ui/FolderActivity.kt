package com.andrey.fcs.ui

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.content.Intent
import androidx.recyclerview.widget.LinearLayoutManager
import android.graphics.Color
import android.widget.TextView
import com.andrey.fcs.databinding.ActivityFolderBinding
import com.andrey.fcs.data.PrefsManager

class FolderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFolderBinding
    private lateinit var prefs: PrefsManager
    private lateinit var folderName: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        println("🟦 FolderActivity → onCreate()")

        binding = ActivityFolderBinding.inflate(layoutInflater)
        setContentView(binding.root)



        prefs = PrefsManager(this)

        folderName = intent.getStringExtra("folderName") ?: "???"
        println("🟦 FolderActivity → folderName recibido = $folderName")

        binding.txtFolderTitle.text = "Carpeta: $folderName"

        // Forzar layout manager
        binding.recyclerFiles.layoutManager = LinearLayoutManager(this)

        loadFiles()
    }

    private fun loadFiles() {
        println("🟩 FolderActivity → loadFiles()")

        val folders = prefs.getFolders()
        println("🟩 JSON completo: $folders")

        if (!folders.has(folderName)) {
            println("❌ ERROR: JSON NO contiene la carpeta $folderName")
            binding.txtFolderTitle.text = "ERROR: Carpeta no encontrada"
            return
        }

        val array = folders.getJSONArray(folderName)
        println("🟩 JSONArray de $folderName = $array")

        val files = mutableListOf<String>()
        for (i in 0 until array.length()) {
            files.add(array.getString(i))
        }

        println("🟩 Lista final de archivos = $files")

        // Mostrar número de archivos en pantalla
        val debugText = TextView(this).apply {
            text = "DEBUG: ${files.size} archivos"
            textSize = 20f
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.YELLOW)
        }
        binding.root.addView(debugText)

        if (files.isEmpty()) {
            println("⚠ No hay archivos en esta carpeta")
            return
        }

        val adapter = FileAdapter(files) { fileName ->
            println("🟧 Pulsado archivo: $fileName")

            val path = "${filesDir.path}/$fileName"
            println("🟧 Ruta construida: $path")

            val intent = Intent(this, FlashcardActivity::class.java)
            intent.putExtra("filePath", path)
            intent.putExtra("folderName", folderName)
            intent.putExtra("fileName", fileName)
            startActivity(intent)
        }

        println("🟩 Asignando adapter al RecyclerView…")
        binding.recyclerFiles.adapter = adapter
        println("🟩 Adapter asignado correctamente")
    }
}
