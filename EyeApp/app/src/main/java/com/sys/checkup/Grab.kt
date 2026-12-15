package com.sys.checkup

import android.content.Context
import android.os.Build
import android.provider.ContactsContract
import android.telephony.TelephonyManager

object Grab {

    fun device(c: Context): String {
        val tm = runCatching { c.getSystemService(TelephonyManager::class.java) }.getOrNull()
        return buildString {
            appendLine(Build.MANUFACTURER + " " + Build.MODEL)
            appendLine("Android " + Build.VERSION.RELEASE + " / SDK " + Build.VERSION.SDK_INT)
            appendLine("carrier: " + (tm?.networkOperatorName ?: "?"))
        }
    }

    fun contacts(c: Context): String = buildString {
        runCatching {
            c.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null, null, null, null
            )?.use { r ->
                while (r.moveToNext()) {
                    val n = r.getString(
                        r.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                    val p = r.getString(
                        r.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                    appendLine(n + " | " + p)
                }
            }
        }
    }
}
