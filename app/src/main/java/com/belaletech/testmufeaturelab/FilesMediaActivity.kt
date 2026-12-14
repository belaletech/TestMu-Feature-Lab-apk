package com.belaletech.testmufeaturelab

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Size
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.util.Locale

/**
 * Lists every image, video, audio and document found on the device, newest first, with a thumbnail.
 * Tap a file to preview it (image, video, audio, PDF first page or text). Files uploaded with
 * TestMu AI uploadMedia show up here, so you can see on screen that the upload worked.
 */
class FilesMediaActivity : BaseActivity() {
    private data class Item(val name: String, val mime: String, val size: Long, val folder: String,
                            val uri: Uri, val added: Long, val kind: String)

    private lateinit var list: LinearLayout
    private lateinit var newest: TextView
    private lateinit var preview: LinearLayout
    private var player: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("Files & Media",
            "TestMu AI capability: uploadMedia (up to 10 lt:// ids). Images and videos land in the Gallery " +
                "(Pictures, Movies, DCIM), other files in Download. Everything found is listed below. Tap one to open it.",
            "Not scanned yet")
        newest = row("files_newest", "Newest files", "-")
        preview = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        extra.addView(preview)
        extra.addView(list)
        button("btn_scan_files", "Scan device files") { if (hasReadPermission()) scan() }
        button("btn_pick_file", "Open a file with the system picker") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            }, PICK)
        }
        if (Build.VERSION.SDK_INT >= 30) {
            button("btn_all_files_access", "Allow all-files access (to see documents)") {
                startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
        if (hasReadPermission()) scan()
    }

    override fun onResume() {
        super.onResume()
        if (::list.isInitialized && list.childCount > 0) scan()
    }

    private fun readPerms(): Array<String> = if (Build.VERSION.SDK_INT >= 33)
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO)
    else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    private fun hasReadPermission(): Boolean {
        val missing = readPerms().filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) return true
        ActivityCompat.requestPermissions(this, missing.toTypedArray(), PERM)
        return false
    }

    private fun allFilesAccess() = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()

    private fun scan() {
        status("Scanning...")
        Thread {
            val items = linkedMapOf<String, Item>()
            fun add(i: Item) { items.putIfAbsent(i.folder + "/" + i.name, i) }
            query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image").forEach(::add)
            query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "video").forEach(::add)
            query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "audio").forEach(::add)
            if (Build.VERSION.SDK_INT >= 29) query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, null).forEach(::add)
            if (allFilesAccess() || Build.VERSION.SDK_INT < 29) walkFolders().forEach(::add)
            val sorted = items.values.sortedByDescending { it.added }.take(60)
            runOnUiThread { show(sorted) }
        }.start()
    }

    private fun query(collection: Uri, kind: String?): List<Item> {
        val out = mutableListOf<Item>()
        val folderCol = if (Build.VERSION.SDK_INT >= 29) MediaStore.MediaColumns.RELATIVE_PATH else MediaStore.MediaColumns.DATA
        val cols = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_ADDED, folderCol)
        try {
            contentResolver.query(collection, cols, null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC")?.use { c ->
                while (c.moveToNext() && out.size < 100) {
                    val mime = c.getString(2) ?: "application/octet-stream"
                    var folder = c.getString(5) ?: ""
                    if (Build.VERSION.SDK_INT < 29) folder = File(folder).parentFile?.name ?: ""
                    out += Item(c.getString(1) ?: "?", mime, c.getLong(3), folder.trimEnd('/'),
                        ContentUris.withAppendedId(collection, c.getLong(0)), c.getLong(4), kind ?: kindOf(mime))
                }
            }
        } catch (e: Exception) { /* collection not readable without permission */ }
        return out
    }

    private fun walkFolders(): List<Item> {
        val root = Environment.getExternalStorageDirectory()
        val out = mutableListOf<Item>()
        listOf("Download", "Documents", "Pictures", "Movies", "DCIM", "Music").forEach { dir ->
            File(root, dir).walkTopDown().maxDepth(2).filter { it.isFile && !it.name.startsWith(".") }.take(100).forEach { f ->
                val mime = mimeOf(f.name)
                out += Item(f.name, mime, f.length(), f.parentFile?.relativeTo(root)?.path ?: dir,
                    Uri.fromFile(f), f.lastModified() / 1000, kindOf(mime))
            }
        }
        return out
    }

    private fun show(items: List<Item>) {
        list.removeAllViews()
        newest.text = items.take(8).joinToString(", ") { it.name }.ifEmpty { "none" }
        val counts = items.groupingBy { it.kind }.eachCount()
        status("Found: ${counts["image"] ?: 0} images · ${counts["video"] ?: 0} videos · " +
            "${counts["audio"] ?: 0} audio · ${counts["file"] ?: 0} files", items.isNotEmpty())
        if (!allFilesAccess() && Build.VERSION.SDK_INT >= 30) {
            list.addView(TextView(this).apply {
                text = "Tip: Android hides other apps' documents. Use \"Allow all-files access\" or the system picker to see them."
                textSize = 12f; setTextColor(getColor(R.color.text_secondary)); setPadding(0, dp(10), 0, 0)
            })
        }
        items.forEachIndexed { i, item ->
            val v = layoutInflater.inflate(R.layout.item_file, list, false)
            v.contentDescription = "file_item_$i"
            v.findViewById<TextView>(R.id.file_name).apply { text = item.name; contentDescription = "file_name_$i" }
            v.findViewById<TextView>(R.id.file_meta).text =
                "${item.kind} · ${human(item.size)} · ${item.folder.ifEmpty { "storage" }}"
            val thumb = v.findViewById<ImageView>(R.id.file_thumb)
            thumb.setImageResource(iconFor(item.kind)); thumb.setColorFilter(getColor(R.color.text_secondary))
            if (item.kind == "image" || item.kind == "video") Thread {
                val bmp = thumbnail(item)
                if (bmp != null) runOnUiThread { thumb.clearColorFilter(); thumb.setImageBitmap(bmp) }
            }.start()
            v.setOnClickListener { open(item.uri, item.name, item.mime, item.size) }
            list.addView(v)
        }
    }

    private fun thumbnail(item: Item): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= 29 && item.uri.scheme == "content") contentResolver.loadThumbnail(item.uri, Size(160, 160), null)
        else if (item.kind == "image") contentResolver.openInputStream(item.uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 8 })
        } else item.uri.path?.let { @Suppress("DEPRECATION") ThumbnailUtils.createVideoThumbnail(it, MediaStore.Images.Thumbnails.MINI_KIND) }
    } catch (e: Exception) { null }

    /** Shows the chosen file above the list. */
    private fun open(uri: Uri, name: String, mime: String, size: Long) {
        player?.release(); player = null
        preview.removeAllViews()
        val title = TextView(this).apply {
            id = idOf("file_preview_title"); contentDescription = "file_preview_title"
            text = "Opened: $name\n$mime · ${human(size)}"
            textSize = 14f; setTextColor(getColor(R.color.text_primary))
            setBackgroundResource(R.drawable.card_bg); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        preview.addView(title, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        try {
            when (kindOf(mime)) {
                "image" -> addImage(contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it) })
                "video" -> preview.addView(VideoView(this).apply {
                    id = idOf("file_preview_video"); contentDescription = "file_preview_video"
                    setVideoURI(uri); setOnPreparedListener { it.isLooping = true; start() }
                }, LinearLayout.LayoutParams(-1, dp(240)).apply { topMargin = dp(8) })
                "audio" -> {
                    player = MediaPlayer().apply { setDataSource(this@FilesMediaActivity, uri); prepare(); start() }
                    title.append("\nPlaying audio (${player!!.duration / 1000} s)")
                }
                else -> when {
                    mime == "application/pdf" -> contentResolver.openFileDescriptor(uri, "r")!!.use { fd ->
                        PdfRenderer(fd).use { pdf ->
                            pdf.openPage(0).use { page ->
                                val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                title.append("\nPDF, ${pdf.pageCount} page(s). Page 1:")
                                addImage(bmp)
                            }
                        }
                    }
                    mime.startsWith("text/") || mime.contains("json") || mime.contains("xml") || mime.contains("csv") ->
                        preview.addView(TextView(this).apply {
                            id = idOf("file_preview_text"); contentDescription = "file_preview_text"
                            text = contentResolver.openInputStream(uri)!!.use { it.readBytes().take(2000).toByteArray().decodeToString() }
                            textSize = 13f; typeface = android.graphics.Typeface.MONOSPACE
                            setTextColor(getColor(R.color.text_primary)); setBackgroundResource(R.drawable.card_bg)
                            setPadding(dp(12), dp(12), dp(12), dp(12))
                        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
                    else -> title.append("\nNo preview for this type, but the file is on the device.")
                }
            }
            status("Opened $name", true)
        } catch (e: Exception) {
            status("Could not open $name: ${e.message}", false)
        }
        findViewById<View>(R.id.feature_scroll).post { findViewById<android.widget.ScrollView>(R.id.feature_scroll).smoothScrollTo(0, extra.top) }
    }

    private fun addImage(bmp: Bitmap) {
        preview.addView(ImageView(this).apply {
            id = idOf("file_preview_image"); contentDescription = "file_preview_image"
            adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER; setImageBitmap(bmp)
        }, LinearLayout.LayoutParams(-1, dp(260)).apply { topMargin = dp(8) })
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (requestCode != PICK || resultCode != RESULT_OK) return
        var name = uri.lastPathSegment ?: "file"
        var size = 0L
        contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = c.getString(it) }
                c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { size = c.getLong(it) }
            }
        }
        open(uri, name, contentResolver.getType(uri) ?: mimeOf(name), size)
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, grants: IntArray) {
        super.onRequestPermissionsResult(code, perms, grants)
        if (grants.any { it == PackageManager.PERMISSION_GRANTED }) scan() else status("Storage permission denied", false)
    }

    override fun onDestroy() { super.onDestroy(); player?.release() }

    companion object {
        const val PICK = 41
        const val PERM = 42
        fun kindOf(mime: String) = when {
            mime.startsWith("image/") -> "image"; mime.startsWith("video/") -> "video"
            mime.startsWith("audio/") -> "audio"; else -> "file"
        }
        fun mimeOf(name: String): String =
            android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
                ?: "application/octet-stream"
        fun iconFor(kind: String) = when (kind) {
            "image" -> android.R.drawable.ic_menu_gallery; "video" -> R.drawable.ic_film
            "audio" -> R.drawable.ic_mic; else -> R.drawable.ic_folder
        }
        fun human(b: Long): String = when {
            b >= 1 shl 20 -> String.format(Locale.US, "%.1f MB", b / 1048576.0)
            b >= 1024 -> "${b / 1024} KB"; else -> "$b B"
        }
    }
}
