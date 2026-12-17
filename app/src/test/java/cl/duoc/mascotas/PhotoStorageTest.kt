package cl.duoc.mascotas

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import cl.duoc.mascotas.repository.PhotoStorage
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = android.app.Application::class)
class PhotoStorageTest {
    private val context
        get() = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun validatesAndImportsPrivatePhoto() = runBlocking {
        // En Windows el FileProvider de Robolectric no reconoce las rutas con barra inversa.
        // Verificamos los archivos aquí y el proveedor real en el emulador.
        lateinit var privateFile: File
        val storage =
            PhotoStorage(context) {
                privateFile = it
                Uri.fromFile(it)
            }
        val source = File(context.cacheDir, "sample.png")
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = Uri.fromFile(source)
        assertEquals(uri.toString(), storage.validateCapture(uri))
        val imported = storage.importImage(uri)
        assertTrue(privateFile.exists())
        assertArrayEquals(source.readBytes(), privateFile.readBytes())
        assertNotEquals(uri.toString(), imported)
        val capture = storage.createCapture()
        assertTrue(capture.toString().contains("camera_"))
        storage.discardCapture(capture.toString())
    }

    @Test
    fun rejectsUnreadableImage() = runBlocking {
        val file = File(context.cacheDir, "empty.jpg")
        file.writeBytes(byteArrayOf())
        val error =
            runCatching { PhotoStorage(context).importImage(Uri.fromFile(file)) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
