# Musiqa Pleyer — Android ilovasi

Android uchun musiqa pleyer ilovasi. Kotlin + Jetpack Compose asosida yozilgan.

## Ekranlar

- **Bosh sahifa** — so'nggi tinglangan qo'shiqlar, pleylistlar ro'yxati va mini-pleyer paneli.
- **Pleyer (Now Playing)** — to'liq ekranli pleyer: musiqaning "nafasiga" moslab sekin pulsatsiya qiluvchi animatsion fon, albom rasmi atrofidagi kengayib ketuvchi halqalar va ekvalayzer chiziqlari.
- **Pleylistlar** — foydalanuvchining pleylistlari va yangi pleylist yaratish.
- **Qidiruv** — qo'shiq/ijrochi qidirish, janrlar bo'yicha ko'rish, so'nggi qidiruvlar.

## Texnologiyalar

- Kotlin
- Jetpack Compose (Material 3)
- Navigation Compose

## Loyihani ochish

Android Studio (Koala yoki undan yangi versiya) orqali loyiha papkasini oching — Gradle avtomatik sinxronlanadi.

## APK qanday olinadi (kompyutersiz)

Bu repo har bir push'da GitHub Actions orqali avtomatik ravishda debug APK yig'adi:

1. Repo sahifasida **Actions** bo'limiga kiring.
2. Oxirgi (eng tepadagi) workflow natijasini oching.
3. Pastdagi **Artifacts** qismidan `musiqa-pleyer-debug-apk` faylini yuklab oling — ichida tayyor `.apk` bo'ladi.
4. APK faylni telefoningizga o'tkazib o'rnatsangiz bo'ladi (noma'lum manbalardan o'rnatishga ruxsat berish kerak bo'lishi mumkin).

## Keyingi qadamlar (TODO)

- Haqiqiy audio ijro etish (`MediaPlayer` / `ExoPlayer`) qo'shish.
- Pleyer ekranidagi ekvalayzer animatsiyasini `android.media.audiofx.Visualizer` orqali jonli audio signaliga ulash — shunda har bir qo'shiq o'ziga xos animatsiya beradi.
- Telefon xotirasidagi mp3 fayllarni skanerlash va ro'yxatga chiqarish.
- Pleylistlarni saqlash uchun lokal baza (Room).
