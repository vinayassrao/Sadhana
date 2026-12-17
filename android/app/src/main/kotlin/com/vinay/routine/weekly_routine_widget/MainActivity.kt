package com.vinay.routine.weekly_routine_widget

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class MainActivity : FlutterActivity()
{
    private var methodChannel: MethodChannel? = null
    private var galleryPickerResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine)
    {
        super.configureFlutterEngine(flutterEngine)
        val channel = MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            SchemaKeys.NATIVE_CHANNEL,
        )
        channel.setMethodCallHandler(
            object : MethodChannel.MethodCallHandler
            {
                override fun onMethodCall(call: MethodCall, result: MethodChannel.Result)
                {
                    handleNativeCall(call, result)
                }
            },
        )
        methodChannel = channel
    }

    override fun cleanUpFlutterEngine(flutterEngine: FlutterEngine)
    {
        methodChannel?.setMethodCallHandler(null)
        methodChannel = null
        super.cleanUpFlutterEngine(flutterEngine)
    }

    private fun handleNativeCall(call: MethodCall, result: MethodChannel.Result)
    {
        when (call.method)
        {
            SchemaKeys.METHOD_RESCHEDULE ->
            {
                ReminderScheduler.rescheduleAll(applicationContext)
                result.success(null)
            }
            SchemaKeys.METHOD_REQUEST_PERMISSIONS ->
            {
                if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                )
                {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                }
                result.success(null)
            }
            SchemaKeys.METHOD_PICK_GALLERY_PHOTO ->
            {
                if (galleryPickerResult != null)
                {
                    result.error("picker_busy", "A photo picker is already open", null)
                    return
                }
                galleryPickerResult = result
                val picker = Intent(Intent.ACTION_OPEN_DOCUMENT)
                picker.addCategory(Intent.CATEGORY_OPENABLE)
                picker.type = "image/*"
                try
                {
                    @Suppress("DEPRECATION")
                    startActivityForResult(picker, REQ_GALLERY_PICK)
                }
                catch (error: ActivityNotFoundException)
                {
                    galleryPickerResult = null
                    result.error(
                        "photo_picker_unavailable",
                        error.message,
                        null,
                    )
                }
            }
            SchemaKeys.METHOD_DELETE_GALLERY_PHOTO ->
            {
                val args = call.arguments as? Map<*, *>
                val photoPath = args?.get("photoPath") as? String
                val widgetPhotoPath = args?.get("widgetPhotoPath") as? String
                if (photoPath == null || widgetPhotoPath == null)
                {
                    result.error("invalid_photo_paths", "Photo paths are required", null)
                    return
                }
                try
                {
                    deleteGalleryPhoto(photoPath, widgetPhotoPath)
                    result.success(null)
                }
                catch (error: Exception)
                {
                    result.error("photo_delete_failed", error.message, null)
                }
            }
            else ->
            {
                result.notImplemented()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?)
    {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_GALLERY_PICK)
        {
            finishGalleryPick(if (resultCode == RESULT_OK) data?.data else null)
        }
    }

    private fun finishGalleryPick(uri: Uri?)
    {
        val result = galleryPickerResult ?: return
        galleryPickerResult = null
        if (uri == null)
        {
            result.success(null)
            return
        }
        try
        {
            result.success(importGalleryPhoto(uri))
        }
        catch (error: Exception)
        {
            result.error("photo_import_failed", error.message, null)
        }
    }

    private fun importGalleryPhoto(uri: Uri): Map<String, String>
    {
        val directory = File(filesDir, "theme")
        if (!directory.exists() && !directory.mkdirs())
        {
            throw IOException("Could not create photo storage")
        }
        val suffix = System.currentTimeMillis().toString()
        val photo = File(directory, "gallery_$suffix.source")
        val widgetPhoto = File(directory, "widget_$suffix.jpg")
        val input = contentResolver.openInputStream(uri)
            ?: throw IOException("Could not read the selected photo")
        input.use(
            {
                source ->
                photo.outputStream().use(
                    {
                        target ->
                        source.copyTo(target)
                    },
                )
            },
        )

        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeFile(photo.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0)
        {
            photo.delete()
            throw IOException("The selected file is not a supported image")
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 640 ||
            bounds.outHeight / sampleSize > 640
        )
        {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options()
        options.inSampleSize = sampleSize
        val bitmap = BitmapFactory.decodeFile(photo.absolutePath, options)
        if (bitmap == null)
        {
            photo.delete()
            throw IOException("Could not decode the selected photo")
        }
        try
        {
            FileOutputStream(widgetPhoto).use(
                {
                    output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 86, output))
                    {
                        throw IOException("Could not create the widget photo")
                    }
                },
            )
        }
        finally
        {
            bitmap.recycle()
        }
        return mapOf(
            "photoPath" to photo.absolutePath,
            "widgetPhotoPath" to widgetPhoto.absolutePath,
        )
    }

    private fun deleteGalleryPhoto(photoPath: String, widgetPhotoPath: String)
    {
        val directory = File(filesDir, "theme").canonicalFile
        for (path in listOf(photoPath, widgetPhotoPath))
        {
            val file = File(path).canonicalFile
            if (file.parentFile != directory)
            {
                throw SecurityException("Photo path is outside app storage")
            }
            if (file.exists() && !file.delete())
            {
                throw IOException("Could not delete a stored photo")
            }
        }
    }

    companion object
    {
        private const val REQ_GALLERY_PICK = 204
    }
}
