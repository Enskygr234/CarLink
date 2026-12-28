# CarLink 0.4

Android teypler için neon mavi temalı araç arayüzü.
Android 5.0 ve üstü **her teyple** ve **her ekran boyutuyla** (800×480, 1024×600, 1280×720, 1920×720…) uyumlu.

## Bu sürümde çalışanlar
- Ana menü: saat, tarih, hava durumu (konumdan otomatik), araba görseli
- **GPS hız göstergesi**: anlık hız, ortalama hız, yolculuk mesafesi ve süresi
- Müzik kartı: oynat / durdur / ileri / geri (her müzik uygulamasıyla). İzin verilirse şarkı adı ve kapak da görünür
- Ses seviyesi kaydırıcısı, parlaklık, ekranı karartma
- Navigasyon, Müzik ve Telefon kısayolları (teypteki uygulamaları açar)
- Ayarlar: ekranı açık tut, ana ekran yap, yolculuğu sıfırla

## 0.2 ile gelenler: Araç verileri (OBD2)
- Bluetooth ELM327 adaptörü ile canlı hız, devir, motor sıcaklığı, akü voltajı, motor yükü, gaz pedalı, emme havası
- Anlık ve yolculuk boyu yakıt tüketimi (MAF yoksa MAP sensöründen hesaplanır)
- Arıza kodu tarama, Türkçe açıklama ve silme
- Kurulum: adaptörü arabaya tak, kontağı aç, teypte Bluetooth'tan eşleştir (PIN 1234),
  CarLink → Ayarlar → "OBD2 kullan"ı aç → OBD2 adaptörü'nden seç.

## 0.3 ile gelenler: Müzik ve navigasyon
- **Müzik çalar:** teyp hafızasındaki ve USB bellek / SD karttaki şarkılar, arama, karıştır, tekrar,
  arka planda çalma (navigasyona geçince durmaz), direksiyon tuşlarıyla kontrol
- **Navigasyon:** OpenStreetMap karanlık harita, adres arama, rota, Türkçe sesli yönlendirme,
  rotadan çıkınca yeniden hesaplama. Arama ve rota için internet gerekir; gezilen harita
  bölgeleri hafızaya alınır.

## 0.4 ile gelenler: Son dokunuşlar
- **Android Auto / CarPlay kartları:** teypte yüklü bağlantı uygulamasını (Open Headunit, TLink, ZLINK…)
  bulup doğrudan açar. CarLink'in kendisi Android Auto veya CarPlay alıcısı değildir.
- **Uygulamalar ekranı:** teypteki tüm uygulamalar CarLink'ten açılır
- **GPS durumu:** Ayarlar'da uydu sayısı ve sorunun nerede olduğu görünür
- Sinyal kesilince hız göstergesi eski hızda takılı kalmaz
- **OBD2 kullan** ayarı: adaptör yoksa Araç Bilgisi menüsü gizlenir

> 0.4'e geçerken teyp "uygulama yüklenmedi" derse önce eski CarLink'i kaldır, sonra yenisini kur.

## APK nasıl alınır? (Bilgisayar gerekmez, telefondan olur)
1. github.com'da ücretsiz hesap aç.
2. Yeni bir depo (repository) oluştur, adı `CarLink` olsun.
3. "Add file → Upload files" ile bu zip'in **içindeki** tüm dosya ve klasörleri yükle.
   (`.github` klasörü de gitmeli. Gizli klasörleri görmüyorsan aşağıdaki nota bak.)
4. Yükleyince GitHub otomatik derlemeye başlar. **Actions** sekmesinde "APK derle" işini aç.
5. Yaklaşık 5 dakika sonra yeşil tik çıkar. Aynı sayfanın altındaki **Artifacts** bölümünden `CarLink-apk` dosyasını indir.
6. İndirdiğin zip'in içindeki `app-debug.apk` dosyasını USB bellekle teybe at ve kur.
   (Teyp "bilinmeyen kaynak" uyarısı verirse izin ver.)

> Not: `.github` klasörü yüklenmezse depoda "Add file → Create new file" ile
> `.github/workflows/build.yml` adında bir dosya aç ve bu projedeki aynı dosyanın içeriğini yapıştır.

## Bilgisayarda Android Studio ile
Klasörü Android Studio'da aç → *Build → Build APK(s)*.
