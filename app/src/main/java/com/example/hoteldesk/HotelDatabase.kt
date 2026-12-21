package com.example.hoteldesk

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class Oda(
    val id: Long,
    val odaNo: String,
    val odaTipi: String,
    val fiyatKurus: Long,
    val dolu: Boolean,
    val rezerve: Boolean = false
)

data class Musteri(
    val id: Long,
    val adSoyad: String,
    val telefon: String,
    val email: String
)

data class Rezervasyon(
    val id: Long,
    val musteriAdi: String,
    val odaNo: String,
    val girisTarihi: String,
    val cikisTarihi: String,
    val toplamTutarKurus: Long,
    val durum: String
)

fun bugunTarihi(): String {

    return SimpleDateFormat(
        "yyyy-MM-dd", Locale.US
    ).format(Date())
}

fun geceSayisi(giris: String, cikis: String): Long {

    val format = SimpleDateFormat(
        "yyyy-MM-dd", Locale.US
    ).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }

    val tarihDeseni = Regex("\\d{4}-\\d{2}-\\d{2}")

    require(tarihDeseni.matches(giris))
    require(tarihDeseni.matches(cikis))

    val baslangic = format.parse(giris)
        ?: throw IllegalArgumentException("Geçersiz tarih")

    val bitis = format.parse(cikis)
        ?: throw IllegalArgumentException("Geçersiz tarih")

    return (bitis.time - baslangic.time) / 86400000L
}

