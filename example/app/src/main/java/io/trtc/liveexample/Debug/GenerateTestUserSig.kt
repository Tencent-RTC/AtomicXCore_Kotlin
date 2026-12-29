package io.trtc.liveexample.Debug

import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

// For local testing only. In production, request a UserSig from your server.
object GenerateTestUserSig {
    const val SDKAPPID = 0
    private const val SECRETKEY = ""
    private const val EXPIRE_SECONDS = 86400

    val isConfigured: Boolean
        get() = SDKAPPID > 0 && SECRETKEY.isNotBlank()

    fun genTestUserSig(userId: String): String {
        check(isConfigured)
        require(userId.isNotBlank())
        val now = System.currentTimeMillis() / 1000
        val content = "TLS.identifier:$userId\nTLS.sdkappid:$SDKAPPID\n" +
            "TLS.time:$now\nTLS.expire:$EXPIRE_SECONDS\n"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(SECRETKEY.toByteArray(), mac.algorithm))
        val signature = mac.doFinal(content.toByteArray())
        val payload = JSONObject()
            .put("TLS.ver", "2.0")
            .put("TLS.identifier", userId)
            .put("TLS.sdkappid", SDKAPPID)
            .put("TLS.time", now)
            .put("TLS.expire", EXPIRE_SECONDS)
            .put("TLS.sig", Base64.encodeToString(signature, Base64.NO_WRAP))
        val output = ByteArrayOutputStream()
        DeflaterOutputStream(output).use { it.write(payload.toString().toByteArray()) }
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
            .replace('+', '*').replace('/', '-').replace('=', '_')
    }
}
