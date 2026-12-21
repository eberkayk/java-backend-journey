# Hafta 11 · Gün 1 (Gün 62) — Docker'a giriş: veritabanını kutuya koymak

**Hafta 11 planı** (5 ders + 1 sınav):

| Gün | Konu                                                                    |
| --- | ----------------------------------------------------------------------- |
| 62  | Docker temelleri: image, container, port, volume. Postgres container'da |
| 63  | Dockerfile (uygulamayı kutuya koymak) + docker compose (tek komut)      |
| 64  | Testcontainers (hafif) + logging                                        |
| 65  | Swagger/OpenAPI + GitHub Actions (CI)                                   |
| 66  | Deploy (canlı link) + README                                            |
| 67  | Hafta 11 sınavı                                                         |

**Bugünün hedefi:**
1. Docker'ı kurmak.
2. Docker'ın **neden** var olduğunu anlamak.
3. `randevu-api`'yi bilgisayarındaki Postgres yerine **container'daki** Postgres'e bağlamak.
4. Container silinince verinin ne olduğunu görmek (volume).

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Konu **yeni** → planı ve komutları ben veriyorum.
- Bugün Docker komutlarını **PowerShell**'de çalıştır (IntelliJ Terminal → PowerShell). Sebep: Git Bash `/var/lib/...` gibi yolları kendi klasörüne çeviriyor, Docker komutu bozuluyor. `curl`'ler yine Git Bash'te.
- Takılırsan "1 ipucu ver" de.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.**
```java
.requestMatchers(HttpMethod.GET, "/barbers/**").permitAll()
.requestMatchers("/barbers/**").hasRole("ADMIN")
.anyRequest().authenticated()
```
Geçerli bir `ali` (rol `USER`) bileti ile `GET /appointments` atılıyor. Kaç döner: 200, 401, 403?

**S2.** Flyway klasöründe `V1`…`V5` var, hepsi DB'de çalışmış. Sen `V3__barber_services.sql`'in içine bir boşluk ekleyip uygulamayı başlatıyorsun. Ne olur?

**S3.** `application.properties`'te:
```properties
spring.datasource.password=${DB_PASSWORD}
```
Bu satır şifreyi nereden okuyor? Şifre neden doğrudan buraya yazılmıyor? (Bir cümle.)

---

## 1. Ders

### 1.1 Sorun: "Bende çalışıyordu"

`randevu-api`'yi bir arkadaşına verdiğini düşün. Kodu indirdi, çalıştırdı:
```
Connection to localhost:5432 refused
```
Çünkü onda PostgreSQL yok. Kuracak: hangi sürüm? Sende 18. O 15 kurarsa? Şifre? `randevu` veritabanını kim oluşturacak? Port başka bir programda doluysa?

Gerçek bir şirkette bu her gün olur: yeni gelen geliştirici, test sunucusu, canlı sunucu. Hepsinde **aynı ortamı** elle kurmak hem uzun hem hataya açık.

Docker'ın çözümü: **programı, çalışması için gereken her şeyle birlikte bir kutuya koy.** Kutuyu kim çalıştırırsa çalıştırsın, içi aynı.

### 1.2 Image ve container = class ve nesne

İki kelime öğreneceğiz. Java'dan bildiğin bir şeye çok benziyor:

| Docker        | Java karşılığı | Ne?                                                        |
| ------------- | -------------- | ---------------------------------------------------------- |
| **image**     | class          | Kalıp. Salt okunur. "Postgres 18 + Linux'un gereken kısmı" |
| **container** | nesne (`new`)  | Kalıptan üretilmiş, **çalışan** bir kopya                  |

```
Image:      postgres:18              (bir kere indirilir)
Container:  randevu-db   ← postgres:18'den üretildi, çalışıyor
            test-db      ← aynı image'dan ikinci bir kopya, ayrı verisi var
```
Bir class'tan istediğin kadar nesne üretirsin; bir image'dan istediğin kadar container çalıştırırsın. Nesneyi silmek class'ı silmez; container'ı silmek image'ı silmez.

Image'lar nereden geliyor? **Docker Hub** adlı bir depodan (Maven Central'ın Docker karşılığı). `postgres:18` → "postgres" image'ının "18" etiketi.

### 1.3 Container bir sanal bilgisayar mı?