class HotelDatabase(context: Context) :
    SQLiteOpenHelper(context, "hoteldesk.db", null, 1) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            """
            CREATE TABLE odalar (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                oda_no TEXT NOT NULL COLLATE NOCASE UNIQUE,
                oda_tipi TEXT NOT NULL,
                fiyat_kurus INTEGER NOT NULL CHECK(fiyat_kurus > 0)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE musteriler (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                ad_soyad TEXT NOT NULL,
                telefon TEXT NOT NULL,
                email TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE rezervasyonlar (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                musteri_id INTEGER NOT NULL,
                oda_id INTEGER NOT NULL,
                giris_tarihi TEXT NOT NULL,
                cikis_tarihi TEXT NOT NULL,
                gecelik_fiyat_kurus INTEGER NOT NULL,
                toplam_tutar_kurus INTEGER NOT NULL,
                durum TEXT NOT NULL DEFAULT 'BEKLIYOR',
                CHECK(cikis_tarihi > giris_tarihi),
                CHECK(durum IN (
                    'BEKLIYOR',
                    'GIRIS_YAPILDI',
                    'TAMAMLANDI',
                    'IPTAL'
                )),
                FOREIGN KEY (musteri_id) REFERENCES musteriler(id),
                FOREIGN KEY (oda_id) REFERENCES odalar(id)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        throw IllegalStateException(
            "Veritabanı güncellemesi henüz tanımlanmadı."
        )
    }

    // ODA İŞLEMLERİ

    fun odaEkle(
        odaNo: String,
        odaTipi: String,
        fiyatKurus: Long
    ): Long {

        val values = ContentValues().apply {
            put("oda_no", odaNo)
            put("oda_tipi", odaTipi)
            put("fiyat_kurus", fiyatKurus)
        }

        return writableDatabase.insertOrThrow(
            "odalar", null, values
        )
    }

    fun odaListele(): List<Oda> {

        val odalar = mutableListOf<Oda>()
        val bugun = bugunTarihi()

        val sorgu = """
            SELECT o.id, o.oda_no, o.oda_tipi, o.fiyat_kurus,
            EXISTS(
                SELECT 1 FROM rezervasyonlar r
                WHERE r.oda_id = o.id
                AND r.durum = 'GIRIS_YAPILDI'
            ) AS dolu,
            EXISTS(
                SELECT 1 FROM rezervasyonlar r
                WHERE r.oda_id = o.id
                AND r.durum = 'BEKLIYOR'
                AND r.giris_tarihi <= ?
                AND r.cikis_tarihi > ?
            ) AS rezerve
            FROM odalar o
            ORDER BY o.oda_no COLLATE NOCASE
        """.trimIndent()

        readableDatabase.rawQuery(
            sorgu,
            arrayOf(bugun, bugun)
        ).use { cursor ->

            while (cursor.moveToNext()) {

                odalar.add(
                    Oda(
                        id = cursor.getLong(0),
                        odaNo = cursor.getString(1),
                        odaTipi = cursor.getString(2),
                        fiyatKurus = cursor.getLong(3),
                        dolu = cursor.getInt(4) == 1,
                        rezerve = cursor.getInt(5) == 1
                    )
                )
            }
        }

        return odalar
    }

    fun odaGuncelle(
        id: Long,
        odaNo: String,
        odaTipi: String,
        fiyatKurus: Long
    ): Int {

        val values = ContentValues().apply {
            put("oda_no", odaNo)
            put("oda_tipi", odaTipi)
            put("fiyat_kurus", fiyatKurus)
        }

        return writableDatabase.update(
            "odalar",
            values,
            "id = ?",
            arrayOf(id.toString())
        )
    }

    fun odaSil(id: Long): Int {

        return writableDatabase.delete(
            "odalar",
            "id = ?",
            arrayOf(id.toString())
        )
    }

    // MÜŞTERİ İŞLEMLERİ

    fun musteriEkle(
        adSoyad: String,
        telefon: String,
        email: String
    ): Long {

        val values = ContentValues().apply {
            put("ad_soyad", adSoyad)
            put("telefon", telefon)
            put("email", email)
        }

        return writableDatabase.insertOrThrow(
            "musteriler", null, values
        )
    }

    fun musteriListele(): List<Musteri> {

        val musteriler = mutableListOf<Musteri>()

        val sorgu = """
            SELECT id, ad_soyad, telefon, email
            FROM musteriler
            ORDER BY ad_soyad COLLATE NOCASE
        """.trimIndent()

        readableDatabase.rawQuery(sorgu, null).use { cursor ->

            while (cursor.moveToNext()) {

                musteriler.add(
                    Musteri(
                        id = cursor.getLong(0),
                        adSoyad = cursor.getString(1),
                        telefon = cursor.getString(2),
                        email = cursor.getString(3) ?: ""
                    )
                )
            }
        }

        return musteriler
    }

    fun musteriGuncelle(
        id: Long,
        adSoyad: String,
        telefon: String,
        email: String
    ): Int {

        val values = ContentValues().apply {
            put("ad_soyad", adSoyad)
            put("telefon", telefon)
            put("email", email)
        }

        return writableDatabase.update(
            "musteriler",
            values,
            "id = ?",
            arrayOf(id.toString())
        )
    }

    fun musteriSil(id: Long): Int {

        return writableDatabase.delete(
            "musteriler",
            "id = ?",
            arrayOf(id.toString())
        )
    }

    // REZERVASYON İŞLEMLERİ

    private fun cakismaVarMi(
        db: SQLiteDatabase,
        odaId: Long,
        giris: String,
        cikis: String
    ): Boolean {

        val sorgu = """
            SELECT id FROM rezervasyonlar
            WHERE oda_id = ?
            AND durum IN ('BEKLIYOR', 'GIRIS_YAPILDI')
            AND giris_tarihi < ?
            AND cikis_tarihi > ?
            LIMIT 1
        """.trimIndent()

        return db.rawQuery(
            sorgu,
            arrayOf(odaId.toString(), cikis, giris)
        ).use { cursor ->
            cursor.moveToFirst()
        }
    }

    fun odaMusaitMi(
        odaId: Long,
        giris: String,
        cikis: String
    ): Boolean {

        return !cakismaVarMi(
            readableDatabase,
            odaId,
            giris,
            cikis
        )
    }

    fun rezervasyonEkle(
        musteriId: Long,
        odaId: Long,
        giris: String,
        cikis: String
    ): Long {

        val gece = geceSayisi(giris, cikis)

        require(gece > 0) {
            "Çıkış tarihi giriş tarihinden sonra olmalıdır."
        }

        val db = writableDatabase

        db.beginTransaction()

        try {

            if (cakismaVarMi(db, odaId, giris, cikis)) {

                throw IllegalStateException(
                    "Bu oda seçilen tarihlerde müsait değil."
                )
            }

            val fiyat = db.rawQuery(
                "SELECT fiyat_kurus FROM odalar WHERE id = ?",
                arrayOf(odaId.toString())
            ).use { cursor ->

                if (!cursor.moveToFirst()) {

                    throw IllegalStateException(
                        "Oda bulunamadı."
                    )
                }

                cursor.getLong(0)
            }

            val toplam = Math.multiplyExact(fiyat, gece)

            val values = ContentValues().apply {
                put("musteri_id", musteriId)
                put("oda_id", odaId)
                put("giris_tarihi", giris)
                put("cikis_tarihi", cikis)
                put("gecelik_fiyat_kurus", fiyat)
                put("toplam_tutar_kurus", toplam)
                put("durum", "BEKLIYOR")
            }

            val id = db.insertOrThrow(
                "rezervasyonlar",
                null,
                values
            )

            db.setTransactionSuccessful()

            return id

        } finally {
            db.endTransaction()
        }
    }

    fun rezervasyonListele(): List<Rezervasyon> {

        val rezervasyonlar = mutableListOf<Rezervasyon>()

        val sorgu = """
            SELECT r.id, m.ad_soyad, o.oda_no,
            r.giris_tarihi, r.cikis_tarihi,
            r.toplam_tutar_kurus, r.durum
            FROM rezervasyonlar r
            INNER JOIN musteriler m ON r.musteri_id = m.id
            INNER JOIN odalar o ON r.oda_id = o.id
            ORDER BY r.giris_tarihi DESC, r.id DESC
        """.trimIndent()

        readableDatabase.rawQuery(sorgu, null).use { cursor ->

            while (cursor.moveToNext()) {

                rezervasyonlar.add(
                    Rezervasyon(
                        id = cursor.getLong(0),
                        musteriAdi = cursor.getString(1),
                        odaNo = cursor.getString(2),
                        girisTarihi = cursor.getString(3),
                        cikisTarihi = cursor.getString(4),
                        toplamTutarKurus = cursor.getLong(5),
                        durum = cursor.getString(6)
                    )
                )
            }
        }

        return rezervasyonlar
    }

    fun rezervasyonDurumGuncelle(
        id: Long,
        yeniDurum: String
    ) {

        val db = writableDatabase

        db.beginTransaction()

        try {

            val sorgu = """
                SELECT durum, oda_id,
                giris_tarihi, cikis_tarihi
                FROM rezervasyonlar
                WHERE id = ?
            """.trimIndent()

            db.rawQuery(
                sorgu,
                arrayOf(id.toString())
            ).use { cursor ->

                if (!cursor.moveToFirst()) {

                    throw IllegalStateException(
                        "Rezervasyon bulunamadı."
                    )
                }

                val mevcutDurum = cursor.getString(0)
                val odaId = cursor.getLong(1)
                val giris = cursor.getString(2)
                val cikis = cursor.getString(3)
                val bugun = bugunTarihi()

                when (yeniDurum) {

                    "GIRIS_YAPILDI" -> {

                        if (mevcutDurum != "BEKLIYOR") {

                            throw IllegalStateException(
                                "Bu rezervasyona giriş yapılamaz."
                            )
                        }

                        if (bugun < giris || bugun >= cikis) {

                            throw IllegalStateException(
                                "Bugün rezervasyon tarihleri içinde değil."
                            )
                        }

                        val odaDolu = db.rawQuery(
                            """
                            SELECT id FROM rezervasyonlar
                            WHERE oda_id = ?
                            AND durum = 'GIRIS_YAPILDI'
                            AND id != ?
                            LIMIT 1
                            """.trimIndent(),
                            arrayOf(
                                odaId.toString(),
                                id.toString()
                            )
                        ).use { kontrol ->

                            kontrol.moveToFirst()
                        }

                        if (odaDolu) {

                            throw IllegalStateException(
                                "Odada halen başka bir müşteri konaklıyor."
                            )
                        }
                    }

                    "TAMAMLANDI" -> {

                        if (mevcutDurum != "GIRIS_YAPILDI") {

                            throw IllegalStateException(
                                "Önce check-in yapılmalıdır."
                            )
                        }
                    }

                    "IPTAL" -> {

                        if (mevcutDurum != "BEKLIYOR") {

                            throw IllegalStateException(
                                "Yalnızca bekleyen rezervasyon iptal edilebilir."
                            )
                        }
                    }

                    else -> {

                        throw IllegalStateException(
                            "Geçersiz rezervasyon durumu."
                        )
                    }
                }
            }

            val values = ContentValues().apply {
                put("durum", yeniDurum)
            }

            db.update(
                "rezervasyonlar",
                values,
                "id = ?",
                arrayOf(id.toString())
            )

            db.setTransactionSuccessful()

        } finally {

            db.endTransaction()
        }
    }
}