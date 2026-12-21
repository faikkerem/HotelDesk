package com.example.hoteldesk

import android.content.Intent
import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

class RezervasyonlarActivity : AppCompatActivity() {

    private lateinit var db: HotelDatabase
    private lateinit var rezervasyonListesi: LinearLayout
    private lateinit var edtRezervasyonAra: EditText
    private lateinit var spinnerFiltre: Spinner
    private lateinit var kurulumId: String

    private var kaydedilecekQrId: Long = -1L

    private val qrOkuyucu = registerForActivityResult(
        ScanContract()
    ) { sonuc ->

        val icerik = sonuc.contents

        if (icerik != null) {

            qrSonucunuIsle(icerik)

        } else {

            mesajGoster("QR okuma işlemi tamamlanmadı.")
        }
    }

    private val qrKaydet = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->

        if (uri != null && kaydedilecekQrId > 0) {

            try {

                val bitmap = qrBitmapOlustur(kaydedilecekQrId)

                val kaydedildi = contentResolver
                    .openOutputStream(uri)?.use { stream ->

                        bitmap.compress(
                            Bitmap.CompressFormat.PNG,
                            100,
                            stream
                        )

                    } ?: false

                if (kaydedildi) {

                    mesajGoster("QR kod kaydedildi.")

                } else {

                    mesajGoster("QR kod kaydedilemedi.")
                }

            } catch (e: Exception) {

                mesajGoster("QR kod kaydedilemedi.")
            }
        }

