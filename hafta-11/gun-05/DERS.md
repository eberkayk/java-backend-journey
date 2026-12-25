# Hafta 11 · Gün 5 (Gün 66) — Deploy + README

**Bugünün hedefi:**
1. `randevu-api`'yi internette açılan bir adrese koymak.
2. Projenin README'sini yazmak (işverenin ilk okuyacağı sayfa).
3. Bir ağaç problemi, bir SQL.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Konu **yeni** → adımları ben veriyorum.
- Şifreleri ve veritabanı adresini chat'e, koda veya README'ye **yapıştırma**.
- Takılırsan "1 ipucu ver" de.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** `employee` tablosu:

| employee_id | department_id | primary_flag |
| ----------- | ------------- | ------------ |
| 1           | 1             | N            |
| 2           | 1             | Y            |
| 2           | 2             | N            |

Tek departmanı olan çalışanı bulmak istiyoruz (doğru cevap: 1). Bu sorgu hangi `employee_id`'yi döner, neden?
```sql
SELECT employee_id
FROM employee
WHERE primary_flag = 'Y'
GROUP BY employee_id
HAVING COUNT(*) = 1;
```

**S2.** Ayar dosyasında şu satır var:
```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/randevu}
```
Uygulamanın container'ını başka bir şirketin sunucusunda açtık ve `DB_URL` vermeyi unuttuk. Ne olur?

**S3.** `V5__users.sql` `admin` kullanıcısını ekliyor ve veritabanında zaten çalıştı. Admin şifresini değiştirmek için bu dosyadaki hash'i değiştirip uygulamayı yeniden başlattık. Ne olur?

---

## 1. Deploy

### 1.1 Ne demek?

Uygulama şu an senin bilgisayarında çalışıyor. Bilgisayarı kapatınca kimse ulaşamaz. **Deploy**, uygulamayı sürekli internete bağlı başka bir makinede çalıştırmaktır.

İki şeye yer lazım, compose'daki iki servis gibi:

| Ne         | Nerede | Ücretsiz planın sınırı                                                          |
| ---------- | ------ | ------------------------------------------------------------------------------- |
| Uygulama   | Render | 15 dk istek gelmezse uyur, sonraki ilk istek yavaş açılır                       |
| Veritabanı | Neon   | 5 dk kullanılmazsa uyur, proje başına 1 GB                                      |

Render'ın kendi ücretsiz Postgres'i 30 gün sonra siliniyor. CV'deki link ölmesin diye veritabanını Neon'da açıyoruz.

### 1.2 Kodda değişecekler

`application.properties`:
```properties
spring.datasource.username=${DB_USERNAME:postgres}
server.port=${PORT:8080}
server.forward-headers-strategy=framework
```

| Satır                      | Neden                                                                                      |
| -------------------------- | ------------------------------------------------------------------------------------------ |
| `DB_USERNAME`              | Neon'daki kullanıcının adı `postgres` değil                                                |
| `PORT`                     | Hangi portun dinleneceğini Render `PORT` değişkeniyle söylüyor                             |
| `forward-headers-strategy` | Dışarısı `https`, Render'dan uygulamaya `http`. Uygulama dış adresi başlıklardan öğrensin  |

`Dockerfile`:
```dockerfile
RUN sh ./mvnw package -DskipTests
```
`mvnw` git'te "çalıştırılabilir" olarak işaretli değil. Linux'ta `./mvnw` "Permission denied" verir. `sh ./mvnw` ise dosyayı `sh` programına okutur. `ci.yml`'deki `sh` de bu yüzdendi.

### 1.3 Neon (veritabanı)

1. neon.com → GitHub ile giriş → yeni proje, bölge **Frankfurt**.
2. **Connect** → **Connection pooling kapalı** (Flyway doğrudan bağlantı ister).
3. Gösterilen adresin parçaları:
```
postgresql://KULLANICI:SIFRE@HOST/VERITABANI?sslmode=require...
```

| Render'daki değişken | Değer                                                |
| -------------------- | ---------------------------------------------------- |
| `DB_URL`             | `jdbc:postgresql://HOST/VERITABANI?sslmode=require`  |
| `DB_USERNAME`        | KULLANICI                                            |
| `DB_PASSWORD`        | SIFRE                                                |
| `JWT_SECRET`         | yeni, rastgele, en az 32 karakter                    |

Java'daki sürücü `KULLANICI:SIFRE@` kısmını adresin içinde kabul etmez, o yüzden ayrı veriyoruz.

