# Hafta 12 Sınavı — Gün 73 (Transaction · Kilit · Redis · Git · SQL)

Başlangıç saati:
Bitiş saati:

Kapalı kitap: not, eski kod, internet, AI yok. **Tek istisna: en alttaki Syntax Kartı.** Ona istediğin kadar bak.
Komut ve annotation ezberi sorulmuyor. Puanlanan şey: ne olur, neden olur, neyi değiştirirsin.
Hiçbir şeyi çalıştırma. Sadece `Cevap:` satırlarını doldur. Cevaplar kısa olabilir.

---

## Bölüm A — Kavram (1–2 cümle) · 20 puan

**A1. (4p)** Her cümle hangisini anlatıyor: **rollback**, **lost update**, **stale data**, **TTL**?
```
(a) Cache'teki kopya eski kaldı, veritabanındaki değer değişti.
(b) İki işlem aynı eski değeri okudu, ikinci yazan birincinin yazdığını ezdi.
(c) Kopyanın kaç saniye sonra kendiliğinden silineceği.
(d) Yarım kalan işin bütün yazmalarının geri alınması.
```
Cevap: a) stale data b) lost update c) TTL d) rollback

**A2. (3p)** Bir arkadaşın şöyle diyor: "Sipariş metoduna `@Transactional` koydum, artık aynı anda gelen siparişlerde stok yanlış çıkmaz." Neden yanılıyor?
Cevap: okumayı lock ile yapmıyordur

**A3. (3p)** Pessimistic kilit ile optimistic kilit (`@Version`) arasındaki fark ne?
Cevap: pessimistic kilit her zaman kilitler işi tamamlar ve ondan sonra kilidi açar, optimistic kilit ise her zaman kilitlemez

**A4. (3p)** Ürün sayfası cevabı Redis'ten okuyor. Sipariş verirken stok kontrolünü neden Redis'teki kopyadan yapmıyoruz?
Cevap: cahce eski olabilir db'deki değer cache'dekinden farklı olabilir. bu da olmayan ürünün satışı gibi tutarsızlıklara yol açabilir

**A5. (3p)** Takımda kodu doğrudan `master`'a push etmek yerine branch + pull request kullanılıyor. Bunun iki faydasını yaz.
Cevap: yapılan değişiklik bir şeyi bozarsa geri dönmek kolay olsun diye ve aynı anda birden fazla kişi farklı şeyleri değiştirebilsin diye

**A6. (4p)** (a) `merge` ile `rebase` arasındaki fark ne? (b) Başkalarının da kullandığı bir branch'te neden `rebase` yapılmaz?
Cevap: a) merge farklı bir kol açar o koldaki değişiklikler onaylanırsa master'a taşınır, rebase master üzerinden aynı yolda devam eder. b) çünkü iki kişi aynı anda farklı değişiklikler yapar, biri önce pushlar, diğeri pushlayacağı zaman conflict alır çünkü master branch'i değişmiştir artık

---

## Bölüm B — Tahmin (ÇALIŞTIRMADAN) · 40 puan

**B1. (6p)** Stok 10. Müşteri 3 adet sipariş veriyor. Metot sırayla şunu yapıyor:
```
1. stoğu düşür, productRepo.save(...)
2. burada bir exception çıkıyor
3. siparişi kaydet, orderRepo.save(...)
```
Her şık **ayrı** senaryo. Veritabanındaki stok kaç olur? Sipariş satırı oluşur mu?
```
a) Metotta @Transactional var,  çıkan hata RuntimeException
b) Metotta @Transactional yok,  çıkan hata RuntimeException
c) Metotta @Transactional var,  çıkan hata IOException (checked), rollbackFor yazılmamış
```
Cevap:
a) stok 10, sipariş oluşmaz
b) stok 7, sipariş oluşmaz
c) stok 7, sipariş oluşur

