package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class GalleryPhotoManager(
    private val context: Context,
)
{
    fun importGalleryPhoto(uri: Uri, currentTheme: WidgetTheme): WidgetTheme
    {
        val directory = File(context.filesDir, "theme")
        if (!directory.exists() && !directory.mkdirs())
        {
            throw IOException("Could not create photo storage")
        }
        val suffix = System.currentTimeMillis().toString()
        val photo = File(directory, "gallery_$suffix.source")
        val widgetPhoto = File(directory, "widget_$suffix.jpg")
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Could not read the selected photo")
        try
        {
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
        }
        catch (error: IOException)
        {
            photo.delete()
            throw error
        }
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeFile(photo.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0)
        {
            photo.delete()
            throw IOException("The selected file is not a supported image")
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1080 || bounds.outHeight / sampleSize > 1080)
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
        val palette: ThemePalette
        try
        {
            palette = ThemeCatalog.photoPaletteFromBitmap(bitmap)
            FileOutputStream(widgetPhoto).use(
                {
                    output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output))
                    {
                        throw IOException("Could not create the widget photo")
                    }
                },
            )
        }
        catch (error: IOException)
        {
            photo.delete()
            widgetPhoto.delete()
            throw error
        }
        finally
        {
            bitmap.recycle()
        }
        return WidgetTheme(
            themeId = WidgetTheme.GALLERY_THEME_ID,
            palette = palette,
            photoPath = photo.absolutePath,
            widgetPhotoPath = widgetPhoto.absolutePath,
            scrimOpacity = currentTheme.scrimOpacity,
            blurRadius = currentTheme.blurRadius,
        )
    }

    fun deleteUnusedPhotos(
        activeTheme: WidgetTheme,
        savedTheme: WidgetTheme,
        draftPhotoFiles: Collection<String>,
    )
    {
        val activePaths = listOfNotNull(activeTheme.photoPath, activeTheme.widgetPhotoPath).toSet()
        val storedPaths = listOfNotNull(savedTheme.photoPath, savedTheme.widgetPhotoPath)
        val unusedPaths = (storedPaths + draftPhotoFiles).distinct().filterNot(
            {
                it in activePaths
            },
        )
        for (path in unusedPaths)
        {
            try
            {
                deleteThemePhoto(path)
            }
            catch (error: IOException)
            {
                Log.e(TAG, "Could not delete an unused theme photo", error)
            }
        }
    }

    fun discardDraftPhotos(draftPhotoFiles: MutableCollection<String>)
    {
        for (path in draftPhotoFiles)
        {
            try
            {
                deleteThemePhoto(path)
            }
            catch (error: IOException)
            {
                Log.e(TAG, "Could not discard a temporary theme photo", error)
            }
        }
        draftPhotoFiles.clear()
    }

    fun deleteThemePhoto(path: String)
    {
        val directory = File(context.filesDir, "theme").canonicalFile
        val file = File(path).canonicalFile
        if (file.parentFile != directory)
        {
            throw IOException("Theme photo is outside the theme directory")
        }
        if (file.exists() && !file.delete())
        {
            throw IOException("Could not delete a theme photo")
        }
    }

    companion object
    {
        private const val TAG = "GalleryPhotoManager"
    }
}
