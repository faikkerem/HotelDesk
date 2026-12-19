package com.example.hoteldesk

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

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

        val btnOdalar = findViewById<Button>(R.id.btnOdalar)

        val btnMusteriler = findViewById<Button>(
            R.id.btnMusteriler
        )

        btnOdalar.setOnClickListener {

            val intent = Intent(
                this,
                OdalarActivity::class.java
            )

            startActivity(intent)
        }

        btnMusteriler.setOnClickListener {

            val intent = Intent(
                this,
                MusterilerActivity::class.java
            )

            startActivity(intent)
        }
    }
}