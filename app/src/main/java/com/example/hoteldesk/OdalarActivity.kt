package com.example.hoteldesk

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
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
    private lateinit var txtBosListe: TextView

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
        txtBosListe = findViewById(R.id.txtBosListe)

        findViewById<View>(R.id.btnGeri)
            .setOnClickListener {

                finish()
            }

        findViewById<View>(R.id.btnOdaEkle)
            .setOnClickListener {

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

    private fun odalariListele() {

        val odalar = db.odaListele()

        val toplamOda = odalar.size

        val doluOda = odalar.count {
            it.dolu
        }

        val rezerveOda = odalar.count {
            !it.dolu && it.rezerve
        }

        val bosOda = toplamOda - doluOda - rezerveOda

        findViewById<TextView>(R.id.txtToplamOda)
            .text = toplamOda.toString()

        findViewById<TextView>(R.id.txtBosOda)
            .text = bosOda.toString()

        findViewById<TextView>(R.id.txtRezerveOda)
            .text = rezerveOda.toString()

        findViewById<TextView>(R.id.txtDoluOda)
            .text = doluOda.toString()

        val arama = edtOdaAra.text.toString().trim()

        val filtrelenenOdalar = odalar.filter {

            it.odaNo.contains(arama, ignoreCase = true) ||
                    it.odaTipi.contains(arama, ignoreCase = true)
        }

        odaListesi.removeAllViews()

        if (filtrelenenOdalar.isEmpty()) {

            txtBosListe.visibility = View.VISIBLE

            txtBosListe.text = if (aramаBosMu(arama)) {

                "Henüz oda eklenmedi."

            } else {

                "Aramanıza uygun oda bulunamadı."
            }

            return
        }

        txtBosListe.visibility = View.GONE

        val paraFormati = NumberFormat.getCurrencyInstance(
            Locale("tr", "TR")
        )

        for (oda in filtrelenenOdalar) {

            val item = layoutInflater.inflate(
                R.layout.item_oda,
                odaListesi,
                false
            )

            item.findViewById<TextView>(R.id.txtOdaNo)
                .text = "Oda ${oda.odaNo}"

            item.findViewById<TextView>(R.id.txtOdaTipi)
                .text = oda.odaTipi

            val fiyat = BigDecimal.valueOf(
                oda.fiyatKurus,
                2
            )

            item.findViewById<TextView>(R.id.txtOdaFiyat)
                .text = "${paraFormati.format(fiyat)} / gece"

            val txtDurum = item.findViewById<TextView>(
                R.id.txtOdaDurum
            )

            when {

                oda.dolu -> {

                    txtDurum.text = "Dolu"

                    txtDurum.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color.danger
                        )
                    )
                }

                oda.rezerve -> {

                    txtDurum.text = "Rezerve"

                    txtDurum.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color.warning
                        )
                    )
                }

                else -> {

                    txtDurum.text = "Boş"

                    txtDurum.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color.primary
                        )
                    )
                }
            }

            item.findViewById<View>(R.id.btnOdaDuzenle)
                .setOnClickListener {

                    odaFormuAc(oda)
                }

            item.findViewById<View>(R.id.btnOdaSil)
                .setOnClickListener {

                    odaSil(oda)
                }

            odaListesi.addView(item)
        }
    }

    private fun aramаBosMu(arama: String): Boolean {

        return arama.isBlank()
    }

    private fun odaFormuAc(oda: Oda? = null) {

        val form = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            val bosluk = (24 * resources.displayMetrics.density).toInt()

            setPadding(bosluk, bosluk, bosluk, bosluk)
        }

        val edtOdaNo = EditText(this).apply {

            hint = "Oda numarası"

            inputType = InputType.TYPE_CLASS_TEXT

            setSingleLine(true)

            setText(oda?.odaNo ?: "")
        }

        val txtOdaTipi = TextView(this).apply {

            text = "Oda Tipi"

            textSize = 14f
        }

        val odaTipleri = arrayOf(
            "Standart",
            "Deluxe",
            "Suit"
        )

        val spinnerOdaTipi = Spinner(this)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            odaTipleri
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerOdaTipi.adapter = adapter

        if (oda != null) {

            val secim = odaTipleri.indexOf(oda.odaTipi)

            if (secim >= 0) {

                spinnerOdaTipi.setSelection(secim)
            }
        }

        val edtFiyat = EditText(this).apply {

            hint = "Gecelik fiyat (TL)"

            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL

            setSingleLine(true)

            if (oda != null) {

                setText(
                    BigDecimal.valueOf(
                        oda.fiyatKurus,
                        2
                    ).toPlainString()
                )
            }
        }

        form.addView(edtOdaNo)
        form.addView(txtOdaTipi)
        form.addView(spinnerOdaTipi)
        form.addView(edtFiyat)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(
                if (oda == null) {
                    "Yeni Oda Ekle"
                } else {
                    "Odayı Düzenle"
                }
            )
            .setView(form)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.show()

        dialog.getButton(
            android.app.AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener {

            val odaNo = edtOdaNo.text.toString().trim()

            val odaTipi = spinnerOdaTipi.selectedItem.toString()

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

                edtOdaNo.error = "Bu oda numarası zaten kayıtlı."

            } catch (e: SQLiteException) {

                Toast.makeText(
                    this,
                    "Oda kaydedilemedi.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun odaSil(oda: Oda) {

        MaterialAlertDialogBuilder(this)
            .setTitle("Odayı Sil")
            .setMessage(
                "Oda ${oda.odaNo} silinsin mi?"
            )
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Sil") { _, _ ->

                try {

                    db.odaSil(oda.id)

                    Toast.makeText(
                        this,
                        "Oda silindi.",
                        Toast.LENGTH_SHORT
                    ).show()

                    odalariListele()

                } catch (e: SQLiteConstraintException) {

                    Toast.makeText(
                        this,
                        "Rezervasyon kaydı bulunan oda silinemez.",
                        Toast.LENGTH_LONG
                    ).show()

                } catch (e: SQLiteException) {

                    Toast.makeText(
                        this,
                        "Oda silinemedi.",
                        Toast.LENGTH_SHORT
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