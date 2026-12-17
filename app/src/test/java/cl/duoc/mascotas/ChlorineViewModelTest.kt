package cl.duoc.mascotas

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import cl.duoc.mascotas.data.*
import cl.duoc.mascotas.model.*
import cl.duoc.mascotas.viewmodel.ChlorineViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = android.app.Application::class)
@OptIn(ExperimentalCoroutinesApi::class)
class ChlorineViewModelTest {
    private val api = DemoApi()
    private val dao = MemoryDao()
    private val form = Credentials("ana@chloro.test", "abcdefgh", "Ana", "a".repeat(24))
    private val context
        get() = ApplicationProvider.getApplicationContext<Context>()

    private lateinit var vm: ChlorineViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        vm = ChlorineViewModel(context, ChlorineRepository(dao, api), api, api)
    }

    @After
    fun finish() {
        Dispatchers.resetMain()
    }

    private suspend fun idle() {
        withTimeout(10000) { vm.busy.first { !it } }
    }

    private suspend fun signIn(mode: Mode = Mode.LOGIN) {
        vm.authenticate(mode, form)
        idle()
        assertTrue(vm.message.value, vm.connected.value)
        withTimeout(10000) { vm.ranges.filterNotNull().first() }
    }

    @Test
    fun fullControlCycle() = runBlocking {
        signIn()
        assertTrue(vm.weather.value.contains("17"))
        vm.now()
        vm.save { fail() }
        assertTrue("point" in vm.errors.value)
        vm.selected.value = 0
        vm.value.value = "0,4"
        vm.photo.value = "content://demo"
        var done = false
        vm.save { done = true }
        idle()
        assertTrue(done)
        val m = vm.measurements.value.single()
        assertEquals(-12L, m.id)
        assertEquals("NORMAL", m.status)
        vm.edit(m)
        assertEquals(0, vm.selected.value)
        vm.value.value = "1.5"
        vm.save {}
        idle()
        assertEquals("CRÍTICO", dao.rows.value.single().status)
        vm.addAction(m.id, " ", false)
        assertTrue(vm.message.value!!.contains("500"))
        vm.addAction(m.id, "Revisado", true)
        idle()
        assertTrue(vm.actions.value.single().resolved)
        assertTrue(vm.openAlerts(vm.measurements.value, vm.actions.value).isEmpty())
        assertEquals(1, vm.openAlerts(vm.measurements.value, emptyList()).size)
        assertEquals("content://demo", dao.rows.value.single().photoUri)
        vm.delete(m.id) {}
        idle()
        assertTrue(dao.rows.value.isEmpty())
        vm.simulate {}
        idle()
        assertEquals("Simulación", dao.rows.value.single().source)
    }

    @Test
    fun accountsAndConfiguration() = runBlocking {
        vm.authenticate(Mode.LOGIN, form.copy(email = ""))
        assertNull(vm.session.value)
        signIn(Mode.REGISTER)
        vm.profile(" ")
        assertTrue(vm.message.value!!.contains("nombre"))
        vm.profile("Andrea")
        idle()
        assertEquals("Andrea", vm.session.value!!.name)
        vm.saveRanges(listOf("1", "1", "2", "3"))
        assertTrue(vm.message.value!!.contains("Orden"))
        vm.saveRanges(listOf("0", "0.2", "0.6", "1"))
        idle()
        assertEquals(0.6, api.values.normalHigh, 0.0)
        vm.logout()
        idle()
        assertNull(vm.session.value)
        signIn(Mode.RECOVER)
        vm.logout()
        idle()
        vm.cache()
        assertEquals("LOCAL", vm.session.value!!.role)
    }

    @Test
    fun networkAndUnexpectedErrorsKeepCache() = runBlocking {
        api.invalid = true
        vm.authenticate(Mode.LOGIN, form)
        idle()
        assertNotNull(vm.message.value)
        api.invalid = false
        signIn()
        vm.simulate {}
        idle()
        api.offline = true
        vm.refresh()
        idle()
        assertFalse(vm.connected.value)
        assertEquals(1, dao.rows.value.size)
        assertTrue(vm.weather.value.contains("no disponible"))
        vm.logout()
        idle()
        assertNull(vm.session.value)
    }

    @Test
    fun roomReopenAndCascade() = runBlocking {
        val file = "chloro-test.db"
        fun open() = Room.databaseBuilder(context, ChlorineDatabase::class.java, file).build()
        var db = open()
        try {
            val r = ChlorineRepository(db.dao(), api)
            val m = Measurement(0, "F", "A", "P", 1.4, "2025-10-03 12:00", "CRÍTICO", "demo")
            db.dao().put(m.copy(id = 9))
            val saved = r.save("token", m, "request")
            r.addAction("token", saved.id, "Revisión", true, "note")
            db.close()
            db = open()
            assertEquals(2, db.dao().observe().first().size)
            assertTrue(db.dao().actions().first().single().resolved)
            db.dao().delete(saved.id)
            assertTrue(db.dao().actions().first().isEmpty())
            assertEquals(9L, db.dao().observe().first().single().id)
        } finally {
            db.close()
            context.deleteDatabase(file)
        }
        Unit
    }
}
