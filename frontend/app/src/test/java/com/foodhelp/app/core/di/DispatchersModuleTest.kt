package com.foodhelp.app.core.di

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DispatchersModuleTest {
    @Test
    fun proveedoresDeDispatchersDevuelvenLosCorrespondientes() {
        assertEquals(Dispatchers.IO, DispatchersModule.provideIoDispatcher())
        assertEquals(Dispatchers.Default, DispatchersModule.provideDefaultDispatcher())
    }

    @Test
    fun scopeDeAplicacionUsaSupervisorJobYDispatcherPorDefecto() = runBlocking {
        val scope = DispatchersModule.provideApplicationScope(
            DispatchersModule.provideDefaultDispatcher()
        )
        val job = scope.coroutineContext[Job]
        val hijoTermino = CompletableDeferred<Unit>()

        assertTrue(scope.isActive)
        assertNotNull(job)
        assertEquals(Dispatchers.Default, scope.coroutineContext[CoroutineDispatcher])

        scope.launch {
            throw IllegalStateException("fallo de un hijo")
        }.invokeOnCompletion { hijoTermino.complete(Unit) }
        hijoTermino.await()

        assertTrue(scope.isActive)
        scope.cancel()
        assertFalse(scope.isActive)
    }
}
