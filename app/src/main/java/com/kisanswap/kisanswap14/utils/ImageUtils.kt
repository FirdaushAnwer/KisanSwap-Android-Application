package com.kisanswap.kisanswap14.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object ImageUtils {
    fun compressImage(context: Context, uri: Uri): Uri {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream)
        
        val compressedFile = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
        val outputStream = FileOutputStream(compressedFile)
        
        // Compress to 70% quality
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
        
        outputStream.flush()
        outputStream.close()
        inputStream?.close()
        
        return Uri.fromFile(compressedFile)
    }
}
