# Hafta 12 · Gün 3 (Gün 70) — Aynı anda gelen siparişler, kilit

**Bugünün hedefi:**
1. Boş sayfadan bir service metodu (fiyat değiştirme).
2. Aynı anda 20 sipariş gelince stoğun nasıl yanlış çıktığını görmek.
3. Satırı kilitleyerek düzeltmek.
4. LeetCode + SQL + mülakat soruları.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de. (Görev A'nın service metodu hariç: o ipuçsuz.)

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** İki listede de 100.000 eleman var. Hangi satır yavaş, neden?
```java
arrayList.get(50000);
linkedList.get(50000);
```

**S2.** `orders` tablosunda `customer_id` ve `order_date` var. Her müşterinin ilk sipariş tarihi isteniyor. Bu sorgu hata veriyor, doğrusunu yaz:
```sql
SELECT customer_id, order_date
FROM orders
GROUP BY customer_id, MIN(order_date);
```

**S3.** İstek `{"productId": 1, "quantity": -1}`. Controller'da `@Valid` yok:
```java
public record CreateOrderRequest(@NotNull Integer productId, @NotNull @Positive Integer quantity) {}

Order postOrder(@RequestBody CreateOrderRequest req) { ... }
```
`@Positive` bu isteği durdurur mu?

---

## Görev A — Ticket ORD-4: Fiyat değiştirme

```
PUT /products/{id}/price     body: { "price": 1500.00 }
    → 200 + güncellenmiş ürün
    → ürün yok                        404
    → price boş, 0 veya eksi          400
```

- `Product` sınıfında `setPrice` **yok**, sen ekleyeceksin.
- Service metodu, boş sayfadan ve ipuçsuz: `public Product changePrice(int productId, BigDecimal price)`

---

## Görev B — Sorunu görmek

### B1. Araç

`SiparisYagmuru.java` hazır, sen yazmıyorsun. Aynı anda çok sayıda istek gönderir, sonra stoğa bakar.
Uygulama açıkken, repo'nun ana klasöründen:
```
java hafta-12/gun-03/SiparisYagmuru.java 1 20
```
`1` = ürünün id'si, `20` = sipariş sayısı (her biri 1 adet). Ürünün stoğu en az 50 olsun.

### B2. Neden yanlış çıkıyor?

Stok 10, iki sipariş aynı anda geldi:

| Sıra | Sipariş A            | Sipariş B            | Tablodaki stok |
| ---- | -------------------- | -------------------- | -------------- |
| 1    | stoğu okur: 10       |                      | 10             |
| 2    |                      | stoğu okur: 10       | 10             |
| 3    | 10 - 1 = 9 yazar     |                      | 9              |
| 4    |                      | 10 - 1 = 9 yazar     | 9              |

İki ürün satıldı, stok 1 düştü. B, A'nın yazdığını ezdi. Bunun adı **lost update** (kaybolan güncelleme).

`@Transactional` bunu tek başına çözmez. O, bir siparişin iki yazmasını birlikte kaydeder ya da birlikte geri alır.
İki ayrı siparişin aynı stoğu okumasını engellemez.

---

## Görev C — Çözüm: satırı kilitlemek

SQL'de:
```sql
BEGIN;
SELECT * FROM products WHERE id = 1 FOR UPDATE;   -- satırı kilitler
UPDATE products SET stock = 9 WHERE id = 1;
COMMIT;                                            -- kilit burada açılır
```
Kilitli satırı `FOR UPDATE` ile okumak isteyen ikinci işlem, birincinin `COMMIT`'ini bekler. Sonra **yeni** stoğu okur.
Normal `SELECT` beklemez, ürün listeleme etkilenmez.

Spring'de repository'ye bir metot eklenir:
```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
Optional<Product> findWithLockById(Integer id);
```
- `@Lock(LockModeType.PESSIMISTIC_WRITE)`: Spring, sorgunun sonuna kilidi ekler.
- `findWithLockById`: Spring `find` ile `By` arasındaki kelimelere bakmaz. Sorgu yine "id'ye göre bul".
- Import'lar: `jakarta.persistence.LockModeType` ve `org.springframework.data.jpa.repository.Lock`

**C1.** Bu metodu ekle, `OrderService.create` içinde kullan, aracı tekrar çalıştır.
**C2.** Stoğu 10 olan bir üründe 20 sipariş dene.
**C3.** Aynı anda hem sipariş hem stok ekleme:
```
java hafta-12/gun-03/SiparisYagmuru.java 1 20 karisik
```
Sonuç neden hâlâ yanlış olabilir, hangi metot değişmeli?

Kural: kilit transaction bitene kadar tutulur. Transaction yoksa kilit de olmaz, `TransactionRequiredException` çıkar.

### İki çeşit kilit

| Ad                          | Ne yapar                                                     | Ne zaman                  |
| --------------------------- | ------------------------------------------------------------ | ------------------------- |
| pessimistic (bugünkü)       | satırı baştan kilitler, diğeri bekler                        | çakışma sık oluyorsa      |
| optimistic (`@Version`)     | kilitlemez; kaydederken satır değişmişse hata verir          | çakışma nadirse           |

---

## Görev D — Algoritma + SQL

**D1.** LeetCode **121 — Best Time to Buy and Sell Stock** (Easy).
**D2.** LeetCode SQL **180 — Consecutive Numbers** (Medium, PostgreSQL).

---

## Görev E — Mülakat provası

Mülakatta sorulmuş gibi, 3-4 cümleyle cevapla.

**M1.** Stokta 1 ürün kaldı, iki müşteri aynı anda sipariş verdi. Ne olur, nasıl önlersin?
**M2.** SOAP ile REST arasındaki fark nedir? (Derste işlemedik, bilmemen normal. Bilmiyorsan söyle, anlatacağım.)

---

## Kağıda Yaz

```
AYNI ANDA GELEN SİPARİŞLER
Lost update: iki işlem aynı eski değeri okur, ikinci yazan birincinin yazdığını ezer
@Transactional tek başına bunu çözmez
Çözüm: satırı kilitle -> SQL: SELECT ... FOR UPDATE
Spring: repository metoduna @Lock(LockModeType.PESSIMISTIC_WRITE)
Kilit COMMIT / ROLLBACK'e kadar tutulur -> metotta @Transactional şart
Aynı satırı değiştiren BÜTÜN metotlar kilitle okumalı (sipariş + stok ekleme)
Pessimistic: baştan kilitler | Optimistic (@Version): kaydederken kontrol eder
```

---

## Gün Sonu

- [x] S1–S3
- [x] A: ORD-4 çalışıyor
- [x] B: yanlış stoğu gördüm
- [x] C: kilitle düzeldi (C1, C2, C3)
- [x] D1, D2 Accepted
- [x] E: M1, M2
- [x] Commit + push
- [ ] 2-3 iş başvurusu
- [x] ILERLEME.md Gün 70