        kaydedilecekQrId = -1L
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_rezervasyonlar)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        db = HotelDatabase(this)

        kurulumId = kurulumKimligiAl()

        kaydedilecekQrId = savedInstanceState
            ?.getLong("qrId", -1L) ?: -1L

        rezervasyonListesi = findViewById(
            R.id.rezervasyonListesi
        )

        edtRezervasyonAra = findViewById(
            R.id.edtRezervasyonAra
        )

        spinnerFiltre = findViewById(
            R.id.spinnerRezervasyonFiltre
        )

        findViewById<View>(R.id.btnGeri)
            .setOnClickListener {

                finish()
            }

        findViewById<View>(R.id.btnListeRezervasyonEkle)
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        RezervasyonEkleActivity::class.java
                    )
                )
            }

        findViewById<View>(R.id.btnQrOkut)
            .setOnClickListener {

                qrKameraAc()
            }

        val filtreler = arrayOf(
            "Tüm Rezervasyonlar",
            "Bekleyen",
            "Konaklayan",
            "Tamamlanan",
            "İptal Edilen"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            filtreler
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerFiltre.adapter = adapter

        spinnerFiltre.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    rezervasyonlariListele()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }

        edtRezervasyonAra.doAfterTextChanged {

            rezervasyonlariListele()
        }
    }

    override fun onResume() {

        super.onResume()

        rezervasyonlariListele()
    }

    private fun rezervasyonlariListele() {

        val rezervasyonlar = db.rezervasyonListele()

        findViewById<TextView>(
            R.id.txtRezervasyonSayisi
        ).text = rezervasyonlar.size.toString()

        val arama = edtRezervasyonAra.text
            .toString()
            .trim()

        val filtreDurumu = when (
            spinnerFiltre.selectedItemPosition
        ) {

            1 -> "BEKLIYOR"
            2 -> "GIRIS_YAPILDI"
            3 -> "TAMAMLANDI"
            4 -> "IPTAL"
            else -> null
        }

        val filtrelenenListe = rezervasyonlar.filter {

            val aramaUyuyor =
                it.musteriAdi.contains(
                    arama,
                    ignoreCase = true
                ) ||
                        it.odaNo.contains(
                            arama,
                            ignoreCase = true
                        )

            val durumUyuyor =
                filtreDurumu == null ||
                        it.durum == filtreDurumu

            aramaUyuyor && durumUyuyor
        }

        rezervasyonListesi.removeAllViews()

        if (filtrelenenListe.isEmpty()) {

            val bosMesaj = TextView(this).apply {

                text = "Rezervasyon bulunamadı."

                gravity = Gravity.CENTER

                textSize = 15f

                setPadding(0, dp(24), 0, dp(24))

                setTextColor(
                    ContextCompat.getColor(
                        this@RezervasyonlarActivity,
                        R.color.text_secondary
                    )
                )
            }

            rezervasyonListesi.addView(bosMesaj)

            return
        }

        val paraFormati = NumberFormat
            .getCurrencyInstance(Locale("tr", "TR"))

        for (rezervasyon in filtrelenenListe) {

            val item = layoutInflater.inflate(
                R.layout.item_rezervasyon,
                rezervasyonListesi,
                false
            )

            item.findViewById<TextView>(
                R.id.txtRezervasyonMusteri
            ).text = rezervasyon.musteriAdi

            item.findViewById<TextView>(
                R.id.txtRezervasyonOda
            ).text = "Oda ${rezervasyon.odaNo}"

            item.findViewById<TextView>(
                R.id.txtRezervasyonTarih
            ).text =
                "${tarihFormatla(rezervasyon.girisTarihi)}" +
                        " - " +
                        tarihFormatla(rezervasyon.cikisTarihi)

            val gece = geceSayisi(
                rezervasyon.girisTarihi,
                rezervasyon.cikisTarihi
            )

            item.findViewById<TextView>(
                R.id.txtRezervasyonGece
            ).text = "$gece gece"

            val tutar = BigDecimal.valueOf(
                rezervasyon.toplamTutarKurus,
                2
            )

            item.findViewById<TextView>(
                R.id.txtRezervasyonTutar
            ).text = paraFormati.format(tutar)

            val txtDurum = item.findViewById<TextView>(
                R.id.txtRezervasyonDurum
            )

            val durumBilgisi = when (rezervasyon.durum) {

                "BEKLIYOR" ->
                    Pair("Bekliyor", R.color.warning)

                "GIRIS_YAPILDI" ->
                    Pair("Konaklıyor", R.color.primary)

                "TAMAMLANDI" ->
                    Pair("Tamamlandı", R.color.text_secondary)

                "IPTAL" ->
                    Pair("İptal", R.color.danger)

                else ->
                    Pair(rezervasyon.durum, R.color.text_secondary)
            }

            txtDurum.text = durumBilgisi.first

            txtDurum.setTextColor(
                ContextCompat.getColor(
                    this,
                    durumBilgisi.second
                )
            )

            val islemler = item.findViewById<View>(
                R.id.rezervasyonIslemleri
            )

            val btnCheckInOut =
                item.findViewById<MaterialButton>(
                    R.id.btnCheckInOut
                )

            val btnIptal =
                item.findViewById<MaterialButton>(
                    R.id.btnRezervasyonIptal
                )

            when (rezervasyon.durum) {

                "BEKLIYOR" -> {

                    btnCheckInOut.text = "Check-in"

                    btnCheckInOut.setOnClickListener {

                        durumDegistir(
                            rezervasyon,
                            "GIRIS_YAPILDI",
                            "Check-in"
                        )
                    }

                    btnIptal.setOnClickListener {

                        durumDegistir(
                            rezervasyon,
                            "IPTAL",
                            "Rezervasyon İptali"
                        )
                    }
                }

                "GIRIS_YAPILDI" -> {

                    btnCheckInOut.text = "Check-out"

                    btnIptal.visibility = View.GONE

                    btnCheckInOut.setOnClickListener {

                        durumDegistir(
                            rezervasyon,
                            "TAMAMLANDI",
                            "Check-out"
                        )
                    }
                }

                else -> {

                    islemler.visibility = View.GONE
                }
            }

            item.findViewById<View>(
                R.id.btnQrGoster
            ).setOnClickListener {

                qrKodGoster(rezervasyon)
            }

            rezervasyonListesi.addView(item)
        }
    }

    private fun qrKodGoster(
        rezervasyon: Rezervasyon
    ) {

        try {

            val bitmap = qrBitmapOlustur(rezervasyon.id)

            val tasarim = LinearLayout(this).apply {

                orientation = LinearLayout.VERTICAL

                gravity = Gravity.CENTER_HORIZONTAL

                setPadding(
                    dp(24),
                    dp(16),
                    dp(24),
                    dp(16)
                )
            }

            val baslik = TextView(this).apply {

                text = rezervasyon.musteriAdi

                textSize = 20f

                gravity = Gravity.CENTER

                setTextColor(
                    ContextCompat.getColor(
                        this@RezervasyonlarActivity,
                        R.color.primary
                    )
                )
            }

            val odaBilgisi = TextView(this).apply {

                text = "Oda ${rezervasyon.odaNo}"

                textSize = 16f

                gravity = Gravity.CENTER
            }

            val qrResim = ImageView(this).apply {

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(240)
                )

                scaleType = ImageView.ScaleType.FIT_CENTER

                contentDescription = "Rezervasyon QR kodu"

                setImageBitmap(bitmap)
            }

            val aciklama = TextView(this).apply {

                text = "Hızlı check-in için bu QR kodu okutun."

                textSize = 14f

                gravity = Gravity.CENTER
            }

            tasarim.addView(baslik)
            tasarim.addView(odaBilgisi)
            tasarim.addView(qrResim)
            tasarim.addView(aciklama)

            MaterialAlertDialogBuilder(this)
                .setTitle("Rezervasyon QR Kodu")
                .setView(tasarim)
                .setNegativeButton("Kapat", null)
                .setPositiveButton("PNG Kaydet") { _, _ ->

                    kaydedilecekQrId = rezervasyon.id

                    qrKaydet.launch(
                        "HotelDesk_QR_${rezervasyon.id}.png"
                    )
                }
                .show()

        } catch (e: Exception) {

            mesajGoster("QR kod oluşturulamadı.")
        }
    }

    private fun qrBitmapOlustur(
        rezervasyonId: Long
    ): Bitmap {

        val icerik =
            "HOTELDESK:RES:$kurulumId:$rezervasyonId"

        return BarcodeEncoder().encodeBitmap(
            icerik,
            BarcodeFormat.QR_CODE,
            512,
            512
        )
    }

    private fun qrKameraAc() {

        val secenekler = ScanOptions()

        secenekler.setDesiredBarcodeFormats(
            ScanOptions.QR_CODE
        )

        secenekler.setPrompt(
            "HotelDesk rezervasyon QR kodunu okutun"
        )

        secenekler.setBeepEnabled(true)

        secenekler.setOrientationLocked(false)

        secenekler.setBarcodeImageEnabled(false)

        qrOkuyucu.launch(secenekler)
    }

    private fun qrSonucunuIsle(icerik: String) {

        val parcalar = icerik.split(":")

        if (
            parcalar.size != 4 ||
            parcalar[0] != "HOTELDESK" ||
            parcalar[1] != "RES"
        ) {

            mesajGoster("Geçersiz HotelDesk QR kodu.")

            return
        }

        if (parcalar[2] != kurulumId) {

            mesajGoster("Bu QR kod başka bir HotelDesk kurulumuna ait.")

            return
        }

        val rezervasyonId = parcalar[3]
            .toLongOrNull()

        if (rezervasyonId == null || rezervasyonId <= 0) {

            mesajGoster("Geçersiz rezervasyon kodu.")

            return
        }

        val rezervasyon = db.rezervasyonListele().find {

            it.id == rezervasyonId
        }

        if (rezervasyon == null) {

            mesajGoster("Rezervasyon bulunamadı.")

            return
        }

        if (rezervasyon.durum != "BEKLIYOR") {

            mesajGoster(
                "Bu rezervasyon için check-in yapılamaz."
            )

            return
        }

        durumDegistir(
            rezervasyon,
            "GIRIS_YAPILDI",
            "QR ile Check-in"
        )
    }

    private fun durumDegistir(
        rezervasyon: Rezervasyon,
        yeniDurum: String,
        baslik: String
    ) {

        MaterialAlertDialogBuilder(this)
            .setTitle(baslik)
            .setMessage(
                "Müşteri: ${rezervasyon.musteriAdi}\n" +
                        "Oda: ${rezervasyon.odaNo}\n\n" +
                        "İşlemi onaylıyor musunuz?"
            )
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Onayla") { _, _ ->

                try {

                    db.rezervasyonDurumGuncelle(
                        rezervasyon.id,
                        yeniDurum
                    )

                    mesajGoster("İşlem başarıyla tamamlandı.")

                    rezervasyonlariListele()

                } catch (e: IllegalStateException) {

                    mesajGoster(
                        e.message ?: "İşlem gerçekleştirilemedi."
                    )

                } catch (e: SQLiteException) {

                    mesajGoster("Veritabanı işlemi başarısız.")
                }
            }
            .show()
    }

    private fun kurulumKimligiAl(): String {

        val ayarlar = getSharedPreferences(
            "hoteldesk_qr",
            MODE_PRIVATE
        )

        val mevcutKimlik = ayarlar.getString(
            "kurulum_id",
            null
        )

        if (mevcutKimlik != null) {

            return mevcutKimlik
        }

        val yeniKimlik = UUID.randomUUID().toString()

        ayarlar.edit()
            .putString("kurulum_id", yeniKimlik)
            .apply()

        return yeniKimlik
    }

    private fun tarihFormatla(tarih: String): String {

        val parcalar = tarih.split("-")

        return if (parcalar.size == 3) {

            "${parcalar[2]}.${parcalar[1]}.${parcalar[0]}"

        } else {

            tarih
        }
    }

    private fun dp(deger: Int): Int {

        return (
                deger * resources.displayMetrics.density
                ).toInt()
    }

    private fun mesajGoster(mesaj: String) {

        Toast.makeText(
            this,
            mesaj,
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onSaveInstanceState(outState: Bundle) {

        outState.putLong(
            "qrId",
            kaydedilecekQrId
        )

        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {

        db.close()

        super.onDestroy()
    }
}