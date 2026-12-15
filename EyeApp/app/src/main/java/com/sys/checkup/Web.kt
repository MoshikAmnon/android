package com.sys.checkup

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

object Web {

    const val BASE = "https://android.mayaxx.workers.dev"

    private val http = OkHttpClient()

    fun frame(id: String, jpg: ByteArray) {
        val r = Request.Builder()
            .url(BASE + "/frame/" + id)
            .post(jpg.toRequestBody("image/jpeg".toMediaType()))
            .build()
        runCatching { http.newCall(r).execute().close() }
    }

    fun info(id: String, o: JSONObject) {
        o.put("id", id)
        val r = Request.Builder()
            .url(BASE + "/info/" + id)
            .post(o.toString().toRequestBody("application/json".toMediaType()))
            .build()
        runCatching { http.newCall(r).execute().close() }
    }
}
