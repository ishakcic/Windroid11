# PC Launcher

1. Bu klasörü GitHub'da yeni bir repoya yükle (zip'i aç, içindekileri repo köküne koy; `.github` klasörü dahil).
2. GitHub > Actions > "Build APK" çalışır (veya "Run workflow").
3. Bitince çalıştırmanın altındaki **PCLauncher-debug-apk** artifact'ını indir, zip'ten app-debug.apk çıkar, kur.
4. Ana ekran tuşuna basınca varsayılan launcher olarak seç.

Yüzen pencere: Geliştirici seçenekleri > "Freeform pencereleri etkinleştir" açık olmalı.

Root (APatch/KernelSU/Magisk) varsa uygulama açılışta root izni ister ve şunlar açılır:
Wi-Fi aç/kapat + parolayla ağa bağlanma, mobil etkin nokta, Bluetooth aç/kapat, sessiz kurulum/kaldırma,
gerçek CPU/disk/işlem listesi (Görev Yöneticisi), Görevi sonlandır (force-stop / kill).
Root yoksa uygulama önceki sistem-panel yöntemlerine döner.

Windows deneyimi: açılış animasyonu > kilit ekranı > oturum açma > masaüstü. Başlat > güç düğmesinden Uyku/Kapat/Yeniden başlat/Kilitle.
Donatılar: Not Defteri, Hesap Makinesi, Komut İstemi, Paint, Microsoft Edge, Geri Dönüşüm Kutusu (Dosya Gezgini'nde Sil artık kutuya taşır).

## Güncelleme sistemi (otomatik sürüm)
- Her `git push` (main) GitHub Actions'ı çalıştırır: sürüm **1.0.<çalıştırma no>** olur, imzalı APK derlenir ve **Releases** sayfasına `v1.0.N` etiketiyle yüklenir.
- Uygulama, kendi deposunu (`GITHUB_REPOSITORY`) APK'ya gömülü bilir. APK'yı kime gönderirsen o da aynı depodan güncellenir; Ayarlar > Bilgisayar Güncellemesi sayfası sürümü gösterir, denetler, indirir, doğrular (paket adı + sürüm + imza) ve kurar.
- Depo **herkese açık** olmalı (özelse Ayarlar > Bilgisayar Güncellemesi > Kaynağı değiştir'den erişim anahtarı girilir).
- Tüm sürümler `keystore/pclauncher.p12` ile imzalanır; bu dosyayı değiştirme/silme, yoksa güncellemeler üstüne kurulmaz.
- Önceki (farklı imzalı) bir sürüm kuruluysa bir kez kaldırıp bu sürümü kurman gerekir.
