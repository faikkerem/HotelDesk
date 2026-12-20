package com.example.hoteldesk

import android.content.DialogInterface
import android.database.sqlite.SQLiteConstraintException
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

class OdalarActivity : AppCompatActivity() {

    private lateinit var db: HotelDatabase
    private lateinit var odaListesi: LinearLayout
    private lateinit var edtOdaAra: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_odalar)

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

        odaListesi = findViewById(R.id.odaListesi)
        edtOdaAra = findViewById(R.id.edtOdaAra)

        val btnGeri = findViewById<Button>(R.id.btnGeri)
        val btnOdaEkle = findViewById<Button>(R.id.btnOdaEkle)

        btnGeri.setOnClickListener {
            finish()
        }

        btnOdaEkle.setOnClickListener {
            odaFormuAc()
        }

        edtOdaAra.doAfterTextChanged {
            odalariListele()
        }
    }

    override fun onResume() {
        super.onResume()
        odalariListele()
    }

    private fun dp(deger: Int): Int {
        return (deger * resources.displayMetrics.density).toInt()
    }

    private fun odalariListele() {

        val tumOdalar = db.odaListele()

        val doluOda = tumOdalar.count { it.dolu }
        val bosOda = tumOdalar.size - doluOda

        findViewById<TextView>(R.id.txtToplamOda).text =
            tumOdalar.size.toString()

        findViewById<TextView>(R.id.txtBosOda).text =
            bosOda.toString()

        findViewById<TextView>(R.id.txtDoluOda).text =
            doluOda.toString()

        val arama = edtOdaAra.text.toString().trim()

        val odalar = tumOdalar.filter {
            it.odaNo.contains(arama, ignoreCase = true) ||
                    it.odaTipi.contains(arama, ignoreCase = true)
        }

        odaListesi.removeAllViews()

        if (odalar.isEmpty()) {

            val mesaj = TextView(this)

            mesaj.text = if (tumOdalar.isEmpty()) {
                "Henüz oda eklenmedi."
            } else {
                "Aramanıza uygun oda bulunamadı."
            }

            mesaj.gravity = Gravity.CENTER
            mesaj.textSize = 16f

            mesaj.setPadding(0, dp(40), 0, 0)

            mesaj.setTextColor(
                ContextCompat.getColor(
                    this, R.color.text_secondary
                )
            )

            odaListesi.addView(mesaj)
            return
        }

        val fiyatFormat = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("tr-TR")
        )

        for (oda in odalar) {

            val kart = layoutInflater.inflate(
                R.layout.item_oda,
                odaListesi,
                false
            )

            kart.findViewById<TextView>(
                R.id.txtOdaNo
            ).text = "Oda ${oda.odaNo}"

            kart.findViewById<TextView>(
                R.id.txtOdaTipi
            ).text = oda.odaTipi

            val fiyat = BigDecimal.valueOf(
                oda.fiyatKurus, 2
            )

            kart.findViewById<TextView>(
                R.id.txtOdaFiyat
            ).text = "${fiyatFormat.format(fiyat)} / gece"

            val txtDurum = kart.findViewById<TextView>(
                R.id.txtOdaDurum
            )

            txtDurum.text = if (oda.dolu) "Dolu" else "Boş"

            txtDurum.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (oda.dolu) R.color.danger
                    else R.color.accent
                )
            )

            kart.findViewById<Button>(
                R.id.btnOdaDuzenle
            ).setOnClickListener {
                odaFormuAc(oda)
            }

            kart.findViewById<Button>(
                R.id.btnOdaSil
            ).setOnClickListener {
                odaSilOnay(oda)
            }

            odaListesi.addView(kart)
        }
    }

    private fun odaFormuAc(oda: Oda? = null) {

        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(12), dp(24), dp(12))
        }

        val edtOdaNo = EditText(this).apply {
            hint = "Oda numarası"
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }

        val turler = arrayOf(
            "Standart",
            "Deluxe",
            "Suit"
        )

        val txtTip = TextView(this).apply {
            text = "Oda türü"
            setPadding(0, dp(16), 0, dp(4))
        }

        val spinnerTip = Spinner(this)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            turler
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerTip.adapter = adapter

        val edtFiyat = EditText(this).apply {
            hint = "Gecelik fiyat (TL)"

            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL

            setSingleLine(true)
        }

        form.addView(edtOdaNo)
        form.addView(txtTip)
        form.addView(spinnerTip)
        form.addView(edtFiyat)

        if (oda != null) {

            edtOdaNo.setText(oda.odaNo)

            spinnerTip.setSelection(
                turler.indexOf(oda.odaTipi).coerceAtLeast(0)
            )

            edtFiyat.setText(
                BigDecimal.valueOf(
                    oda.fiyatKurus, 2
                ).toPlainString()
            )
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(
                if (oda == null) "Yeni Oda Ekle"
                else "Odayı Düzenle"
            )
            .setView(form)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(
                DialogInterface.BUTTON_POSITIVE
            ).setOnClickListener {

                val odaNo = edtOdaNo.text.toString().trim()
                val odaTipi = spinnerTip.selectedItem.toString()

                val fiyatKurus = try {

                    edtFiyat.text.toString()
                        .trim()
                        .replace(',', '.')
                        .toBigDecimalOrNull()
                        ?.movePointRight(2)
                        ?.longValueExact()

                } catch (e: ArithmeticException) {
                    null
                }

                if (odaNo.isBlank()) {
                    edtOdaNo.error = "Oda numarası giriniz."
                    return@setOnClickListener
                }

                if (fiyatKurus == null || fiyatKurus <= 0) {
                    edtFiyat.error = "Geçerli bir fiyat giriniz."
                    return@setOnClickListener
                }

                try {

                    if (oda == null) {

                        db.odaEkle(
                            odaNo,
                            odaTipi,
                            fiyatKurus
                        )

                    } else {

                        db.odaGuncelle(
                            oda.id,
                            odaNo,
                            odaTipi,
                            fiyatKurus
                        )
                    }

                    Toast.makeText(
                        this,
                        "Oda başarıyla kaydedildi.",
                        Toast.LENGTH_SHORT
                    ).show()

                    dialog.dismiss()
                    odalariListele()

                } catch (e: SQLiteConstraintException) {

                    edtOdaNo.error =
                        "Bu oda numarası zaten kayıtlı."
                }
            }
        }

        dialog.show()
    }

    private fun odaSilOnay(oda: Oda) {

        MaterialAlertDialogBuilder(this)
            .setTitle("Odayı Sil")
            .setMessage(
                "Oda ${oda.odaNo} silinsin mi?"
            )
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Sil") { _, _ ->

                try {

                    db.odaSil(oda.id)
                    odalariListele()

                    Toast.makeText(
                        this,
                        "Oda silindi.",
                        Toast.LENGTH_SHORT
                    ).show()

                } catch (e: SQLiteConstraintException) {

                    Toast.makeText(
                        this,
                        "Rezervasyonu bulunan oda silinemez.",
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