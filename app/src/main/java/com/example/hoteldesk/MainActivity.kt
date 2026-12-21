package com.example.hoteldesk

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var db: HotelDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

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

        findViewById<View>(R.id.btnOdalar)
            .setOnClickListener {

                startActivity(
                    Intent(this, OdalarActivity::class.java)
                )
            }

        findViewById<View>(R.id.btnMusteriler)
            .setOnClickListener {

                startActivity(
                    Intent(this, MusterilerActivity::class.java)
                )
            }

        findViewById<View>(R.id.btnRezervasyonEkle)
            .setOnClickListener {

                startActivity(
                    Intent(this, RezervasyonEkleActivity::class.java)
                )
            }

        findViewById<View>(R.id.btnRezervasyonlar)
            .setOnClickListener {

                startActivity(
                    Intent(this, RezervasyonlarActivity::class.java)
                )
            }
    }

    override fun onResume() {
        super.onResume()

        istatistikleriGuncelle()
    }

    private fun istatistikleriGuncelle() {

        val odalar = db.odaListele()

        val toplamOda = odalar.size

        val doluOda = odalar.count {
            it.dolu
        }

        val rezerveOda = odalar.count {
            !it.dolu && it.rezerve
        }

        val bosOda = toplamOda - doluOda - rezerveOda

        val dolulukOrani = if (toplamOda > 0) {

            (doluOda * 100) / toplamOda

        } else {

            0
        }

        findViewById<TextView>(R.id.txtToplamOda)
            .text = "Toplam $toplamOda oda"

        findViewById<TextView>(R.id.txtBosOda)
            .text = bosOda.toString()

        findViewById<TextView>(R.id.txtRezerveOda)
            .text = rezerveOda.toString()

        findViewById<TextView>(R.id.txtDoluOda)
            .text = doluOda.toString()

        findViewById<TextView>(R.id.txtDoluluk)
            .text = "%$dolulukOrani"

        findViewById<ProgressBar>(R.id.progressDoluluk)
            .progress = dolulukOrani
    }

    override fun onDestroy() {

        db.close()

        super.onDestroy()
    }
}