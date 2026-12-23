# WA Button Sender (Android)

Aplikasi Android untuk menghantar mesej WhatsApp berbentuk soalan dengan **butang interaktif** menggunakan **Meta WhatsApp Cloud API** rasmi.

## Muat Turun APK (Android)
Muat turun terus fail `WA-Button-Sender.apk` daripada bahagian **Releases** di repo ini (atau klik terus fail `WA-Button-Sender.apk`), kemudian pasang pada telefon Android anda.

## Ciri-ciri Utama
- **Butang Jawapan (1–3 Butang)** di bawah teks soalan
- **Senarai Menu (Sehingga 10 Pilihan)**
- **Butang Pautan (CTA URL)** untuk membuka laman web / borang
- **Templat Rasmi** (`hello_world` dsb.) untuk memulakan perbualan baru
- **Pratonton Langsung** rupa mesej WhatsApp sebelum dihantar
- **Alternatif Tanpa API (`wa.me`)** untuk membuka WhatsApp biasa (teks bernombor)

## Cara Setup Ringkas
1. Daftar akaun percuma di [developers.facebook.com](https://developers.facebook.com) → **Create App (Business)** → tambah produk **WhatsApp**.
2. Di **WhatsApp → API Setup**, salin **Phone number ID** dan **Access Token**, lalu simpan di dalam aplikasi.
3. Tambah nombor penerima ujian di ruangan **To** pada halaman API Setup.
4. Hantar **Templat Rasmi** (`hello_world`) dahulu (atau minta penerima hantar mesej ke nombor ujian anda) untuk membuka tetingkap 24 jam, kemudian hantar mesej berbutang!
