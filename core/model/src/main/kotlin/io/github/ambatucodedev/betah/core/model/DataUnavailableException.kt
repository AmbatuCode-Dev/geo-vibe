package io.github.ambatucodedev.betah.core.model

/** The bundled data could not be read. Calling again retries loading it. */
class DataUnavailableException(message: String, cause: Throwable? = null) :
    Exception(message, cause)
