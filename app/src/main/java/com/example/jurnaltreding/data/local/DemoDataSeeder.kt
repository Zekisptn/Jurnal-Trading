package com.example.jurnaltreding.data.local

import com.example.jurnaltreding.data.datastore.DemoSeedState
import com.example.jurnaltreding.util.PasswordHasher
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Mengisi akun dan catatan contoh supaya aplikasi langsung terlihat berjalan saat didemokan.
 *
 * Harga beli/jual memakai harga penutupan asli dari Yahoo Finance pada tanggal terkait (diambil
 * 30 Nov 2026), jadi wajar jika dibandingkan dengan harga terkini di Dashboard. Tanggalnya
 * relatif terhadap hari ini supaya catatan terbaru selalu terlihat baru.
 *
 * Aman dipanggil berulang: tidak melakukan apa-apa jika versi seed sudah terbaru. Saat versi
 * naik, hanya catatan hasil seeder yang diganti (dikenali dari teks alasannya); catatan yang
 * dibuat user sendiri tidak disentuh.
 */
class DemoDataSeeder(
    private val userDao: UserDao,
    private val journalDao: JournalDao,
    private val seedState: DemoSeedState
) {

    suspend fun seedIfNeeded() {
        val existing = userDao.getByEmail(DEMO_EMAIL)
        if (existing != null && seedState.version() >= SEED_VERSION) return

        val userId = existing?.id ?: createDemoUser()
        val entries = sampleEntries(userId, LocalDate.now())
        if (existing != null) {
            journalDao.deleteByReasons(userId, entries.map { it.reason } + LEGACY_REASONS)
        }
        entries.forEach { journalDao.insert(it) }
        seedState.setVersion(SEED_VERSION)
    }

    private suspend fun createDemoUser(): Long {
        val salt = PasswordHasher.generateSalt()
        return userDao.insert(
            User(
                name = "Rama Investor",
                email = DEMO_EMAIL,
                passwordHash = PasswordHasher.hash(DEMO_PASSWORD, salt),
                salt = salt,
                investingStyle = "Swing trading, fokus saham blue chip"
            )
        )
    }

    private fun sampleEntries(userId: Long, today: LocalDate): List<JournalEntry> = listOf(
        // Posisi Closed (5 untung, 3 rugi; total +Rp621.500).
        closed(
            userId, today, "BBCA", 120, 6_325, 5, 95, 6_400, Emotion.YAKIN,
            "Fundamental kuat dan harga terkoreksi ke support. Laba bank stabil.",
            "Sesuai rencana, jual saat mendekati resisten. Disiplin target profit."
        ),
        closed(
            userId, today, "GOTO", 50, 30, 50, 20, 25, Emotion.FOMO,
            "Ikut-ikutan karena ramai dibicarakan di grup, belum cek laporan keuangan.",
            "Beli karena FOMO tanpa analisis. Lain kali tunggu konfirmasi sebelum masuk."
        ),
        closed(
            userId, today, "BBRI", 100, 3_230, 10, 70, 3_300, Emotion.YAKIN,
            "Segmen UMKM tumbuh, valuasi masih menarik dibanding sektor perbankan lain.",
            "Hasil bagus. Sabar menahan saat harga sempat turun sedikit."
        ),
        closed(
            userId, today, "TLKM", 90, 2_610, 8, 60, 2_250, Emotion.RAGU,
            "Harga sudah murah, tapi ragu karena tren turun belum berhenti.",
            "Ragu sejak awal dan tidak pasang stop loss. Rugi lebih dalam dari rencana."
        ),
        closed(
            userId, today, "ASII", 40, 4_560, 6, 12, 5_500, Emotion.YAKIN,
            "Penjualan kendaraan membaik dan dividen konsisten.",
            "Entry di area support dan keluar sesuai target. Pertahankan pola ini."
        ),
        closed(
            userId, today, "ADRO", 100, 2_550, 15, 90, 2_780, Emotion.FOMO,
            "Harga batu bara naik dan semua orang membeli, takut ketinggalan.",
            "Untung, tapi ini keberuntungan. Alasan masuknya tidak kuat."
        ),
        closed(
            userId, today, "UNVR", 55, 1_595, 10, 35, 1_425, Emotion.TAKUT,
            "Takut harga turun lebih jauh jadi buru-buru beli di harga yang dikira murah.",
            "Keputusan dipicu rasa takut, bukan data. Tren turun masih berlanjut."
        ),
        closed(
            userId, today, "BMRI", 40, 3_700, 4, 12, 3_920, Emotion.YAKIN,
            "Kredit tumbuh sehat dan rasio NPL rendah.",
            "Tepat. Cut profit saat sinyal melemah, tidak serakah."
        ),

        // Posisi Open.
        open(
            userId, today, "ANTM", 25, 2_720, 20, Emotion.RAGU,
            "Harga nikel mulai pulih, tapi belum yakin tren naiknya bertahan."
        ),
        open(
            userId, today, "ICBP", 12, 6_925, 3, Emotion.YAKIN,
            "Bisnis defensif dengan arus kas kuat, cocok untuk simpanan jangka menengah."
        ),
        open(
            userId, today, "MDKA", 6, 1_795, 12, Emotion.FOMO,
            "Emas naik terus, takut tidak kebagian momentum."
        ),
        open(
            userId, today, "BBCA", 2, 6_000, 5, Emotion.YAKIN,
            "Tambah posisi saat harga koreksi tipis. Rencana target di 6.500."
        )
    )

    /** Hari bursa pada [daysAgo] hari lalu; akhir pekan digeser ke Jumat sebelumnya. */
    private fun tradingDay(today: LocalDate, daysAgo: Long): LocalDate {
        var date = today.minusDays(daysAgo)
        while (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) {
            date = date.minusDays(1)
        }
        return date
    }

    private fun closed(
        userId: Long,
        today: LocalDate,
        code: String,
        buyDaysAgo: Long,
        buyPrice: Long,
        lots: Int,
        sellDaysAgo: Long,
        sellPrice: Long,
        emotion: Emotion,
        reason: String,
        evaluation: String
    ) = JournalEntry(
        userId = userId,
        stockCode = code,
        buyDate = tradingDay(today, buyDaysAgo),
        buyPrice = buyPrice,
        lots = lots,
        sellDate = tradingDay(today, sellDaysAgo),
        sellPrice = sellPrice,
        reason = reason,
        emotion = emotion,
        evaluation = evaluation
    )

    private fun open(
        userId: Long,
        today: LocalDate,
        code: String,
        buyDaysAgo: Long,
        buyPrice: Long,
        lots: Int,
        emotion: Emotion,
        reason: String
    ) = JournalEntry(
        userId = userId,
        stockCode = code,
        buyDate = tradingDay(today, buyDaysAgo),
        buyPrice = buyPrice,
        lots = lots,
        reason = reason,
        emotion = emotion
    )

    companion object {
        const val DEMO_EMAIL = "demo@jurnaltrading.id"
        const val DEMO_PASSWORD = "demo1234"

        /** Naikkan setiap kali isi data contoh diubah supaya perangkat lama ikut diperbarui. */
        private const val SEED_VERSION = 2

        /** Teks alasan dari versi seed lama yang sudah diganti; dipakai untuk membersihkan catatan lama. */
        private val LEGACY_REASONS = listOf(
            "Tambah posisi saat harga koreksi tipis. Rencana target di 10.200."
        )
    }
}
