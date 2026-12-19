# Quiz Mod (Fabric 26.3)

Mod Minecraft Fabric untuk **Minecraft 26.3**. Saat kamu **menghancurkan block, membunuh mob, atau berinteraksi dengan item/block**, muncul **GUI kuis** pengetahuan umum (geografi, matematika, sejarah, film, sains, dan lainnya).

- Jawab **benar** → aksi boleh lanjut dan kamu bebas kuis beberapa detik.
- Jawab **salah** atau **waktu habis** → **1 item acak hilang dari inventory-mu**.
- Ada **bar waktu** di GUI. Kalau GUI ditutup (Esc), waktu tetap berjalan; lakukan aksi lagi untuk membukanya kembali.
- Pemain yang **tidak** memasang mod di client tetap bisa main: kuis tampil di chat, jawab dengan klik pilihan atau `/jawab A` sampai `/jawab D`.

## Cara pasang (pemain)
1. Pasang [Fabric Loader](https://fabricmc.net/use/installer/) untuk Minecraft 26.3.
2. Taruh [Fabric API](https://modrinth.com/mod/fabric-api) dan `quizmod-x.y.z.jar` di folder `mods`.
3. Untuk server: pasang jar yang sama di server. Mod di client membuat GUI kuis tampil.

## Upload ke GitHub
Cara paling mudah (butuh [Git](https://git-scm.com/)):

```bash
cd quizmod
git init
git add .
git commit -m "Quiz Mod"
git branch -M main
git remote add origin https://github.com/USERNAME/NAMA-REPO.git
git push -u origin main
```

Setelah itu buka tab **Actions** di repo kamu. GitHub otomatis membangun mod, dan file `.jar` bisa diunduh dari **Artifacts**.

**Release otomatis:** `git tag v1.0.0 && git push origin v1.0.0` akan membuat GitHub Release berisi `.jar`.

> Jangan upload lewat tombol "Upload files" di website kalau bisa dihindari. Folder tersembunyi `.github` dan `gradle/wrapper` bisa tidak ikut terunggah. Pakai `git` atau GitHub Desktop.

## Build sendiri
Butuh JDK 25.

```bash
./gradlew build      # hasil di build/libs/
./gradlew runClient  # coba langsung di game
```

## Pengaturan
Saat pertama dijalankan, mod membuat dua file di folder `config`:

- `quizmod.json` mengatur peluang muncul kuis (`chance`), waktu menjawab (`answerSeconds`), jeda bebas kuis setelah benar (`graceSeconds`), jumlah item hilang (`itemsLostOnWrong`), dan pemicu mana saja yang aktif.
- `quizmod_questions.json` adalah bank soal. Tambah soal dengan format:

```json
{ "category": "Geografi", "question": "Ibu kota Jepang?", "options": ["Osaka", "Tokyo", "Kyoto"], "answer": 1 }
```
`answer` adalah nomor pilihan yang benar dimulai dari 0. Setiap soal boleh punya 2 sampai 4 pilihan, dan urutannya diacak otomatis saat ditampilkan.

## Struktur
- `src/main/java/.../QuizManager.java` : pemicu, timer, dan hukuman
- `src/main/java/.../network/` : paket server ↔ client
- `src/client/java/.../QuizScreen.java` : GUI kuis

Lisensi: MIT