**B2. (8p)** Her şık **ayrı** senaryo. Siparişlerin hepsi 1 adet. Metotta `@Transactional` var.
```
a) Stok 10. Kilit yok. İki sipariş aynı anda geldi, ikisi de stoğu 10 okudu, sonra ikisi de yazdı.
   Stok kaç olur? Kaç sipariş satırı oluşur?
b) Stok 10. Sipariş metodu satırı kilitleyerek okuyor. İki sipariş aynı anda geldi.
   Stok kaç olur?
c) Stok 1. Kilit var. İki sipariş aynı anda geldi.
   İki isteğin status kodları ne olur?
d) Bir sipariş ürün satırını kilitledi, henüz bitmedi. O sırada GET /products geldi (normal okuma).
   Bekler mi?
```
Cevap:
a) stok 9 olur, iki sipariş satırı oluşur
b) stok 8
c) biri 201 diğeri 409
d) bekler

**B3. (8p)** `GET /products/{id}` cevabı Redis'te saklanıyor (`@Cacheable`, TTL 15 dakika). `GET /products` listesi cache'lenmiyor.
Her şık **ayrı** senaryo. Başlangıçta Redis boş, ürün 1'in fiyatı 100.
```
a) GET /products/1 üç kez üst üste atıldı.
   Veritabanına kaç kez SELECT gider?
b) GET /products/1  →  PUT ile fiyat 150 yapıldı (metotta @CacheEvict var)  →  GET /products/1
   Son GET hangi fiyatı döner? Cevap Redis'ten mi veritabanından mı gelir?
c) GET /products/1  →  biri pgAdmin'den elle UPDATE ile fiyatı 150 yaptı  →  hemen GET /products/1
   Son GET hangi fiyatı döner? Doğru fiyat en geç ne zaman görünür?
d) Redis container'ı durduruldu, veritabanı çalışıyor.
   GET /products/1 başarılı olur mu? GET /products başarılı olur mu?
```
Cevap:
a) 1
b) 150, db'den
c) 100, 15 dakika sonra
d) olur, olur

**B4. (6p)** Git.
```
a) ord-7 branch'inde ProductService'i değiştirip commit attın. Sonra: git switch master
   ProductService'te yeni kod görünür mü?
b) PR'ı GitHub'da birleştirdin. Bilgisayarında master'dasın, başka bir şey yapmadın.
   Yeni kod bilgisayarındaki master'da var mı? Yoksa ne yaparsın?
c) Dosyada şunu gördün. Takımın kararı 50. Dosyanın son hâlini yaz.
   Sonra hangi adımlar gelir? (komutların adı yeter)
```
```
<<<<<<< HEAD
max.items=20
=======
max.items=100
>>>>>>> master
```
Cevap:
a) hayır
b) yok, git pull yaparım
c) dosyayı max.items=50 yaparım sadece, sonra git push

**B5. (3p)** `orders` tablosunda 5 milyon satır var. `customer_id` sütununa index eklendi. Hangileri **hızlanır**, hangisi biraz **yavaşlar**, hangisi **değişmez**?
```
(a) SELECT * FROM orders WHERE customer_id = 42;
(b) SELECT * FROM orders WHERE total_price = 99.90;
(c) INSERT INTO orders ...;
```
Cevap: a) hızlanır b) değişmez c) yavaşlar

**B6. (5p)**
(a) (2p) `compose.yaml`'da `db` servisi: `ports: "7000:5432"`. Hangi **host:port** yazılır: IntelliJ'den çalışan uygulamada? Compose'daki `app` container'ında?
(b) (3p) Log seviyesi `WARN`. Hangi satırlar log'a yazılır?
```java
log.info("Order created");          // 1
log.warn("Insufficient stock");     // 2
log.error("Database is down");      // 3
log.debug("Method started");        // 4
```
Cevap:
a) intellij 7000 container 5432
b) 1, 2

**B7. (4p)** `Point` sınıfında `equals` override edildi (x ve y aynıysa `true`), `hashCode` **edilmedi**.
```java
Point a = new Point(1, 2);
Point b = new Point(1, 2);
Set<Point> set = new HashSet<>();
set.add(a);

System.out.println(a.equals(b));        // ?
System.out.println(set.contains(b));    // ?
```
İki satır ne yazar? İkincisi neden öyle?
Cevap: false, true. ikincisi bütün elemanları tek tek gezip içeriklerini karşılaştırır o yüzden bulur ve true döner

