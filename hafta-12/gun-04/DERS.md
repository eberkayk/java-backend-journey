# Hafta 12 · Gün 4 (Gün 71) — Redis cache

**Bugünün hedefi:**
1. Boş sayfadan bir service metodu (ürün adı değiştirme).
2. Redis'i çalıştırmak, içine elle veri koymak.
3. Ürün okumayı cache'lemek.
4. Cache'te eski veri kalmasını görmek ve düzeltmek.
5. LeetCode + SQL + mülakat soruları.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de. (Görev A'nın service metodu hariç: o ipuçsuz.)

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Repository'de kilitli okuma var:
```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
Optional<Product> findWithLockById(Integer id);
```
Bu metodu çağıran service metodunda `@Transactional` yok. İstek gelince ne olur?

**S2.** Sipariş verme satırı kilitleyerek okuyor, stok ekleme kilitsiz okuyor:
```java
// create içinde
productRepo.findWithLockById(productId);

// addStock içinde
repo.findById(productId);
```
İkisi aynı anda aynı ürüne gelirse stok yanlış çıkabilir mi? Neden?

**S3.** En küçük fiyatı bulmak istiyoruz:
```java
int[] prices = {7, 1, 5};
int min = prices[0];
for (int i = 1; i < prices.length; i++) {
    if (prices[i] > min) {
        min = prices[i];
    }
}
```
Döngü bitince `min` kaç? Hangi satır nasıl değişmeli?

---

## Görev A — Ticket ORD-5: Ürün adı değiştirme

```
PUT /products/{id}/name     body: { "name": "Mekanik Klavye" }
    → 200 + güncellenmiş ürün
    → ürün yok                  404
    → name yok veya boş         400
```

- `Product` sınıfında `setName` **yok**, sen ekleyeceksin.
- Service metodu, boş sayfadan ve ipuçsuz: `public Product rename(int productId, String name)`

---

## Görev B — Redis'i tanımak

**Sorun:** Bir ürün sayfası dakikada 10.000 kez açılıyor, ürün ise günde bir kez değişiyor.
Her açılışta PostgreSQL'e aynı sorgu gidiyor, hep aynı cevap geliyor.

**Cache:** Cevabın bir kopyasını hızlı bir yerde tutmak. Sonraki istek kopyadan cevaplanır, veritabanına gidilmez.

**Redis:** Veriyi bellekte (RAM) tutan ayrı bir program. Anahtar → değer şeklinde saklar, `Map` gibi.
Asıl veri yine PostgreSQL'dedir. Redis'teki sadece kopyadır, silinirse yeniden oluşur.

**B1.** `compose.yaml`'a, `db` servisiyle aynı hizaya:
```yaml
  redis:
    image: redis:8
    ports:
      - "6379:6379"
```
`order-api` klasöründe: `docker compose up -d`

**B2.** Redis'in içine gir: `docker compose exec redis redis-cli`
```
SET sehir Izmir
GET sehir
SET kod 1234 EX 20
TTL kod
GET kod
KEYS *
```
`EX 20`: 20 saniye sonra kendiliğinden silinsin. `TTL`: kaç saniyesi kaldı. Çıkış: `exit`

---

## Görev C — Ürün okumayı cache'lemek

**C1.** `pom.xml`'e iki bağımlılık:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

**C2.** `application.properties`:
```properties
spring.jpa.show-sql=true
spring.cache.redis.time-to-live=10m
```
Birincisi: çalışan SQL'ler konsola yazılsın. İkincisi: kopya 10 dakika sonra silinsin.

**C3.** `OrderApiApplication` sınıfının üstüne `@EnableCaching`.

**C4.** `ProductService.findById` üstüne `@Cacheable("products")`:
- Kopya varsa metodun içi **hiç çalışmaz**, kopya döner.
- Kopya yoksa metot çalışır, sonucu Redis'e yazılır.
- Redis'teki anahtar: `products::1` (cache adı + parametre).

**C5.** İlk denemede bir hata çıkacak. Sebebini konsolda beraber okuyacağız.

---

## Görev D — Cache'te eski veri

Ürünün fiyatı PostgreSQL'de değişir ama Redis'teki kopya eski kalır. Buna **stale data** (bayat veri) denir.

Çözüm: ürünü değiştiren metot, kopyayı silsin. Sonraki okuma yenisini koyar.
```java
@CacheEvict(cacheNames = "products", key = "#productId")
```
- `evict`: çıkarmak, silmek.
- `key = "#productId"`: metodun `productId` parametresindeki değer. Hangi kopyanın silineceğini söyler.

**D1.** Önce sorunu gör: `GET`, fiyat değiştir, yine `GET`.
**D2.** Önce `changePrice`'ı düzelt, dene.
**D3.** Ürünü değiştiren başka hangi metotlar var? Hepsini bul, düzelt.

---

## Görev E — Algoritma + SQL

**E1.** LeetCode **704 — Binary Search** (Easy).
**E2.** LeetCode SQL **1393 — Capital Gain/Loss** (Medium, PostgreSQL).

---

## Görev F — Mülakat provası

Mülakatta sorulmuş gibi, 3-4 cümleyle cevapla.

**M1.** Cache nedir, ne zaman kullanırsın? Cache'teki veri eskirse ne yaparsın?
**M2.** Veritabanında index nedir? Neden her sütuna index koymuyoruz? (Bilmiyorsan söyle, anlatacağım.)

---

## Kağıda Yaz

```
REDIS CACHE
Cache: sık okunan, az değişen verinin hızlı yerdeki kopyası. Asıl veri PostgreSQL'de
Redis: bellekte çalışan ayrı program, anahtar -> değer
@EnableCaching            -> cache özelliğini açar (uygulama sınıfına)
@Cacheable("products")    -> kopya varsa metot çalışmaz; yoksa çalışır, sonuç saklanır
@CacheEvict(cacheNames = "products", key = "#productId") -> kopyayı siler
Veriyi değiştiren BÜTÜN metotlarda evict olmalı (yoksa stale data = bayat veri)
TTL: kopyanın ömrü. Evict unutulsa bile veri en fazla o kadar süre eski kalır
Stok kontrolü cache'ten yapılmaz -> siparişte veritabanından, kilitle okunur
```

---

## Gün Sonu

- [x] S1–S3
- [x] A: ORD-5 çalışıyor
- [x] B: Redis çalışıyor, redis-cli denendi
- [x] C: ikinci GET'te SQL yok
- [x] D: değişiklikten sonra eski veri gelmiyor (D1, D2, D3)
- [x] E1, E2 Accepted
- [x] F: M1, M2
- [x] Commit + push
- [ ] 2-3 iş başvurusu
- [x] ILERLEME.md Gün 71
