package com.example.hoteldesk

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

class RezervasyonlarActivity : AppCompatActivity() {

    private lateinit var db: HotelDatabase

    private lateinit var rezervasyonListesi: LinearLayout
    private lateinit var edtRezervasyonAra: EditText
    private lateinit var spinnerFiltre: Spinner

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

        rezervasyonListesi = findViewById(
            R.id.rezervasyonListesi
        )

        edtRezervasyonAra = findViewById(
            R.id.edtRezervasyonAra
        )

        spinnerFiltre = findViewById(
            R.id.spinnerRezervasyonFiltre
        )

        findViewById<Button>(
            R.id.btnGeri
        ).setOnClickListener {
            finish()
        }

        findViewById<Button>(
            R.id.btnListeRezervasyonEkle
        ).setOnClickListener {

            val intent = Intent(
                this,
                RezervasyonEkleActivity::class.java
            )

            startActivity(intent)
        }

        val filtreler = arrayOf(
            "Tüm rezervasyonlar",
            "Bekleyenler",
            "Konaklayanlar",
            "Tamamlananlar",
            "İptal edilenler"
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
                    rezervasyonlariListele()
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

    private fun dp(deger: Int): Int {

        return (
                deger * resources.displayMetrics.density
                ).toInt()
    }

    private fun tarihGoster(tarih: String): String {

        val p = tarih.split("-")

        return "${p[2]}.${p[1]}.${p[0]}"
    }

    private fun durumGoster(durum: String): String {

        return when (durum) {

            "BEKLIYOR" -> "Bekliyor"

            "GIRIS_YAPILDI" -> "Konaklıyor"

            "TAMAMLANDI" -> "Tamamlandı"

            "IPTAL" -> "İptal"

            else -> durum
        }
    }

    private fun rezervasyonlariListele() {

        val tumRezervasyonlar = db.rezervasyonListele()

        findViewById<TextView>(
            R.id.txtRezervasyonSayisi
        ).text = tumRezervasyonlar.size.toString()

        val arama = edtRezervasyonAra.text
            .toString()
            .trim()

        val secilenDurum = when (
            spinnerFiltre.selectedItemPosition
        ) {

            1 -> "BEKLIYOR"

            2 -> "GIRIS_YAPILDI"

            3 -> "TAMAMLANDI"

            4 -> "IPTAL"

            else -> ""
        }

        val rezervasyonlar = tumRezervasyonlar.filter {

            val aramayaUygun =
                it.musteriAdi.contains(
                    arama, ignoreCase = true
                ) ||
                        it.odaNo.contains(
                            arama, ignoreCase = true
                        )

            val durumaUygun =
                secilenDurum.isEmpty() ||
                        it.durum == secilenDurum

            aramayaUygun && durumaUygun
        }

        rezervasyonListesi.removeAllViews()

        if (rezervasyonlar.isEmpty()) {

            val mesaj = TextView(this)

            mesaj.text = if (
                tumRezervasyonlar.isEmpty()
            ) {

                "Henüz rezervasyon bulunmuyor."

            } else {

                "Aramanıza uygun rezervasyon bulunamadı."
            }

            mesaj.gravity = Gravity.CENTER
            mesaj.textSize = 16f

            mesaj.setPadding(
                0, dp(40), 0, 0
            )

            mesaj.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.text_secondary
                )
            )

            rezervasyonListesi.addView(mesaj)

            return
        }

        val fiyatFormat = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("tr-TR")
        )

        for (rezervasyon in rezervasyonlar) {

            val kart = layoutInflater.inflate(
                R.layout.item_rezervasyon,
                rezervasyonListesi,
                false
            )

            kart.findViewById<TextView>(
                R.id.txtRezervasyonMusteri
            ).text = rezervasyon.musteriAdi

            kart.findViewById<TextView>(
                R.id.txtRezervasyonOda
            ).text = "Oda ${rezervasyon.odaNo}"

            val giris = tarihGoster(
                rezervasyon.girisTarihi
            )

            val cikis = tarihGoster(
                rezervasyon.cikisTarihi
            )

            kart.findViewById<TextView>(
                R.id.txtRezervasyonTarih
            ).text = "$giris - $cikis"

            val gece = geceSayisi(
                rezervasyon.girisTarihi,
                rezervasyon.cikisTarihi
            )

            kart.findViewById<TextView>(
                R.id.txtRezervasyonGece
            ).text = "$gece gece"

            val toplam = BigDecimal.valueOf(
                rezervasyon.toplamTutarKurus,
                2
            )

            kart.findViewById<TextView>(
                R.id.txtRezervasyonTutar
            ).text = fiyatFormat.format(toplam)

            val txtDurum = kart.findViewById<TextView>(
                R.id.txtRezervasyonDurum
            )

            txtDurum.text = durumGoster(
                rezervasyon.durum
            )

            val durumRengi = when (
                rezervasyon.durum
            ) {

                "BEKLIYOR" -> R.color.warning

                "GIRIS_YAPILDI" -> R.color.accent

                "IPTAL" -> R.color.danger

                else -> R.color.text_secondary
            }

            txtDurum.setTextColor(
                ContextCompat.getColor(
                    this,
                    durumRengi
                )
            )

            rezervasyonListesi.addView(kart)
        }
    }

    override fun onDestroy() {

        db.close()

        super.onDestroy()
    }
}