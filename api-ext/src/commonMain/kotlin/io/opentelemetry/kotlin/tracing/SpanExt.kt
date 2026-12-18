package io.opentelemetry.kotlin.tracing

import io.opentelemetry.kotlin.ExperimentalApi
import io.opentelemetry.kotlin.ThreadSafe
import io.opentelemetry.kotlin.attributes.AttributesMutator
import io.opentelemetry.kotlin.safeExceptionAttributes

/**
 * Adds a link to the span that associates it with another [Span].
 */
@ExperimentalApi
@ThreadSafe
public fun Span.addLink(span: Span, attributes: (AttributesMutator.() -> Unit)? = null) {
    addLink(span.spanContext, attributes)
}

/**
 * Wraps the [action] with a span that automatically ends when the [action] completes. This
 * provides an alternative to manually ending spans. [action] must return the span
 * status. Return [StatusData.Unset] when the operation succeeds, which is what the
 * [OpenTelemetry specification](https://opentelemetry.io/docs/specs/otel/trace/api/#set-status)
 * recommends for instrumentation libraries. Return [StatusData.Ok] only when application code
 * wants to explicitly confirm success, because it is a final status that backends treat as
 * overriding any errors.
 *
 * If an exception is thrown it will be added to the span as an event and the status will be
 * set to [StatusData.Error] with a description of the throwable's message, if any. The span is
 * ended and the exception is then rethrown so the caller can react to it.
 */
@ExperimentalApi
public fun Span.wrapOperation(action: () -> StatusData) {
    try {
        setStatus(action())
    } catch (exc: Throwable) {
        val safeAttributes = safeExceptionAttributes(exc)
        addEvent("exception") {
            safeAttributes.stacktrace?.let { setStringAttribute("exception.stacktrace", it) }
            safeAttributes.message?.let { setStringAttribute("exception.message", it) }
            safeAttributes.type?.let { setStringAttribute("exception.type", it) }
        }
        setStatus(StatusData.Error(safeAttributes.message))
        throw exc
    } finally {
        end()
    }
}
