package com.example.hoteldesk

import android.app.DatePickerDialog
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class RezervasyonEkleActivity : AppCompatActivity() {

    private lateinit var db: HotelDatabase

    private lateinit var spinnerMusteri: Spinner
    private lateinit var spinnerOda: Spinner

    private lateinit var btnGirisTarihi: Button
    private lateinit var btnCikisTarihi: Button
    private lateinit var btnKaydet: Button

    private lateinit var txtGeceSayisi: TextView
    private lateinit var txtToplamTutar: TextView
    private lateinit var txtMusaitlik: TextView

    private var musteriler = listOf<Musteri>()
    private var odalar = listOf<Oda>()

    private var girisTarihi = ""
    private var cikisTarihi = ""

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_rezervasyon_ekle)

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

        spinnerMusteri = findViewById(R.id.spinnerMusteri)
        spinnerOda = findViewById(R.id.spinnerOda)

        btnGirisTarihi = findViewById(R.id.btnGirisTarihi)
        btnCikisTarihi = findViewById(R.id.btnCikisTarihi)

        btnKaydet = findViewById(R.id.btnRezervasyonKaydet)

        txtGeceSayisi = findViewById(R.id.txtGeceSayisi)
        txtToplamTutar = findViewById(R.id.txtToplamTutar)
        txtMusaitlik = findViewById(R.id.txtMusaitlik)

        girisTarihi = savedInstanceState?.getString("giris")
            ?: tarihYaz(Calendar.getInstance())

        cikisTarihi = savedInstanceState?.getString("cikis")
            ?: gunEkle(girisTarihi, 1)

        musteriler = db.musteriListele()
        odalar = db.odaListele()

        val musteriAdlari = listOf("Müşteri seçiniz") +
                musteriler.map {
                    "${it.adSoyad} — ${it.telefon}"
                }

        val odaAdlari = listOf("Oda seçiniz") +
                odalar.map {
                    "Oda ${it.odaNo} — ${it.odaTipi}"
                }

        val musteriAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            musteriAdlari
        )

        musteriAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerMusteri.adapter = musteriAdapter

        val odaAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            odaAdlari
        )

        odaAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerOda.adapter = odaAdapter

        val secimDinleyici =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    ozetGuncelle()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                    ozetGuncelle()
                }
            }

        spinnerOda.onItemSelectedListener = secimDinleyici
        spinnerMusteri.onItemSelectedListener = secimDinleyici

        findViewById<Button>(
            R.id.btnGeri
        ).setOnClickListener {
            finish()
        }

        btnGirisTarihi.setOnClickListener {
            tarihSec(true)
        }

        btnCikisTarihi.setOnClickListener {
            tarihSec(false)
        }

        btnKaydet.setOnClickListener {
            rezervasyonKaydet()
        }

        ozetGuncelle()
    }

    private fun tarihYaz(takvim: Calendar): String {

        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            takvim.get(Calendar.YEAR),
            takvim.get(Calendar.MONTH) + 1,
            takvim.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun takvimOlustur(tarih: String): Calendar {

        val parcalar = tarih.split("-")

        return Calendar.getInstance().apply {

            clear()

            set(
                parcalar[0].toInt(),
                parcalar[1].toInt() - 1,
                parcalar[2].toInt(),
                12,
                0,
                0
            )
        }
    }

    private fun gunEkle(
        tarih: String,
        gun: Int
    ): String {

        val takvim = takvimOlustur(tarih)

        takvim.add(Calendar.DAY_OF_MONTH, gun)

        return tarihYaz(takvim)
    }

    private fun tarihGoster(tarih: String): String {

        val p = tarih.split("-")

        return "${p[2]}.${p[1]}.${p[0]}"
    }

    private fun tarihSec(girisMi: Boolean) {

        val minTarih = if (girisMi) {

            tarihYaz(Calendar.getInstance())

        } else {

            gunEkle(girisTarihi, 1)
        }

        val mevcutTarih = if (girisMi) {
            girisTarihi
        } else {
            cikisTarihi
        }

        val takvim = takvimOlustur(
            maxOf(mevcutTarih, minTarih)
        )

        val dialog = DatePickerDialog(
            this,
            { _, yil, ay, gun ->

                val secilenTarih = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    yil,
                    ay + 1,
                    gun
                )

                if (girisMi) {

                    girisTarihi = secilenTarih

                    if (cikisTarihi <= girisTarihi) {
                        cikisTarihi = gunEkle(girisTarihi, 1)
                    }

                } else {

                    cikisTarihi = secilenTarih
                }

                ozetGuncelle()
            },

            takvim.get(Calendar.YEAR),
            takvim.get(Calendar.MONTH),
            takvim.get(Calendar.DAY_OF_MONTH)
        )

        val minTakvim = takvimOlustur(minTarih).apply {
            set(Calendar.HOUR_OF_DAY, 0)
        }

        dialog.datePicker.minDate = minTakvim.timeInMillis

        dialog.show()
    }

    private fun ozetGuncelle() {

        btnGirisTarihi.text = tarihGoster(girisTarihi)
        btnCikisTarihi.text = tarihGoster(cikisTarihi)

        val gece = geceSayisi(
            girisTarihi,
            cikisTarihi
        )

        txtGeceSayisi.text = "$gece gece"

        val oda = odalar.getOrNull(
            spinnerOda.selectedItemPosition - 1
        )

        val musteri = musteriler.getOrNull(
            spinnerMusteri.selectedItemPosition - 1
        )

        if (oda == null) {

            txtToplamTutar.text = "₺0,00"

        } else {

            try {

                val toplam = Math.multiplyExact(
                    oda.fiyatKurus,
                    gece
                )

                val format = NumberFormat.getCurrencyInstance(
                    Locale.forLanguageTag("tr-TR")
                )

                txtToplamTutar.text = format.format(
                    BigDecimal.valueOf(toplam, 2)
                )

            } catch (e: ArithmeticException) {

                txtToplamTutar.text = "Tutar çok büyük"
                btnKaydet.isEnabled = false
                return
            }
        }

        var musait = false

        val mesaj = when {

            musteriler.isEmpty() ->
                "Önce müşteri eklemelisiniz."

            odalar.isEmpty() ->
                "Önce oda eklemelisiniz."

            oda == null ->
                "Bir oda seçiniz."

            girisTarihi < tarihYaz(Calendar.getInstance()) ->
                "Giriş tarihi geçmişte olamaz."

            gece <= 0 ->
                "Çıkış tarihi girişten sonra olmalıdır."

            else -> {

                musait = db.odaMusaitMi(
                    oda.id,
                    girisTarihi,
                    cikisTarihi
                )

                if (musait) {
                    "Oda seçilen tarihlerde müsait."
                } else {
                    "Bu oda seçilen tarihlerde dolu."
                }
            }
        }

        txtMusaitlik.text = mesaj

        txtMusaitlik.setTextColor(
            ContextCompat.getColor(
                this,
                if (musait) R.color.accent
                else if (oda != null) R.color.danger
                else R.color.text_secondary
            )
        )

        btnKaydet.isEnabled = musait && musteri != null
    }

    private fun rezervasyonKaydet() {

        val musteri = musteriler.getOrNull(
            spinnerMusteri.selectedItemPosition - 1
        ) ?: return

        val oda = odalar.getOrNull(
            spinnerOda.selectedItemPosition - 1
        ) ?: return

        if (girisTarihi < tarihYaz(Calendar.getInstance())) {
            ozetGuncelle()
            return
        }

        try {

            db.rezervasyonEkle(
                musteri.id,
                oda.id,
                girisTarihi,
                cikisTarihi
            )

            Toast.makeText(
                this,
                "Rezervasyon başarıyla oluşturuldu.",
                Toast.LENGTH_LONG
            ).show()

            finish()

        } catch (e: IllegalStateException) {

            Toast.makeText(
                this,
                e.message ?: "Rezervasyon oluşturulamadı.",
                Toast.LENGTH_LONG
            ).show()

            ozetGuncelle()

        } catch (e: SQLiteException) {

            Toast.makeText(
                this,
                "Rezervasyon kaydedilemedi.",
                Toast.LENGTH_LONG
            ).show()

        } catch (e: ArithmeticException) {

            Toast.makeText(
                this,
                "Konaklama tutarı çok büyük.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {

        outState.putString("giris", girisTarihi)
        outState.putString("cikis", cikisTarihi)

        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {

        db.close()
        super.onDestroy()
    }
}