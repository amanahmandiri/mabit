package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun UsageGuideDialog(onDismiss: () -> Unit) {
    val sections = listOf(
        "1. Siapkan data pasangan" to
            "Buka Profil, edit nama, kota, dan waktu pamit. Aktifkan pasangan yang ikut rotasi; slot yang tidak aktif tidak mendapat giliran.",
        "2. Atur urutan giliran" to
            "Buka Atur Rotasi, ketuk slot untuk memilih urutan pasangan. Pilih pola Jumat seperti biasa atau lama giliran berurutan 1–7 hari; masukkan jumlah hari 8–365 untuk pola lain. Tekan Terapkan Pola Otomatis agar berlaku terus sampai diubah. Untuk lokasi bersama, samakan nama kota tiap pasangan di Profil.",
        "3. Gunakan kalender" to
            "Pilih bulan dengan panah. Ketuk jadwal untuk melihat atau mengubah detailnya. Jika giliran tertunda, tandai alasannya agar catatan qadha dapat dikelola.",
        "4. Siapkan pamit dan safar" to
            "Di Adab Pamit, pilih jadwal yang sesuai lalu centang persiapan satu per satu. Ketuk ikon catatan untuk mengubah detail; buka bagian doa untuk membaca doa safar.",
        "5. Atur pengingat dan bagikan jadwal" to
            "Di Profil, aktifkan pengingat dan pilih waktunya. Saklar Bunyi mengaktifkan atau mematikan bunyi; atur kerasnya dengan slider Volume bunyi. Ada tombol Hentikan bunyi pada notifikasi yang sedang berbunyi, dan denting berhenti otomatis setelah 3 menit.",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Panduan Praktis",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Mulai dari Profil, atur rotasi, lalu gunakan kalender dan checklist untuk setiap giliran.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                sections.forEach { (title, description) ->
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "Data pasangan, jadwal, dan checklist saat ini disimpan di perangkat ini. Bagikan jadwal sebagai ringkasan teks bila perlu mengirimkannya ke keluarga.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Mengerti")
            }
        },
    )
}