---

## Bölüm C — Yazma · 40 puan

**C1. (12p)** `orders` tablosu:
```
id | customer_id | order_date | status
---+-------------+------------+-----------
 1 |           1 | 2027-01-03 | PAID
 2 |           1 | 2027-01-08 | PAID
 3 |           2 | 2027-01-04 | CANCELLED
 4 |           2 | 2027-01-10 | PAID
 5 |           2 | 2027-01-12 | PAID
 6 |           3 | 2027-01-05 | PAID
 7 |           4 | 2027-01-06 | PAID
 8 |           4 | 2027-01-09 | CANCELLED
```
(a) (2p) Bu sorgu hangi `customer_id`'leri döner?
```sql
SELECT customer_id FROM orders
WHERE status = 'PAID'
GROUP BY customer_id
HAVING COUNT(*) >= 2;
```
(b) (4p) Yaz: **toplam** en az 2 siparişi olan ve **hiçbir** siparişi `CANCELLED` olmayan müşteriler. (Beklenen: sadece 1)
(c) (6p) Yaz: **ilk** siparişi `CANCELLED` olan müşteriler. (Beklenen: sadece 2. Müşteri 4'ün ilk siparişi `PAID`, gelmemeli.)
Cevap:
a) 1, 2
b)
```sql
SELECT customer_id
FROM orders
WHERE customer_id NOT IN (SELECT customer_id FROM orders WHERE status = 'CANCELED')
GROUP BY customer_id
HAVING COUNT(*) >= 2
```
c)
```sql
SELECT customer_id
FROM orders
WHERE order_date IN (SELECT MIN(order_date) FROM orders GROUP BY customer_id) AND status = 'CANCELED'
```

**C2. (16p)** Ticket.

**ORD-7 — Hasarlı ürün kaydı**

Depoda ürün kırılınca stoktan düşülür ve bir hasar kaydı oluşturulur.
```
POST /products/{productId}/damages     body: { "amount": 2, "reason": "Kutu ezilmiş" }
    → 201 + hasar kaydı. Ürünün stoğu amount kadar düşer.
    → ürün yok                         404
    → stok amount'tan az               409  (stok değişmez, kayıt oluşmaz)
    → hasar kaydı kaydedilemezse stok da düşmemiş olmalı
    → aynı anda sipariş gelse bile stok doğru kalmalı
    → hemen ardından gelen GET /products/{productId} yeni stoğu dönmeli
```
`DamageReport` entity'si, `damageRepo` ve exception'lar hazır. Advice onları 404 ve 409'a çeviriyor.
`productRepo` ve `damageRepo` constructor'dan geliyor, onları yazma.

`DamageService`'teki metodun tamamını, **üstündeki annotation'larla birlikte** yaz:
`public DamageReport report(int productId, int amount, String reason)`

Önce koşulları kendine listele, sonra yaz.
Cevap:
```java
@Transactional
@CacheEvict(name = "products", key="#productId")
public DamageReport report(int productId, int amount, String reason) {
    Optional<Product> product = productRepo.findWithLockById(productId);
    if (product.isEmpty()) {
        throw new ProductNotFoundException(productId);
    }
    if (product.get().getStock() < amount) {
        throw new InsufficientStockException(productId);
    }
    DamageReport damageReport = new DamageReport(product.get(), amount, reason);
    product.get().setStock(product.get().getStock() - amount);
    damageRepo.save(damageReport);
    return damageReport;
}
```

**C3. (4p)** Aynı ticket'ın controller metodu. Request sınıfı hazır, service alanının adı `service`:
```java
public record DamageRequest(@NotNull @Positive Integer amount, @NotBlank String reason) {}
```
`amount` eksi gelirse 400 dönmeli.
Cevap:
```java
@PostMapping("/products/{id}/damages")
ResponseEntity<DamageReport> postDamageReport(@PathVariable int id, @Valid @RequestBody DamageRequest req) {
    DamageReport damageReport = service.damageReport(id, req.amount(), req.reason());
    return ResponseEntity.status(HttpStatus.CREATED).body(damageReport)
}
```

