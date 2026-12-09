package com.thal.materialidentifier

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max

class MainActivity : Activity() {

    private lateinit var preview: ImageView
    private lateinit var results: LinearLayout
    private var captureUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        actionBar?.hide()

        preview = findViewById(R.id.preview)
        results = findViewById(R.id.results)
        captureUri = savedInstanceState?.getParcelable(KEY_URI)

        findViewById<Button>(R.id.btnCamera).setOnClickListener { takePhoto() }
        findViewById<Button>(R.id.btnGallery).setOnClickListener { pickImage() }
        findViewById<View>(R.id.btnLibrary).setOnClickListener {
            startActivity(Intent(this, LibraryActivity::class.java))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        captureUri?.let { outState.putParcelable(KEY_URI, it) }
    }

    private fun takePhoto() {
        val dir = File(cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "capture.jpg")
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        captureUri = uri
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            .putExtra(MediaStore.EXTRA_OUTPUT, uri)
            .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivityForResult(intent, REQ_CAMERA)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_camera, Toast.LENGTH_SHORT).show()
        }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
            .addCategory(Intent.CATEGORY_OPENABLE)
        startActivityForResult(Intent.createChooser(intent, getString(R.string.pick_image)), REQ_GALLERY)
    }

    @Deprecated("Framework Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = when (requestCode) {
            REQ_CAMERA -> captureUri
            REQ_GALLERY -> data?.data
            else -> null
        } ?: return
        analyse(uri)
    }

    private fun analyse(uri: Uri) {
        results.removeAllViews()
        results.addView(Ui.text(this, getString(R.string.analysing), 15f, muted = true))
        Thread {
            val bmp = try { load(uri) } catch (e: Exception) { null }
            if (bmp == null) {
                runOnUiThread {
                    results.removeAllViews()
                    Toast.makeText(this, R.string.load_failed, Toast.LENGTH_SHORT).show()
                }
                return@Thread
            }
            val features = Analyzer.extract(bmp)
            val matches = Analyzer.rank(features)
            runOnUiThread { show(bmp, features, matches) }
        }.start()
    }

    private fun load(uri: Uri): Bitmap {
        val target = 1024
        return if (Build.VERSION.SDK_INT >= 28) {
            val src = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                val longest = max(info.size.width, info.size.height)
                if (longest > target) {
                    val scale = target.toFloat() / longest
                    decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= target) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, opts) }
                ?: throw IllegalStateException("decode failed")
        }
    }

    private fun show(bmp: Bitmap, f: Features, matches: List<Match>) {
        preview.setImageBitmap(bmp)
        preview.visibility = View.VISIBLE
        results.removeAllViews()

        val best = matches.first()
        val top = Ui.card(this)
        top.addView(Ui.text(this, "Most likely", 13f, muted = true))
        top.addView(Ui.header(this, best.material, pct(best.confidence)))
        top.addView(Ui.bar(this, best.confidence))
        Ui.materialDetails(this, top, best.material)
        results.addView(top)

        val others = Ui.card(this)
        others.addView(Ui.text(this, "Other possibilities", 13f, muted = true))
        matches.drop(1).take(3).forEach { m ->
            others.addView(Ui.header(this, m.material, pct(m.confidence)).apply {
                setPadding(0, Ui.dp(this@MainActivity, 8), 0, 0)
            })
            others.addView(Ui.bar(this, m.confidence))
        }
        results.addView(others)

        val measured = Ui.card(this)
        measured.addView(Ui.text(this, "What the photo shows", 13f, muted = true))
        Analyzer.describe(f).forEach { (k, v) -> measured.addView(Ui.row(this, k, v)) }
        results.addView(measured)
    }

    private fun pct(x: Float) = "${(x * 100).toInt()}%"

    companion object {
        private const val REQ_CAMERA = 1
        private const val REQ_GALLERY = 2
        private const val KEY_URI = "capture_uri"
    }
}
