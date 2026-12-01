package com.crossdrivemissions.crossdrive.networking

import okhttp3.Call
import okhttp3.Callback
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okio.Timeout

internal class FakeCancellableCall(
    private val request: Request,
    private val onEnqueue: () -> Unit,
    private val onCancel: () -> Unit,
) : Call {
    private var cancelled = false
    private var executed = false

    override fun request(): Request = request

    override fun execute(): Response =
        Response
            .Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .build()

    override fun enqueue(responseCallback: Callback) {
        executed = true
        onEnqueue()
    }

    override fun cancel() {
        cancelled = true
        onCancel()
    }

    override fun isExecuted(): Boolean = executed

    override fun isCanceled(): Boolean = cancelled

    override fun timeout(): Timeout = Timeout.NONE

    override fun clone(): Call = FakeCancellableCall(request, onEnqueue, onCancel)
}