### 1.4 Render (uygulama)

New → Web Service → GitHub repo'su, sonra:

| Alan                  | Değer                                         |
| --------------------- | --------------------------------------------- |
| Language              | Docker                                        |
| Region                | Frankfurt                                     |
| Root Directory        | `projects/randevu-api`                        |
| Instance Type         | Free                                          |
| Environment Variables | yukarıdaki 4 değişken                         |

Root Directory alanı formda yoksa: servis oluştuktan sonra Settings → Build.

Settings → Auto-Deploy → **After CI Checks Pass**: testler kırmızıysa yeni sürüm yayına çıkmaz.

### 1.5 Canlıdaki admin şifresi

`admin` / `admin123` bu herkese açık repo'nun ders notlarında yazıyor. Canlıda değiştirmezsen herkes admin olur. Neon → SQL Editor:
```sql
CREATE EXTENSION IF NOT EXISTS pgcrypto;

UPDATE users
SET password = crypt('YENI_SIFRE', gen_salt('bf'))
WHERE username = 'admin';
```
`gen_salt('bf')` BCrypt hash'i üretir. `V5` dosyasına dokunmuyoruz.

---

## 2. README

Yeri: `projects/randevu-api/README.md`. **İngilizce**, sen yazıyorsun. Kısa olsun, okuyan bir dakikada anlasın.

| Bölüm           | İçinde ne var                                                          |
| --------------- | ---------------------------------------------------------------------- |
| Başlık          | Proje adı + ne yaptığını anlatan 1-2 cümle                             |
| Live demo       | Swagger linki, "first request may be slow" notu, demo kullanıcı (`ali`) |
| Features        | 4-6 madde (çakışma kontrolü, roller, sayfalama...)                     |
| Tech stack      | Tek satır                                                              |
| Run locally     | `DB_PASSWORD` ve `JWT_SECRET` ayarla, `docker compose up -d --build`   |
| Endpoints       | Tablo: method, path, kim çağırabilir                                   |
| Tests           | Nasıl çalışır, Docker gerektiği, CI                                    |

Admin şifresi README'ye **yazılmaz**. Kök `README.md`'deki Projeler tablosuna da bir satır eklenir.

---

## Görevler (chat'te sırayla)

- **A.** Kodu deploy'a hazırla (4 satır), yerelde dene, push'la.
- **B.** Neon'da veritabanını aç.
- **C.** Render'da uygulamayı aç, canlı Swagger'ı gör.
- **D.** Admin şifresini değiştir, eskisinin 401 verdiğini gör.
- **E.** README.

---

## Görev F — Algoritma + SQL

**F1.** LeetCode **112 — Path Sum** (Easy). Kökten bir **yaprağa** (çocuğu olmayan düğüm) inen ve toplamı `targetSum` olan bir yol varsa `true`.
```
      5
     / \
    4   8
   /   / \
  11  13  4        targetSum = 20  -> true (5 + 4 + 11)
```
Önce chat'e: (a) 5'ten 4'e indiğimizde geriye hangi toplam kalır? (b) `targetSum = 9` olsaydı 5 + 4 = 9 cevabı `true` yapar mı, neden?

**F2.** LeetCode SQL **1731 — The Number of Employees Which Report to Each Employee** (Easy, PostgreSQL). Her yönetici için: ona bağlı kişi sayısı ve bu kişilerin yaş ortalaması (yuvarlanmış).
Önce chat'e: (a) aynı tabloyu iki kez kullanacağız; hangi kopyanın hangi sütunu ötekinin hangi sütununa eşit? (b) ortalama kimin yaşından alınıyor, yöneticinin mi bağlı kişilerin mi?

---

## Kağıda Yaz

```
DEPLOY
Deploy = uygulamayı sürekli açık, internete bağlı bir makinede çalıştırmak
Aynı image, farklı ortam değişkenleri (DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET, PORT)
Şifreler kodda değil, sunucunun ortam değişkenlerinde
Port sunucudan gelir: server.port=${PORT:8080}
Canlıda varsayılan/bilinen şifre BIRAKILMAZ
Çalışmış migration değiştirilmez
Sıra: push -> CI yeşil -> deploy
```

---

## Gün Sonu

- [x] S1–S3 ve A–D bitti, canlı link açılıyor
- [x] README + kök README satırı
- [x] F1, F2 Accepted
- [x] Commit + push, CI yeşil
- [x] ILERLEME.md Gün 66
