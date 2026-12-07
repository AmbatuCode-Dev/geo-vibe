package io.github.ambatucodedev.betah.core.data.bundle

import android.content.res.AssetManager
import io.github.ambatucodedev.betah.core.model.DataUnavailableException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Reads the raw text of `bundle.json`. */
fun interface BundleReader {
    fun read(): String
}

/** Reads the bundle from the APK assets. */
class AssetBundleReader(private val assets: AssetManager, private val path: String = PATH) :
    BundleReader {
    override fun read(): String = assets.open(path).bufferedReader().use { it.readText() }

    companion object {
        const val PATH = "bundle/bundle.json"
    }
}

/**
 * Loads the bundle once and keeps it in memory. A failed load is not cached, so the next call
 * retries it (PRD 6, "Data bundel rusak").
 */
class CatalogRepository(
    private val reader: BundleReader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val mutex = Mutex()
    private var cached: Catalog? = null

    /** @throws DataUnavailableException when the bundle cannot be read or is broken. */
    internal suspend fun catalog(): Catalog = mutex.withLock {
        cached ?: load().also { cached = it }
    }

    /** The version of the loaded data, for the About screen. */
    suspend fun dataVersion(): String = catalog().dataVersion

    private suspend fun load(): Catalog = withContext(ioDispatcher) {
        try {
            BundleParser.parse(reader.read())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw DataUnavailableException("bundled data could not be read", e)
        }
    }
}
