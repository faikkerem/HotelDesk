package com.example.hoteldesk

import android.content.DialogInterface
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.text.InputType
import android.util.Patterns
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

class MusterilerActivity : AppCompatActivity() {

    private lateinit var db: HotelDatabase
    private lateinit var musteriListesi: LinearLayout
    private lateinit var edtMusteriAra: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_musteriler)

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

        musteriListesi = findViewById(R.id.musteriListesi)
        edtMusteriAra = findViewById(R.id.edtMusteriAra)

        val btnGeri = findViewById<Button>(R.id.btnGeri)

        val btnMusteriEkle = findViewById<Button>(
            R.id.btnMusteriEkle
        )

        btnGeri.setOnClickListener {
            finish()
        }

        btnMusteriEkle.setOnClickListener {
            musteriFormuAc()
        }

        edtMusteriAra.doAfterTextChanged {
            musterileriListele()
        }
    }

    override fun onResume() {
        super.onResume()
        musterileriListele()
    }

    private fun dp(deger: Int): Int {
        return (
                deger * resources.displayMetrics.density
                ).toInt()
    }

    private fun musterileriListele() {

        val tumMusteriler = db.musteriListele()

        findViewById<TextView>(
            R.id.txtMusteriSayisi
        ).text = tumMusteriler.size.toString()

        val arama = edtMusteriAra.text.toString().trim()

        val musteriler = tumMusteriler.filter {
            it.adSoyad.contains(arama, ignoreCase = true) ||
                    it.telefon.contains(arama, ignoreCase = true) ||
                    it.email.contains(arama, ignoreCase = true)
        }

        musteriListesi.removeAllViews()

        if (musteriler.isEmpty()) {

            val mesaj = TextView(this)

            mesaj.text = if (tumMusteriler.isEmpty()) {
                "Henüz müşteri eklenmedi."
            } else {
                "Aramanıza uygun müşteri bulunamadı."
            }

            mesaj.gravity = Gravity.CENTER
            mesaj.textSize = 16f

            mesaj.setPadding(0, dp(40), 0, 0)

            mesaj.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.text_secondary
                )
            )

            musteriListesi.addView(mesaj)
            return
        }

        for (musteri in musteriler) {

            val kart = layoutInflater.inflate(
                R.layout.item_musteri,
                musteriListesi,
                false
            )

            val basHarfler = musteri.adSoyad
                .trim()
                .split(Regex("\\s+"))
                .take(2)
                .joinToString("") {
                    it.take(1).uppercase(
                        Locale.forLanguageTag("tr-TR")
                    )
                }

            kart.findViewById<TextView>(
                R.id.txtMusteriHarf
            ).text = basHarfler

            kart.findViewById<TextView>(
                R.id.txtMusteriAd
            ).text = musteri.adSoyad

            kart.findViewById<TextView>(
                R.id.txtMusteriTelefon
            ).text = musteri.telefon

            val txtEmail = kart.findViewById<TextView>(
                R.id.txtMusteriEmail
            )

            txtEmail.text = musteri.email

            txtEmail.visibility = if (
                musteri.email.isBlank()
            ) {
                View.GONE
            } else {
                View.VISIBLE
            }

            kart.findViewById<Button>(
                R.id.btnMusteriDuzenle
            ).setOnClickListener {
                musteriFormuAc(musteri)
            }

            kart.findViewById<Button>(
                R.id.btnMusteriSil
            ).setOnClickListener {
                musteriSilOnay(musteri)
            }

            musteriListesi.addView(kart)
        }
    }

    private fun musteriFormuAc(
        musteri: Musteri? = null
    ) {

        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(12), dp(24), dp(12))
        }

        val edtAdSoyad = EditText(this).apply {

            hint = "Ad ve soyad"

            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_CAP_WORDS

            setSingleLine(true)
        }

        val edtTelefon = EditText(this).apply {

            hint = "Telefon numarası"
            inputType = InputType.TYPE_CLASS_PHONE

            setSingleLine(true)
        }

        val edtEmail = EditText(this).apply {

            hint = "E-posta adresi (isteğe bağlı)"

            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS

            setSingleLine(true)
        }

        form.addView(edtAdSoyad)
        form.addView(edtTelefon)
        form.addView(edtEmail)

        if (musteri != null) {

            edtAdSoyad.setText(musteri.adSoyad)
            edtTelefon.setText(musteri.telefon)
            edtEmail.setText(musteri.email)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(
                if (musteri == null) "Yeni Müşteri Ekle"
                else "Müşteriyi Düzenle"
            )
            .setView(form)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(
                DialogInterface.BUTTON_POSITIVE
            ).setOnClickListener {

                val adSoyad = edtAdSoyad.text.toString().trim()
                val telefon = edtTelefon.text.toString().trim()
                val email = edtEmail.text.toString().trim()

                if (adSoyad.isBlank()) {

                    edtAdSoyad.error =
                        "Ad ve soyad giriniz."

                    return@setOnClickListener
                }

                if (telefon.count { it.isDigit() } < 7) {

                    edtTelefon.error =
                        "Geçerli bir telefon numarası giriniz."

                    return@setOnClickListener
                }

                if (
                    email.isNotBlank() &&
                    !Patterns.EMAIL_ADDRESS.matcher(email).matches()
                ) {

                    edtEmail.error =
                        "Geçerli bir e-posta adresi giriniz."

                    return@setOnClickListener
                }

                try {

                    if (musteri == null) {

                        db.musteriEkle(
                            adSoyad,
                            telefon,
                            email
                        )

                    } else {

                        db.musteriGuncelle(
                            musteri.id,
                            adSoyad,
                            telefon,
                            email
                        )
                    }

                    Toast.makeText(
                        this,
                        "Müşteri başarıyla kaydedildi.",
                        Toast.LENGTH_SHORT
                    ).show()

                    dialog.dismiss()
                    musterileriListele()

                } catch (e: SQLiteException) {

                    Toast.makeText(
                        this,
                        "Müşteri kaydedilemedi.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        dialog.show()
    }

    private fun musteriSilOnay(
        musteri: Musteri
    ) {

        MaterialAlertDialogBuilder(this)
            .setTitle("Müşteriyi Sil")
            .setMessage(
                "${musteri.adSoyad} silinsin mi?"
            )
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Sil") { _, _ ->

                try {

                    db.musteriSil(musteri.id)

                    musterileriListele()

                    Toast.makeText(
                        this,
                        "Müşteri silindi.",
                        Toast.LENGTH_SHORT
                    ).show()

                } catch (e: SQLiteConstraintException) {

                    Toast.makeText(
                        this,
                        "Rezervasyonu bulunan müşteri silinemez.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .show()
    }

    override fun onDestroy() {
        db.close()
        super.onDestroy()
    }
}