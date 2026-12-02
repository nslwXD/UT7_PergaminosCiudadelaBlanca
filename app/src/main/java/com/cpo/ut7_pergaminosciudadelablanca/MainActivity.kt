package com.cpo.ut7_pergaminosciudadelablanca

import android.content.Context
import android.os.Bundle
import android.os.Environment
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var etNombre: EditText
    private lateinit var etContenido: EditText
    private lateinit var btnGuardarInterno: Button
    private lateinit var btnLeerInterno: Button
    private lateinit var btnGuardarExterno: Button
    private lateinit var btnLeerExterno: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etNombre = findViewById(R.id.etNombrePergamino)
        etContenido = findViewById(R.id.etContenidoPergamino)
        btnGuardarInterno = findViewById(R.id.btnGuardarInterno)
        btnLeerInterno = findViewById(R.id.btnLeerInterno)
        btnGuardarExterno = findViewById(R.id.btnGuardarExterno)
        btnLeerExterno = findViewById(R.id.btnLeerExterno)

        // 1. ESCRITURA INTERNA (bóveda privada: data/data/<paquete>/files)
        btnGuardarInterno.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val texto = etContenido.text.toString()

            // Validación defensiva
            if (nombre.isEmpty()) { etNombre.error = "Nombre del pergamino obligatorio"; return@setOnClickListener }
            if (texto.isBlank()) { etContenido.error = "El pergamino está vacío"; return@setOnClickListener }

            try {
                // MODE_PRIVATE: solo nuestra app puede acceder y se borra al desinstalar
                openFileOutput(nombre, Context.MODE_PRIVATE).use { flujoSalida ->
                    flujoSalida.write(texto.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(this, "Crónica sellada en la bóveda interna", Toast.LENGTH_SHORT).show()
                limpiarCampos()
            } catch (e: Exception) {
                Toast.makeText(this, "Error al escribir en memoria interna: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        // 2. LECTURA INTERNA
        btnLeerInterno.setOnClickListener {
            val nombre = etNombre.text.toString().trim()

            if (nombre.isEmpty()) { etNombre.error = "Indica el pergamino a leer"; return@setOnClickListener }

            try {
                // .use cierra el buffer aunque se produzca un error
                val textoLeido = openFileInput(nombre).bufferedReader(Charsets.UTF_8).use { lector ->
                    lector.readText()
                }
                etContenido.setText(textoLeido)
                Toast.makeText(this, "Crónica interna recuperada", Toast.LENGTH_SHORT).show()
            } catch (e: FileNotFoundException) {
                etNombre.error = "El pergamino no existe en la bóveda interna"
                Toast.makeText(this, "Fichero interno no encontrado", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Error de E/S: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        // 3. ESCRITURA EXTERNA PRIVADA (Android/data/<paquete>/files/Documents)
        btnGuardarExterno.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val texto = etContenido.text.toString()

            // Comprobamos que el soporte está montado antes de escribir
            if (!esAlmacenamientoExternoEscribible()) {
                Toast.makeText(this, "Error: El almacenamiento externo no está montado", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (nombre.isEmpty()) { etNombre.error = "Nombre del mapa obligatorio"; return@setOnClickListener }
            if (texto.isBlank()) { etContenido.error = "El mapa está vacío"; return@setOnClickListener }

            try {
                val directorio = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                if (directorio == null) {
                    Toast.makeText(this, "Directorio de documentos no disponible", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (!directorio.exists()) directorio.mkdirs()

                val archivo = File(directorio, nombre)
                FileOutputStream(archivo).use { flujoSalida ->
                    flujoSalida.write(texto.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(this, "Mapa guardado en Android/data/.../Documents/", Toast.LENGTH_SHORT).show()
                limpiarCampos()
            } catch (e: Exception) {
                Toast.makeText(this, "Error al escribir en memoria externa: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        // 4. LECTURA EXTERNA PRIVADA
        btnLeerExterno.setOnClickListener {
            val nombre = etNombre.text.toString().trim()

            // Comprobamos que el soporte se puede leer
            if (!esAlmacenamientoExternoLeible()) {
                Toast.makeText(this, "Error: Soporte no disponible para lectura", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (nombre.isEmpty()) { etNombre.error = "Indica el mapa a consultar"; return@setOnClickListener }

            try {
                val directorio = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                val archivo = File(directorio, nombre)

                if (!archivo.exists()) throw FileNotFoundException(archivo.absolutePath)

                val textoLeido = archivo.inputStream().bufferedReader(Charsets.UTF_8).use { lector ->
                    lector.readText()
                }
                etContenido.setText(textoLeido)
                Toast.makeText(this, "Mapa de campaña cargado", Toast.LENGTH_SHORT).show()
            } catch (e: FileNotFoundException) {
                etNombre.error = "El mapa no existe en el directorio externo"
                Toast.makeText(this, "Fichero externo no encontrado", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Error de E/S: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun esAlmacenamientoExternoEscribible(): Boolean {
        val estado = Environment.getExternalStorageState()
        return Environment.MEDIA_MOUNTED == estado
    }

    private fun esAlmacenamientoExternoLeible(): Boolean {
        val estado = Environment.getExternalStorageState()
        return Environment.MEDIA_MOUNTED == estado || Environment.MEDIA_MOUNTED_READ_ONLY == estado
    }

    private fun limpiarCampos() {
        etNombre.text.clear()
        etContenido.text.clear()
    }
}