**C4. (8p)** `sales` dizisi günlük satışlar. Yan yana `k` günün toplamı `target` **veya daha fazla** olan kaç pencere var?
`k` her zaman 1 ile dizinin uzunluğu arasında.
```
sales = [4, 2, 6, 1, 5]   k = 3   target = 12   → 2
```
(a) (2p) İlk pencere `[4, 2, 6]`, toplam 12. İkinci pencereye geçerken hangi sayı eklenir, hangisi çıkarılır, toplam kaç olur?
(b) (6p) Metodu yaz. Her pencereyi baştan toplama, kaydır.
Cevap:
a) 1  eklenir, 4 çıkartılır, toplam 9 olur
b)
```java
int countWindows(int[] sales, int k, int target) {
    int sum = 0;
    int count = 0;
    for(int i = 0; i < k; i++) {
        sum += sales[i];
        if (sum >= target) {
            count++;
        }
    }
    for(int i = k; i < sales.length; i++) {
        sum += sales[i];
        sum -= sales[i - k];
        if (sum >= target) {
            count++;
        }
    }
    return count;
}
```

---

## Syntax Kartı (serbest)

**Repository, entity, exception (projende olanlar)**
```java
productRepo.findById(id)              // Optional<Product>, normal okuma
productRepo.findWithLockById(id)      // Optional<Product>, kilitli okuma
x.isEmpty()      x.get()      repo.save(nesne)      // save, kaydedilen nesneyi döner
product.getStock()      product.setStock(yeniDeger)
new DamageReport(product, amount, reason)
new ProductNotFoundException(id)      new InsufficientStockException(id)
```

**Annotation'lar (hangisi gerekiyorsa)**
```java
@Transactional
@Cacheable("cacheAdi")
@CacheEvict(cacheNames = "cacheAdi", key = "#parametreAdi")
```
Ürün cache'inin adı: `products`

**Controller**
```java
@PostMapping("/yol/{a}/alt")
@ResponseStatus(HttpStatus.CREATED)
@PathVariable      @RequestBody      @Valid
req.amount()      req.reason()        // record alanlarını okumak
```

**SQL**
```sql
SELECT ... FROM ... WHERE ... GROUP BY ... HAVING ... ;
COUNT(*)   MIN(kolon)   MAX(kolon)   SUM(CASE WHEN ... THEN 1 ELSE 0 END)
(kolon1, kolon2) IN (SELECT ..., ... FROM ...)
```

**Git**
```
git switch   git pull   git merge   git add   git commit   git push
```

---

## Değerlendirme

| Bölüm      | Puan         |
| ---------- | ------------ |
| A          | 15.5 / 20    |
| B          | 28 / 40      |
| C          | 34.5 / 40    |
| **Toplam** | **78 / 100** |

- A: A1 4 · A2 3 · A3 1.5 (optimistic: hiç kilitlemez, kaydederken `@Version` değişmiş mi diye bakar, değişmişse hata verir) · A4 3 · A5 2.5 (asıl ikisi: kod master'a girmeden okunur, testler çalışır) · A6 1.5 (merge iki branch'i birleştirir, geçmiş korunur; rebase commit'leri yeniden yazar, başkalarının elindeki geçmiş uyuşmaz olur)
- B: B1 5 (c: sipariş oluşmaz, hata 3. adımdan önce çıktı) · B2 6 (d: beklemez, normal okuma kilide takılmaz) · B3 7 (d: `GET /products/1` hata verir) · B4 5 (c: push'tan önce add ve commit) · B5 3 · B6 2 (a: portlar doğru, host yok: localhost:7000 ve db:5432; b: 2 ve 3) · B7 0 (true, false)
- C: C1 9.5 (c: tarih herhangi bir müşterinin ilk tarihiyle eşleşebilir, `(customer_id, order_date)` çifti gerekir; değer `CANCELLED`, iki L) · C2 15.5 (`name` değil `cacheNames`; save(product) olmaması hata değil, transaction içinde değişiklik COMMIT'te yazılır) · C3 3.5 (service metodunun adı `report`) · C4 6 (ilk döngüde `if` içeride, pencere dolmadan sayıyor)
