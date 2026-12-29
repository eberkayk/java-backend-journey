# Hafta 12 · Gün 2 (Gün 69) — Sipariş, stok düşürme, `@Transactional`

**Bugünün hedefi:**
1. Boş sayfadan bir service metodu (stok ekleme).
2. Sipariş vermek: stok düşer, sipariş kaydedilir.
3. İşin ortasında hata çıkınca ne bozulduğunu görmek ve `@Transactional` ile düzeltmek.
4. Haftanın ipuçsuz LeetCode'u + bir SQL + mülakat soruları.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de. (Görev A'nın service metodu ve D1 hariç: onlar ipuçsuz.)

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** `application.properties`'te log seviyesi `INFO`. Hangi satırlar log'a yazılır?
```java
log.debug("a");
log.info("b");
log.warn("c");
```

**S2.** `orders` tablosu:
```
customer_id | order_date
------------+-----------
          1 | 2026-01-05
          1 | 2026-01-09
          2 | 2026-01-07
```
```sql
SELECT DISTINCT customer_id, order_date FROM orders;
```
(a) Bu sorgu kaç satır döner?
(b) Her müşteri için tek satır, ilk sipariş tarihiyle birlikte: sorguyu yaz.

**S3.** `payments` tablosu:
```
id | status
---+-------
 1 | PAID
 2 | PAID
 3 | FAILED
 4 | PAID
```
```sql
SELECT AVG(CASE WHEN status = 'PAID' THEN 1 ELSE 0 END) FROM payments;
```
Sonuç kaç çıkar?

---

## Görev A — Ticket ORD-2: Stok ekleme

Depoya yeni mal gelince ürünün stoğu artar.

```
PUT /products/{id}/stock     body: { "amount": 5 }
    → 200 + güncellenmiş ürün (stok 10 ise 15 olur)
    → ürün yok                              404
    → amount boş, 0 veya eksi               400
```

- `Product` sınıfında `setStock` **yok**, sen ekleyeceksin.
- Service metodu, boş sayfadan ve ipuçsuz: `public Product addStock(int productId, int amount)`

---

## Görev B — Ticket ORD-3: Sipariş ver

```
orders tablosu: id, product_id (products'a FK), quantity (0'dan büyük),
                total_price (kuruşlu), created_at (tarih + saat). Hiçbiri boş olamaz.

POST /orders         body: { "productId": 1, "quantity": 3 }
    → 201 + sipariş. Ürünün stoğu quantity kadar düşer.
    → total_price = ürünün fiyatı x quantity (o anki fiyat siparişte saklanır)
    → ürün yok                              404
    → stok yetmiyor                         409   (stok değişmez, sipariş oluşmaz)
    → productId boş; quantity boş, 0, eksi  400
GET  /orders/{id}    → 200 + sipariş | yok: 404
```

**B1.** Plan (chat'e): hangi dosyalar yeni, hangileri değişecek? Service metodunun adımları hangi sırayla?
**B2.** Kod.

Lazım olacak iki satır:
```java
BigDecimal total = price.multiply(BigDecimal.valueOf(quantity));   // BigDecimal'de * yok
LocalDateTime now = LocalDateTime.now();
```
IntelliJ `Order` için import önerirse alma: bizim `Order` aynı pakette, import istemez.

---

## Görev C — Yarım kalan iş ve `@Transactional`

### C1. Deney: işin ortasında hata

Sipariş vermek iki yazma işidir: (1) stoğu düşür, (2) siparişi kaydet.
İkisinin arasına geçici olarak şu satır girer:
```java
if (true) throw new RuntimeException("boom");
```
(`if (true)` olmazsa Java altındaki satırlara "ulaşılamaz kod" der, derlenmez.)

Stoğu not et, bir sipariş ver, stoğa tekrar bak.

### C2. Çözüm

Hafta 6'daki SQL transaction'ı:
```sql
BEGIN;
UPDATE products SET stock = 7 WHERE id = 1;
INSERT INTO orders ...;
COMMIT;      -- hata çıkarsa ROLLBACK: ikisi de geri alınır
```
Spring'de `BEGIN` / `COMMIT` / `ROLLBACK` elle yazılmaz. Service metodunun üstüne `@Transactional` konur:
```java
import org.springframework.transaction.annotation.Transactional;
```
- Metot başlarken Spring transaction açar.
- Metot normal biterse `COMMIT`.
- Metottan `RuntimeException` çıkarsa `ROLLBACK`.

Aynı deney tekrar yapılır, sonuç karşılaştırılır. Sonra `boom` satırı silinir.

### C3. Hangi exception geri alır?

| Metottan çıkan                         | Spring ne yapar         |
| -------------------------------------- | ----------------------- |
| `RuntimeException` ve alt sınıfları    | `ROLLBACK`              |
| checked exception (`IOException` gibi) | `COMMIT` (geri almaz!)  |

Checked'de de geri alınsın istenirse: `@Transactional(rollbackFor = Exception.class)`.

---

## Görev D — Algoritma + SQL

**D1.** LeetCode **1876 — Substrings of Size Three with Distinct Characters** (Easy). Haftanın **ipuçsuz** sorusu: planı sen kuruyorsun, önce adımlarını chat'e yaz, sonra kodla.
**D2.** LeetCode SQL **550 — Game Play Analysis IV** (Medium, PostgreSQL). Dünkü 1174 gibi "ilk gün"ü bulmakla başlar.

---

## Görev E — Mülakat provası

Mülakatta sorulmuş gibi, 3-4 cümleyle cevapla.

**M1.** `@Transactional` ne işe yarar? Bir örnekle anlat.
**M2.** `ArrayList` ile `LinkedList` arasındaki fark nedir, hangisini ne zaman kullanırsın?

---

## Kağıda Yaz

```
SİPARİŞ + @Transactional
Birden fazla yazma işi tek işlem olacaksa -> service metoduna @Transactional
Normal biterse COMMIT | RuntimeException çıkarsa ROLLBACK (hepsi geri alınır)
Checked exception ROLLBACK yapmaz -> rollbackFor = Exception.class
@Transactional yoksa her save kendi başına COMMIT olur -> yarım iş kalabilir
BigDecimal çarpma: price.multiply(BigDecimal.valueOf(quantity))
Siparişte o anki fiyat saklanır, ürünün fiyatı sonra değişebilir
Stok yetmiyor = 409
```

---

## Gün Sonu

- [x] S1–S3
- [x] A: ORD-2 çalışıyor
- [x] B: ORD-3 çalışıyor
- [x] C: `@Transactional` deneyi
- [x] D1, D2 Accepted
- [x] E: M1, M2
- [x] Commit + push
- [ ] 2-3 iş başvurusu
- [x] ILERLEME.md Gün 69
