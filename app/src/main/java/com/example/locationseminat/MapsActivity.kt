package com.example.locationseminat

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.example.locationseminat.databinding.ActivityMapsBinding

import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.snackbar.Snackbar
import com.i.locationapp.model.Place
import com.i.locationapp.romdb.PlaceDao
import com.i.locationapp.romdb.PlaceDatabase
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import java.io.ByteArrayOutputStream


class MapsActivity : AppCompatActivity(), OnMapReadyCallback, GoogleMap.OnMapLongClickListener {

    private lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityMapsBinding
    private lateinit var locationManager: LocationManager
    private lateinit var locationListener: LocationListener
    private lateinit var permissionLauncher: ActivityResultLauncher<String>
    private lateinit var sharedPreferences: SharedPreferences
    private var trackBoolean: Boolean? = null
    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null
    private lateinit var db: PlaceDatabase
    private lateinit var placeDao: PlaceDao
    var compositeDisposable = CompositeDisposable()
    var placeFromMain: Place? = null

    // ✅ 3 şəkil üçün array
    private val selectedImages = arrayOfNulls<ByteArray>(3)
    private var currentImageSlot = 0 // hansı slot üçün kamera/qaleriya açılır

    private lateinit var cameraLauncher: ActivityResultLauncher<Void?>
    private lateinit var galleryLauncher: ActivityResultLauncher<String>
    private lateinit var cameraPermissionLauncher: ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true) // ✅ geri oxu

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        registerLauncher()

        sharedPreferences = getSharedPreferences("com.i.locationapp", MODE_PRIVATE)
        trackBoolean = false
        selectedLatitude = 0.0
        selectedLongitude = 0.0

        db = Room.databaseBuilder(applicationContext, PlaceDatabase::class.java, "Places")
            .fallbackToDestructiveMigration()
            .build()
        placeDao = db.placeDao()

        binding.saveButton.isEnabled = false
        binding.updateButton.visibility = View.GONE

        // ✅ Hər slot üçün tıklama — yeni şəkil əlavə et
        val imageViews = listOf(binding.placeImage, binding.placeImage2, binding.placeImage3)
        imageViews.forEachIndexed { index, imageView ->
            imageView.setOnClickListener {
                if (selectedImages[index] != null) {
                    // ✅ Şəkil varsa — böyüdülmüş göstər
                    showFullscreenImage(selectedImages[index]!!, index)//funksiya ashagida yaradilib
                } else {
                    // Şəkil yoxdursa — seçim dialoqu göstər
                    currentImageSlot = index
                    showImagePickerDialog() //funksiya ashagida yaradilib
                }
            }
        }
    }

    // ✅ Geri düyməsi
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    // ✅ Kamera/Qaleriya seçim dialoqu
    private fun showImagePickerDialog() {
        val options = arrayOf("📷 Kamera", "🖼 Qaleriya")
        android.app.AlertDialog.Builder(this)
            .setTitle("Şəkil seç")
            .setItems(options) { _, which ->
                if (which == 0) {
                    // Kamera
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                        == PackageManager.PERMISSION_GRANTED) {
                        cameraLauncher.launch(null)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                } else {
                    // Qaleriya
                    galleryLauncher.launch("image/*")
                }
            }.show()
    }

    // ✅ Şəkli tam ekranda göstər
    private fun showFullscreenImage(bytes: ByteArray, slot: Int) {
        val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)

        val root = android.widget.FrameLayout(this)
        root.layoutParams = android.view.ViewGroup.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
        root.setBackgroundColor(android.graphics.Color.BLACK)

        // Şəkil
        val imageView = ImageView(this)
        imageView.layoutParams = android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT
        )
        imageView.scaleType = ImageView.ScaleType.FIT_CENTER
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        imageView.setImageBitmap(bitmap)

        // ✅ X bağlama düyməsi (yuxarı sağ)
        val closeButton = android.widget.ImageButton(this)
        val closeParams = android.widget.FrameLayout.LayoutParams(
            120, 120,
            android.view.Gravity.TOP or android.view.Gravity.END
        )
        closeParams.topMargin = 48
        closeParams.rightMargin = 48
        closeButton.layoutParams = closeParams
        closeButton.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
        closeButton.setBackgroundColor(android.graphics.Color.argb(180, 0, 0, 0))
        closeButton.setColorFilter(android.graphics.Color.WHITE)
        closeButton.setOnClickListener { dialog.dismiss() }

        // ✅ Şəkli sil düyməsi (aşağı mərkəz) — yalnız "new" rejimində
        val info = intent.getStringExtra("info")
        if (info == "new" || info == "old") {
            val deleteImageButton = com.google.android.material.button.MaterialButton(this)
            val deleteParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
            )
            deleteParams.bottomMargin = 60
            deleteImageButton.layoutParams = deleteParams
            deleteImageButton.text = "🗑 Şəkli sil"
            deleteImageButton.setBackgroundColor(android.graphics.Color.argb(200, 200, 0, 0))
            deleteImageButton.setTextColor(android.graphics.Color.WHITE)
            deleteImageButton.setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Şəkli sil")
                    .setMessage("Bu şəkli silmək istəyirsiniz?")
                    .setPositiveButton("Sil") { _, _ ->
                        // ✅ Slotu təmizlə
                        selectedImages[slot] = null
                        val imageView2 = when (slot) {
                            0 -> binding.placeImage
                            1 -> binding.placeImage2
                            else -> binding.placeImage3
                        }
                        imageView2.setImageResource(android.R.drawable.ic_menu_camera)
                        dialog.dismiss()
                    }
                    .setNegativeButton("Xeyr", null)
                    .show()
            }
            root.addView(deleteImageButton)
        }

        root.addView(imageView)
        root.addView(closeButton)

        dialog.setContentView(root)
        dialog.show()
    }

    // ✅ Slotu güncəllə
    private fun updateImageSlot(slot: Int, bytes: ByteArray, bitmap: android.graphics.Bitmap) {
        selectedImages[slot] = bytes
        val imageView = when (slot) {
            0 -> binding.placeImage
            1 -> binding.placeImage2
            else -> binding.placeImage3
        }
        imageView.setImageBitmap(bitmap)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.setOnMapLongClickListener(this@MapsActivity)

        val info = intent.getStringExtra("info")

        if (info == "new") {
            binding.saveButton.visibility = View.VISIBLE
            binding.updateButton.visibility = View.GONE
            binding.deleteButton.visibility = View.GONE

            locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
            locationListener = object : LocationListener {
                override fun onLocationChanged(p0: Location) {
                    trackBoolean = sharedPreferences.getBoolean("trackBoolean", false)
                    if (trackBoolean == false) {
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(p0.latitude, p0.longitude), 15f))
                        sharedPreferences.edit().putBoolean("trackBoolean", true).apply()
                    }
                }
            }

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
                if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)) {
                    Snackbar.make(binding.root, "Konum üçün icazə lazımdır", Snackbar.LENGTH_INDEFINITE)
                        .setAction("İcazə ver") { permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
                        .show()
                } else {
                    permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            } else {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10f, locationListener)
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let {
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15f))
                }
                mMap.isMyLocationEnabled = true
            }
        } else {
            mMap.clear()
            binding.saveButton.visibility = View.GONE
            binding.updateButton.visibility = View.VISIBLE  // ✅
            binding.deleteButton.visibility = View.VISIBLE

            placeFromMain = intent.getSerializableExtra("place") as? Place
            placeFromMain?.let {
                val latLng = LatLng(it.latitude, it.longitude)
                mMap.addMarker(MarkerOptions().position(latLng).title(it.name))
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
                binding.placeText.setText(it.name)
                binding.notesText.setText(it.notes)

                val images = listOf(it.image, it.image2, it.image3)
                val imageViews = listOf(binding.placeImage, binding.placeImage2, binding.placeImage3)
                images.forEachIndexed { index, bytes ->
                    bytes?.let { b ->
                        selectedImages[index] = b
                        imageViews[index].setImageBitmap(BitmapFactory.decodeByteArray(b, 0, b.size))
                    }
                }
            }
        }
    }

    private fun registerLauncher() {
        permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
            if (result) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10f, locationListener)
                    locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let {
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15f))
                    }
                    mMap.isMyLocationEnabled = true
                }
            } else {
                Toast.makeText(this, "Konum icazəsi lazımdır", Toast.LENGTH_LONG).show()
            }
        }

        cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
            if (result) cameraLauncher.launch(null)
            else Toast.makeText(this, "Kamera icazəsi lazımdır", Toast.LENGTH_SHORT).show()
        }

        cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            bitmap?.let {
                val stream = ByteArrayOutputStream()
                it.compress(Bitmap.CompressFormat.JPEG, 80, stream)
                updateImageSlot(currentImageSlot, stream.toByteArray(), it)
            }
        }

        galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                val bytes = contentResolver.openInputStream(it)?.readBytes() ?: return@let
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                updateImageSlot(currentImageSlot, bytes, bitmap)
            }
        }
    }

    override fun onMapLongClick(p0: LatLng) {
        mMap.clear()
        mMap.addMarker(MarkerOptions().position(p0))
        selectedLatitude = p0.latitude
        selectedLongitude = p0.longitude
        binding.saveButton.isEnabled = true
    }

    fun save(view: View) {
        if (selectedLatitude != null && selectedLongitude != null) {
            val place = Place(
                name = binding.placeText.text.toString(),
                latitude = selectedLatitude!!,
                longitude = selectedLongitude!!,
                image = selectedImages[0],
                image2 = selectedImages[1],
                image3 = selectedImages[2],
                notes = binding.notesText.text.toString()
            )
            compositeDisposable.add(
                placeDao.insert(place)
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(this::handleResponse)
            )
        }
    }

    private fun handleResponse() {
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(intent)
    }

    fun update(view: View) {
        AlertDialog.Builder(this)
            .setTitle("Yeniləmək istəyirsiniz?")
            .setMessage("Dəyişiklikləri yadda saxlamaq istədiyinizdən əminsiniz?")
            .setPositiveButton("Bəli") { _, _ ->
                placeFromMain?.let { existing ->
                    val updatedPlace = Place(
                        name = binding.placeText.text.toString(),
                        latitude = selectedLatitude ?: existing.latitude,
                        longitude = selectedLongitude ?: existing.longitude,
                        image = selectedImages[0] ?: existing.image,
                        image2 = selectedImages[1] ?: existing.image2,
                        image3 = selectedImages[2] ?: existing.image3,
                        notes = binding.notesText.text.toString()
                    ).also { it.id = existing.id } // ✅ eyni id ilə update

                    compositeDisposable.add(
                        placeDao.update(updatedPlace)
                            .subscribeOn(Schedulers.io())
                            .observeOn(AndroidSchedulers.mainThread())
                            .subscribe(this::handleResponse)
                    )
                }
            }
            .setNegativeButton("Xeyr", null)
            .show()
    }

    // ✅ Delete — təsdiq dialoqu ilə
    fun delete(view: View) {
        AlertDialog.Builder(this)
            .setTitle("Silmək istəyirsiniz?")
            .setMessage("\"${placeFromMain?.name}\" məkanını silmək istədiyinizdən əminsiniz?")
            .setPositiveButton("Sil") { _, _ ->
                placeFromMain?.let {
                    compositeDisposable.add(
                        placeDao.delete(it)
                            .subscribeOn(Schedulers.io())
                            .observeOn(AndroidSchedulers.mainThread())
                            .subscribe(this::handleResponse)
                    )
                }
            }
            .setNegativeButton("Ləğv et", null)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        compositeDisposable.clear()
    }
}