Hayır, daha hafif. Sanal makine bütün bir işletim sistemini açar (dakikalar, GB'lar). Container, bilgisayarının çekirdeğini paylaşır, sadece programın ihtiyacı olan dosyaları taşır (saniyeler). Windows'ta Docker, arkada küçük bir Linux (WSL 2) çalıştırır; container'lar onun içinde döner. Bunu bilmen yeterli.

### 1.4 Port: kutunun kapısı

Container kendi içinde ayrı bir dünya. İçindeki Postgres **5432**'yi dinliyor ama bu, container'ın **içindeki** 5432. Senin bilgisayarından ulaşmak için bir kapı açman lazım:

```
-p 5433:5432
   │     └── container içindeki port (Postgres hep burada)
   └──────── senin bilgisayarındaki port (sen seçersin)
```
Neden 5433? Çünkü senin bilgisayarında kurulu Postgres 18 zaten **5432**'de. İki program aynı portu tutamaz. Container'ınkini 5433'ten açıyoruz, ikisi yan yana çalışır.

Ev benzetmesi: container bir apartman dairesi, içerideki 5432 daire numarası. `-p 5433:5432` = "apartmanın 5433 numaralı dış kapısına gelen, içerideki 5432 numaralı daireye gitsin".

### 1.5 Volume: kutunun dışındaki dolap

Container silinince **içindeki her şey silinir**, veritabanı dosyaları dahil. Veritabanı için bu felaket.

Çözüm: veriyi container'ın içine değil, Docker'ın sakladığı ayrı bir yere, bir **volume**'a yazdır:
```
-v randevu-data:/var/lib/postgresql
   │            └── container içinde Postgres'in veri yazdığı klasör
   └─────────────── volume'un adı (Docker kendisi saklar)
```
Container silinir, volume kalır. Yeni container aynı volume'u takarsa veri geri gelir. (Bugün Görev D'de canlı göreceksin.)

### 1.6 Ortam değişkenleri: kutuya ayar vermek

Postgres image'ı ilk açılışta bazı ayarlar bekler. Bunları `-e` ile verirsin:
```
-e POSTGRES_PASSWORD=...     postgres kullanıcısının şifresi (zorunlu)
-e POSTGRES_DB=randevu       ilk açılışta bu veritabanını oluştur
```
Bu, uygulamandaki `${DB_PASSWORD}` ile aynı fikir: ayar koda/image'a gömülmez, dışarıdan verilir.

### 1.7 Bugünün tam komutu (parça parça)

```
docker run --name randevu-db -e POSTGRES_PASSWORD=$env:DB_PASSWORD -e POSTGRES_DB=randevu -p 5433:5432 -v randevu-data:/var/lib/postgresql -d postgres:18
```

