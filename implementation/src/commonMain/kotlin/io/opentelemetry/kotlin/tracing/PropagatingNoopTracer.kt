package io.opentelemetry.kotlin.tracing

import io.opentelemetry.kotlin.context.Context
import io.opentelemetry.kotlin.error.SdkErrorHandler
import io.opentelemetry.kotlin.error.sdkGuardOrDefault

/**
 * A tracer that never records. It returns a non-recording span that carries the [SpanContext] of the
 * parent. A parent span that is already non-recording is returned as is.
 *
 * https://opentelemetry.io/docs/specs/otel/trace/api/#behavior-of-the-api-in-the-absence-of-an-installed-sdk
 */
internal class PropagatingNoopTracer(
    private val sdkErrorHandler: SdkErrorHandler,
) : Tracer {

    private val root = Context.root()
    private val invalidSpanContext = SpanContext.invalid
    private val invalidSpan = Span.nonRecording(invalidSpanContext)

    override fun enabled(): Boolean = false

    override fun startSpan(
        name: String,
        parentContext: Context?,
        spanKind: SpanKind,
        startTimestamp: Long,
        spanType: String?,
        action: (SpanCreationAction.() -> Unit)?
    ): Span =
        sdkErrorHandler.sdkGuardOrDefault(invalidSpan, "Tracer.startSpan failed") {
            val ctx = parentContext ?: Context.current()
            if (ctx == root) {
                return@sdkGuardOrDefault invalidSpan
            }
            val parentSpan = Span.fromContext(ctx)
            val parentSpanContext = parentSpan.spanContext
            when {
                !parentSpanContext.isValid -> invalidSpan
                // A parent that is already non-recording is returned as is, without allocating.
                !parentSpan.isRecording() -> parentSpan
                else -> Span.nonRecording(parentSpanContext)
            }
        }
}
