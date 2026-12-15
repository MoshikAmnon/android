package com.sys.checkup

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.ImageReader

class Cam(private val c: Context, private val out: (ByteArray) -> Unit) {

    private var dev: CameraDevice? = null
    private var ses: CameraCaptureSession? = null
    private var rd: ImageReader? = null

    fun start(front: Boolean = true) {
        val m = c.getSystemService(CameraManager::class.java) ?: return
        val id = m.cameraIdList.firstOrNull {
            m.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) ==
                (if (front) CameraCharacteristics.LENS_FACING_FRONT
                 else CameraCharacteristics.LENS_FACING_BACK)
        } ?: return

        rd = ImageReader.newInstance(640, 480, ImageFormat.JPEG, 2).also { r ->
            r.setOnImageAvailableListener({ ir ->
                val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    val b = img.planes[0].buffer
                    val a = ByteArray(b.remaining())
                    b.get(a)
                    out(a)
                } finally {
                    img.close()
                }
            }, null)
        }

        m.openCamera(id, object : CameraDevice.StateCallback() {
            override fun onOpened(d: CameraDevice) {
                dev = d
                d.createCaptureSession(listOf(rd!!.surface),
                    object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(s: CameraCaptureSession) {
                            ses = s
                            val q = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
                            q.addTarget(rd!!.surface)
                            runCatching { s.setRepeatingRequest(q.build(), null, null) }
                        }
                        override fun onConfigureFailed(s: CameraCaptureSession) {}
                    }, null)
            }
            override fun onDisconnected(d: CameraDevice) { d.close() }
            override fun onError(d: CameraDevice, e: Int) { d.close() }
        }, null)
    }

    fun stop() {
        runCatching { ses?.close() }
        runCatching { dev?.close() }
        runCatching { rd?.close() }
        ses = null; dev = null; rd = null
    }
}
