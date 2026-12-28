# Hafta 12 · Gün 1 (Gün 68) — Service metodu + Proje 2 başlangıcı

**Bugünün hedefi:**
1. Sınavda yarım kalan RND-13'ü gerçek projede bitirmek.
2. Proje 2'yi (order-api) kurmak: boş proje + ilk tablo + ilk endpoint'ler.
3. İlk mülakat soruları.
4. Yeni algoritma kalıbı: sliding window. Bir SQL.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de. (Görev A'nın service metodu hariç: o ipuçsuz.)

**Hafta 12 planı:**

| Gün | Konu                                                       |
| --- | ---------------------------------------------------------- |
| 68  | RND-13, Proje 2 kurulumu, ürünler                          |
| 69  | Sipariş ve stok düşürme, `@Transactional`                  |
| 70  | Aynı anda gelen iki sipariş: stok nasıl eksiye düşmez      |
| 71  | Redis cache                                                |
| 72  | Git: branch, PR, conflict                                  |
| 73  | Hafta 12 sınavı                                            |

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** `reviews` tablosu:
```
id | product_id | stars
---+------------+------
 1 |          1 |     5
 2 |          1 |     4
 3 |          2 |     5
 4 |          2 |     5
 5 |          2 |     1
 6 |          3 |     5
```
İstenen: **toplam** en az 2 yorumu olan ve **hiçbir** yorumu 4'ün altında olmayan ürünler. Beklenen sonuç: sadece 1.

Biri şunu yazmış:
```sql
SELECT product_id
FROM reviews
WHERE stars >= 4
GROUP BY product_id
HAVING COUNT(*) >= 2;
```
(a) Bu sorgu hangi `product_id`'leri döner?
(b) Doğrusunu yaz.

**S2.** `compose.yaml`'da `db` servisi: `ports: "5433:5432"`. Hangi host:port yazılır?
(a) IntelliJ'den çalışan uygulama
(b) compose'daki `app` container'ı

**S3.** Log seviyesi `WARN`. `log.info("Order created")` satırı log'a yazılır mı?

---

## Görev A — RND-13: Randevu başka berbere taşınabilsin (randevu-api)

```
PUT /appointments/{id}/barber/{barberId}
    → 200 + güncellenmiş randevu. Saat değişmez, sadece berber değişir.
    → randevu yok                    404
    → berber yok                     404
    → yeni berberin o saati dolu     409
    → sadece ADMIN
    → başarılı olunca log'a bir INFO satırı
```

- Exception'lar ve onları 404 / 409'a çeviren advice hazır.
- Randevu zaten o berberdeyse ayrıca kontrol gerekmez.
- `Appointment` sınıfında `setBarber` **yok**, sen ekleyeceksin.

**A1.** `AppointmentService`'e metot, boş sayfadan ve ipuçsuz: `public Appointment changeBarber(int appointmentId, int barberId)`
**A2.** Controller metodu.
**A3.** `SecurityConfig` kuralı.

Bir kaydı değiştiren her service metodunun sırası aynıdır:
```
1. bul       (yoksa 404)
2. kontrol   (kural bozuluyorsa 409)
3. değiştir  (nesnenin setter'ı)
4. kaydet    (save'e NESNE verilir)
5. döndür
```

---

## Görev B — Proje 2: order-api

### Ne yapıyoruz?

Bir mağazanın sipariş servisi. Ürünler ve stokları var, müşteri sipariş verince stok düşüyor. Bu hafta ve sonraki hafta üstüne transaction, cache ve mesaj kuyruğu eklenecek. Güvenlik (login, JWT) bu projede yok, onu Proje 1'de yaptın.

### B1. Proje ayarları (IntelliJ → New Project → Spring Boot)

| Ayar         | Değer                                                                                  |
| ------------ | -------------------------------------------------------------------------------------- |
| Name         | `order-api`                                                                            |
| Location     | `C:\dev\roadmap backend\projects`                                                      |
| Type         | Maven                                                                                  |
| Group        | `com.eberkayk`                                                                         |
| Java         | 25                                                                                     |
| Dependencies | Spring Web, Spring Data JPA, PostgreSQL Driver, Flyway Migration, Validation           |

"Create Git repository" **kapalı** kalsın, zaten bir repo'nun içindeyiz.

### B2. Veritabanı

Projenin kendi `compose.yaml` dosyası olacak, içinde sadece `db` servisi. Dış port **5434** (5432 ve 5433 dolu), veritabanı adı `orders`. Uygulama IntelliJ'den çalışacak, portu **8081**.

### B3. Ticket ORD-1 — Ürünler

```
products tablosu: id, name (boş olamaz), price (kuruşlu, boş olamaz), stock (tam sayı, eksi olamaz)

POST /products        → 201 + ürün
                      → name boş, price 0 veya eksi, stock eksi: 400
GET  /products/{id}   → 200 + ürün
                      → yok: 404
GET  /products        → 200 + liste
```

Para için `double` değil `BigDecimal` kullanılır. Sebebi:
```java
System.out.println(0.1 + 0.2);                                          // 0.30000000000000004
System.out.println(new BigDecimal("0.1").add(new BigDecimal("0.2")));   // 0.3
```
`double` ondalıkları yaklaşık tutar, parada bu fark birikir. SQL karşılığı `NUMERIC(10, 2)`.

---

## Görev C — Mülakat provası

Mülakatta sorulmuş gibi, 3-4 cümleyle cevapla.

**M1.** `equals` metodunu override ettin ama `hashCode`'u etmedin. Bu nesneleri `HashSet`'e koyunca ne sorun çıkar?
**M2.** Service sınıfında repository'yi neden `new` ile oluşturmuyorsun da constructor'dan alıyorsun?

---

## Görev D — Algoritma + SQL

### Sliding window nedir?

Dizide yan yana `k` elemanın toplamını her seferinde baştan hesaplamak yerine, pencereyi bir sağa kaydırırsın: giren eleman eklenir, çıkan eleman çıkarılır.
```
[2, 7, 1, 4]   k = 2
[2, 7]         toplam = 9
   [7, 1]      toplam = 9 + 1 - 2 = 8
      [1, 4]   toplam = 8 + 4 - 7 = 5
```

**D1.** LeetCode **643 — Maximum Average Subarray I** (Easy).
**D2.** LeetCode SQL **1174 — Immediate Food Delivery II** (Medium, PostgreSQL). Önce chat'e: (a) her müşterinin ilk siparişini hangi sorgu verir? (b) "immediate" şartını o sorgunun `WHERE`'ine koyarsan ne bozulur?

---

## Kağıda Yaz

```
SERVICE METODU + PROJE 2
Değiştiren metot: bul (404) -> kontrol (409) -> setter -> save(nesne) -> return
"Toplam sayı" isteniyorsa WHERE ile satır eleme, şartı HAVING'e koy
"Hiçbiri X'in altında değil" = HAVING MIN(kolon) >= X
Para = BigDecimal, SQL'de NUMERIC(10,2) | double yaklaşık tutar
Sliding window = giren nums[i] eklenir, çıkan nums[i - k] çıkarılır
Bağlantı = host:port | IntelliJ'den localhost:DIŞ, container'dan db:İÇ
Log: DEBUG < INFO < WARN < ERROR -> ayarladığın seviye ve üstü yazılır
DISTINCT satırın tamamına bakar | müşteri başına tek satır = GROUP BY + MIN
equals varsa hashCode da olmalı, yoksa HashSet nesneyi bulamaz
```

---

## Gün Sonu

- [x] S1–S3
- [x] A: RND-13 çalışıyor
- [x] B: order-api açılıyor, ORD-1 çalışıyor
- [x] C: M1, M2
- [x] D1, D2 Accepted
- [x] Commit + push
- [x] ILERLEME.md Gün 68