| Parça                                   | Anlamı                                                           |
| --------------------------------------- | ---------------------------------------------------------------- |
| `docker run`                            | image'dan yeni container üret ve başlat (`new` + çalıştır)       |
| `--name randevu-db`                     | container'ın adı (yoksa Docker rastgele ad verir)                |
| `-e POSTGRES_PASSWORD=$env:DB_PASSWORD` | şifre = senin `DB_PASSWORD` ortam değişkenin (PowerShell yazımı) |
| `-e POSTGRES_DB=randevu`                | `randevu` veritabanını oluştur                                   |
| `-p 5433:5432`                          | dış 5433 → iç 5432                                               |
| `-v randevu-data:/var/lib/postgresql`   | veriyi `randevu-data` volume'una yaz                             |
| `-d`                                    | arka planda çalış (terminali kilitleme)                          |
| `postgres:18`                           | hangi image (yoksa Docker Hub'dan indirir)                       |

**Not:** Postgres 18 image'ında veri klasörü `/var/lib/postgresql`. İnternette eski örneklerde `/var/lib/postgresql/data` görürsen o 17 ve öncesi için.

### 1.8 Bugünkü komut listesi

| Komut                                 | Ne yapar                                   | Java benzetmesi        |
| ------------------------------------- | ------------------------------------------ | ---------------------- |
| `docker run ...`                      | image → yeni container                     | `new`                  |
| `docker ps`                           | çalışan container'lar                      |                        |
| `docker ps -a`                        | durmuşlar dahil hepsi                      |                        |
| `docker images`                       | bilgisayardaki image'lar                   | elindeki class'lar     |
| `docker logs randevu-db`              | container'ın konsol çıktısı                | IntelliJ Run penceresi |
| `docker stop randevu-db`              | durdur (silinmez)                          |                        |
| `docker start randevu-db`             | durmuş olanı tekrar başlat                 |                        |
| `docker rm -f randevu-db`             | sil (çalışıyorsa önce durdurur)            | nesneyi çöpe atmak     |
| `docker exec -it randevu-db psql ...` | çalışan container'ın içinde komut çalıştır |                        |
| `docker volume ls`                    | volume'lar                                 |                        |

---

## Görev A — Kurulum

**A1.** Bilgisayarında `docker` adında bir **npm paketi** var (Docker değil, alakasız bir doküman aracı). Gerçek Docker'ın önünü kesmesin diye sil (PowerShell):
```
npm uninstall -g docker
```

**A2.** https://www.docker.com/products/docker-desktop → **Download for Windows – AMD64**. Kurulumda **"Use WSL 2 instead of Hyper-V"** işaretli kalsın. İsterse bilgisayarı yeniden başlat.

**A3.** Docker Desktop'ı aç. Şartları kabul et. Giriş yapmak **zorunlu değil** (Skip). Sol altta **"Engine running"** yazana kadar bekle.

**A4.** **Yeni** bir PowerShell aç:
```
docker --version
docker run hello-world
```
→ chat'e: sürüm satırı ne yazıyor? `hello-world` çıktısında "Hello from Docker!" var mı?

**A5.** `hello-world` çıktısının ortasında Docker'ın yaptığı 4 adım yazıyor. Oku. Sonra:
```
docker ps
docker ps -a
docker images
```
→ chat'e: (a) `docker ps` boş mu? (b) `docker ps -a`'da hello-world container'ı hangi durumda (STATUS)? (c) Neden çalışmıyor olabilir? (İpucu: o program ne yapıp bitti?)

---

## Görev B — Postgres container'da

**B1.** 1.7'deki komutu çalıştır. Sonra `docker ps`.
→ chat'e: PORTS sütununda ne yazıyor?

**B2.** `docker logs randevu-db` → son satırlarda **"database system is ready to accept connections"** var mı?

**B3.** Container'ın **içine** girip veritabanına bak:
```
docker exec -it randevu-db psql -U postgres -d randevu
```
`randevu=#` istemi gelince:
```
\dt
```
→ chat'e: tablo var mı? (Sonra `\q` ile çık.)

---

## Görev C — randevu-api'yi container'a bağla

**C1.** Şu an `application.properties`'te adres sabit:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/randevu
```
Bunu **varsayılan değerli** ortam değişkenine çevir:
```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/randevu}
```
Anlamı: `DB_URL` tanımlıysa onu kullan, değilse `:`'dan sonrasını. (Yarın docker compose bunu kullanacak.)

**C2.** IntelliJ → Run Configuration (`RandevuApiApplication`) → **Environment variables** → ekle:
```
DB_URL=jdbc:postgresql://localhost:5433/randevu
```
(Sadece bu çalıştırma ayarında. Sistem ortam değişkeni yapma.)

**C3.** (tahmin, sonra çalıştır) Container'daki `randevu` veritabanı **bomboş**. Uygulamayı başlatınca:
- (a) Uygulama açılır mı, yoksa `ddl-auto=validate` "tablo yok" diye mi patlar?
- (b) Açılırsa, Flyway kaç migration çalıştırır?

Başlat, konsolda `Flyway` satırlarına bak → chat'e: tahminin tuttu mu, log'da "Migrating schema ... to version ..." satırları kaç tane?

**C4.** Tekrar container'a gir (B3 komutu):
```
\dt
SELECT version, description FROM flyway_schema_history;
SELECT username FROM users;
```
→ chat'e: kaç tablo var, `flyway_schema_history`'de kaç satır, hangi kullanıcılar var?

**C5.** Git Bash'te admin ile giriş yap, bileti al, bir berber ekle:
```
curl -s -X POST http://localhost:8080/auth/login -H "Content-Type: application/json" -d '{"username":"admin","password":"admin123"}'
```
Gelen token ile:
```
curl -i -X POST http://localhost:8080/barbers -H "Authorization: Bearer <TOKEN>" -H "Content-Type: application/json" -d '{"name":"Docker Berber"}'
```
→ chat'e: status?

**C6.** Bana "hazır" de → kontrol curl'lerini **ben** atıp sonuçları yazacağım.

---

## Görev D — Boz/izle (önce tahmin, sonra çalıştır)

**D1.** Uygulama açıkken: `docker stop randevu-db`. Sonra `GET /barbers` (Git Bash: `curl -i http://localhost:8080/barbers`).
- (tahmin) 200 mü gelir, hata mı? Hata ise yaklaşık hangi status ailesi (4xx / 5xx)?
- Sonra `docker start randevu-db`, isteği tekrar at. Düzeldi mi?

