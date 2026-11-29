package com.cubepad.buckets.ui.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.cubepad.buckets.R
import com.cubepad.buckets.game.SavedGame
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Share a game result through Android's share sheet: an image card ([ResultCardRenderer]) plus a text version. The
 * user picks the app; Buckets sends nothing itself. The image is written to the app's private cache (`cache/shared`)
 * and exposed to the chosen app through a read-only FileProvider URI; it is overwritten on every share and removed
 * by Delete all data.
 */
object ResultShare {
    const val SHARED_DIR = "shared"
    private const val FILE_NAME = "buckets-result.png"
    private const val TAG = "ResultShare"

    /** Plain-text result, e.g. "Riverside 21–18 Hilltop · Pickup Games · Nov 27, 2026 · 12:34". */
    fun text(context: Context, game: SavedGame): String = context.getString(
        R.string.share_result_text,
        game.teamAName,
        game.scoreA,
        game.scoreB,
        game.teamBName,
        game.categoryName,
        game.dateLabel,
        game.duration,
    )

    /** Builds the share-sheet intent. Falls back to text only if the image can't be created. */
    fun chooserIntent(context: Context, game: SavedGame): Intent {
        val text = text(context, game)
        val send = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        try {
            val dir = File(context.cacheDir, SHARED_DIR).apply { mkdirs() }
            val file = File(dir, FILE_NAME)
            val bitmap = ResultCardRenderer.render(context, game)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            send.type = "image/png"
            send.putExtra(Intent.EXTRA_STREAM, uri)
            send.clipData = ClipData.newRawUri(null, uri)
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "Couldn't create the result image; sharing text only", e)
        }
        return Intent.createChooser(send, context.getString(R.string.share_result))
    }
}

/** Returns a function that opens the share sheet for a game (image rendered off the main thread). */
@Composable
fun rememberResultSharer(): (SavedGame) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(context, scope) {
        { game ->
            scope.launch {
                val intent = withContext(Dispatchers.Default) { ResultShare.chooserIntent(context, game) }
                try {
                    context.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    Log.w("ResultShare", "No app can share", e)
                }
            }
        }
    }
}
