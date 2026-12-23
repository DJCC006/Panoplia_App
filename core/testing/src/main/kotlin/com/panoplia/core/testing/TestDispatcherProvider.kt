package com.panoplia.core.testing

import com.panoplia.core.common.DispatcherProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Ejecuta todo en el mismo hilo de la prueba (por defecto, sin despachar). */
class TestDispatcherProvider(dispatcher: CoroutineDispatcher = Dispatchers.Unconfined) : DispatcherProvider {
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}
