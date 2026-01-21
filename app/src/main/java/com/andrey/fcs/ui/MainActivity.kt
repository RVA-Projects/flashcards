package com.andrey.fcs.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.andrey.fcs.databinding.ActivityMainBinding
import com.andrey.fcs.data.PrefsManager
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrefsManager

    private val csvPickerLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->

        println("URI recibido: $uri")   // DEBUG IMPORTANTE

        if (uri != null) {

            val path = copyCsvToInternalStorage(uri)

            if (path != null) {
                val fileName = path.substringAfterLast("/")

                val file = File(path)
                if (file.exists()) {
                    println("✅ Archivo copiado correctamente: $fileName")
                } else {
                    println("❌ El archivo NO se copió: $fileName")
                }

                prefs.addFileToFolder("General", fileName)

                loadFolders()
                binding.recyclerFolders.adapter?.notifyDataSetChanged()

            } else {
                println("❌ Error al copiar el archivo")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PrefsManager(this)

        prefs.ensureDefaultFolders()
        prefs.ensureDefaultFavorites()

        binding.recyclerFolders.layoutManager =
            androidx.recyclerview.widget.LinearLayoutManager(this)

        binding.btnImportCsv.setOnClickListener {
            csvPickerLauncher.launch("text/*")
        }

        loadFolders()
    }

    // ---------------------------------------------------------
    // COPIAR ARCHIVO CSV (VERSIÓN CORRECTA)
    // ---------------------------------------------------------
    private fun copyCsvToInternalStorage(uri: android.net.Uri): String? {
        return try {
            val inputStream = contentResolver.openInputStream(uri) ?: return null

            // Nombre REAL y LIMPIO del archivo
            val fileName = (getFileName(uri) ?: "import.csv").substringAfterLast("/")

            val destFile = File(filesDir, fileName)

            inputStream.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            destFile.absolutePath

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ---------------------------------------------------------
    // OBTENER NOMBRE REAL DEL ARCHIVO (NECESARIO)
    // ---------------------------------------------------------
    private fun getFileName(uri: android.net.Uri): String? {
        var name: String? = null
        val cursor = contentResolver.query(uri, null, null, null, null)

        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    name = it.getString(index)
                }
            }
        }

        return name
    }

    // ---------------------------------------------------------
    // CARGAR CARPETAS
    // ---------------------------------------------------------
    private fun loadFolders() {
        val foldersJson = prefs.getFolders()
        val folderNames = foldersJson.keys().asSequence().toList()

        val adapter = FolderAdapter(folderNames) { folderName ->
            val intent = android.content.Intent(this, FolderActivity::class.java)
            intent.putExtra("folderName", folderName)
            startActivity(intent)
        }

        binding.recyclerFolders.adapter = adapter
    }
}