**D2.** Container'ı **tamamen sil**:
```
docker rm -f randevu-db
docker ps -a
docker images
docker volume ls
```
- (tahmin) `postgres:18` image'ı hâlâ duruyor mu? `randevu-data` volume'u?

**D3.** 1.7'deki komutu **aynen** tekrar çalıştır (aynı ad, aynı volume). Uygulamayı yeniden başlat.
- (tahmin) C5'te eklediğin "Docker Berber" hâlâ var mı? Flyway bu sefer kaç migration çalıştırır?
- `curl http://localhost:8080/barbers` → kontrol et.

**D4.** `randevu-db` çalışırken **ikinci** bir container dene:
```
docker run --name deneme-db -e POSTGRES_PASSWORD=x -p 5433:5432 -d postgres:18
```
- (tahmin) Çalışır mı? Hata verirse hata mesajında hangi kelimeler geçer?
- Sonra temizle: `docker rm -f deneme-db`

**D5.** (tek cümle) `deneme-db`'yi `-p 5434:5432` ile açsaydık çalışır mıydı? İki container aynı image'dan; verileri ortak mı olurdu?

---

## Görev E — Algoritma + SQL

### Ağaç: 3 dakikalık giriş (bugün ilk kez)

Bağlı listede her düğümün **bir** `next`'i vardı. **İkili ağaçta** (binary tree) her düğümün **iki** çocuğu var: `left` ve `right`.
```java
class TreeNode {
    int val;
    TreeNode left;
    TreeNode right;
}
```
```
        3            ← kök (root)
       / \
      9   20
         /  \
        15   7       ← yaprak: hiç çocuğu yok (left == null, right == null)
```
**Derinlik** = kökten en uzak yaprağa kadar yoldaki düğüm sayısı. Burada `3 → 20 → 15` = **3**.

Ağaçta en doğal yol **özyineleme** (recursion): "benim derinliğim = 1 + çocuklarımın derinliklerinden büyüğü". Boş ağacın (`null`) derinliği 0.

**E1.** LeetCode **104 — Maximum Depth of Binary Tree** (Easy).
Önce chat'e, yukarıdaki ağaç için:
- (a) `9`'un derinliği kaç? (sol ve sağ çocuğu `null`)
- (b) `20`'nin derinliği kaç?
- (c) `3`'ün derinliği, (a) ve (b)'yi kullanarak nasıl hesaplanır?
- (d) Özyineleme **nerede durur** (hangi durumda hiç çağrı yapmadan cevap döner)?

**E2.** LeetCode SQL **1141 — User Activity for the Past 30 Days I** (Easy).
PostgreSQL seç. Önce chat'e: (a) `2019-07-27` dahil geriye 30 gün hangi tarihten başlar? (b) Aynı kullanıcı aynı gün 5 kez görünürse 1 mi sayılmalı 5 mi, bunun için hangi kelimeyi kullanırsın? (c) Neye göre gruplarsın?

---

## Kağıda Yaz

```
DOCKER
Sorun: "bende çalışıyordu" -> program + ihtiyaçları bir kutuda
image = kalıp (class) | container = çalışan kopya (nesne) | Docker Hub = image deposu
docker run --name ad -e AYAR=deger -p DIS:IC -v volume:/klasor -d image:etiket
-p 5433:5432 = benim 5433'üm -> container'ın 5432'si (aynı dış port iki kez kullanılamaz)
container silinir -> içi gider | volume silinmez -> veri kalır
ps / ps -a / images / logs / stop / start / rm -f / exec -it
Spring: ${DB_URL:varsayilan} = env varsa onu, yoksa varsayılanı kullan
Boş DB + Flyway = uygulama açılırken V1..Vn sırayla çalışır, tablolar kurulur
Ağaç: derinlik(node) = node==null ? 0 : 1 + max(derinlik(left), derinlik(right))
```

---

## Gün Sonu

- [ ] S1–S3, A1–A5, B1–B3, C1–C6, D1–D5 bitti
- [ ] E1, E2 Accepted
- [ ] Commit + push (`application.properties`'teki `${DB_URL:...}` satırı; şifre yok)
- [ ] ILERLEME.md Gün 62
- [ ] Container'ı istersen açık bırak: yarın docker compose ile yeniden kuracağız
