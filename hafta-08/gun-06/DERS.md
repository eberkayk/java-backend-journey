# Hafta 8 · Gün 6 (Gün 49) — HAFTA 8 SINAVI (Spring Boot)

**Hedef:** Hafta 8'in tamamını (IoC/DI → katmanlar → controller → DTO + validation → global exception handling → 409) tek sınavla ölçmek.
C bölümü yine **kapalı kitap, sıfırdan kod**: bu sefer küçük bir **Spring Boot API**.

**Süre:** Tekrar 15 dk · Sınav 140 dk · Mola · Not + düzeltme · LeetCode

**Kurallar:**
- Kapalı kitap: not, DERS dosyaları, eski proje kodu (`todo-api`, `randevu-api`), internet **yok**. **AI kapalı**.
- IntelliJ'de derlemek, uygulamayı çalıştırmak, Postman ile denemek **serbest**.
- Başlangıç/bitiş saatini `SINAV.md`'ye yaz. 140 dk dolunca bırak — yarım cevap da teslim edilir.
- Test yazmana gerek yok. C bölümünü ben kendi isteklerimle (14 kontrol) deniyorum.

---

## 0. Kurulum (5 dk) — sınav süresine dahil değil

Sınav projesi hazır: `hafta-08/gun-06/exam` (Spring Boot 4.2.0, Web + Validation, içinde sadece `ShopApplication`).

1. IntelliJ → sağdaki **Maven** paneli → **+** → `hafta-08/gun-06/exam/pom.xml` seç.
2. `ShopApplication`'ı çalıştır → konsolda `Tomcat started on port 8080` görünmeli. Sonra durdur.
3. `randevu-api` / `todo-api` açıksa **durdur** (ikisi de 8080 ister).
4. Paket: `com.eberkayk.shop` — bütün sınıfların bu klasöre (`src/main/java/com/eberkayk/shop`).

---

## 1. Tekrar (15 dk) — sınavdan ÖNCE, notlara bakmak serbest

1. Hafta 8 kağıt notlarını oku.
2. Tek bakış — bu hafta kaçanlar:
   - Handler'ı **olmayan** exception (ör. `IllegalStateException`) → **500**.
   - Body'de **eksik** alan: `Integer` + `@NotNull` → **senin** handler'ın mesajı; `int` (primitive) → Spring'in kendi 400'ü.
   - `Optional` yazdırma: `println(opt)` → `Optional[Ali]` / `Optional.empty`; `orElse` / `orElseThrow` kutuyu **açar**.
   - `throw`'dan sonraki satırlar **çalışmaz**.
3. Sorun varsa **şimdi** sor. Sınav başladıktan sonra soru yok.

---

## 🧪 SINAV (140 dk)

| Bölüm             | Nerede          | Puan | Önerilen süre |
| ----------------- | --------------- | ---- | ------------- |
| A — Teori         | `SINAV.md`      | 25   | 25 dk         |
| B — Çıktı tahmini | `SINAV.md`      | 25   | 25 dk         |
| C — Sıfırdan kod  | `exam/` projesi | 50   | 90 dk         |

### Konu bazında puan

| Konu                            | Sorular        | Puan |
| ------------------------------- | -------------- | ---- |
| IoC / DI / bean                 | A1, A2, A3, B2 | 15   |
| Katmanlar / controller / status | A4, A5, B1     | 11   |
| DTO / validation                | A6, A7, B3     | 11   |
| Global exception handling       | A8             | 3    |
| Java temelleri (Optional, list) | B4, B5         | 10   |
| Spring Boot API (sıfırdan)      | C1–C6          | 50   |
| **Toplam**                      |                | 100  |

---

### Bölüm A + B → `SINAV.md`

Sorular orada hazır.

---

### Bölüm C — Sıfırdan kod (50p) → `exam/src/main/java/com/eberkayk/shop/`

Küçük bir **ürün (stok) API'si**. 10 dosya, hepsi küçük.
Her sınıfın alanları, constructor'ı ve metotları **kendi başlığının altında**. Yazmadan önce koşul listesini oku,
bitince `SINAV.md`'deki spec ritüelinde her koşulu ✔ diye işaretle.

Uygulama **boş** başlar (örnek veri yok).

---

#### C1. Record'lar (6p)

**`Product`** — `record`, alanlar bu sırayla:

| Alan    | Tip      |
| ------- | -------- |
| `id`    | `int`    |
| `name`  | `String` |
| `stock` | `int`    |

**`CreateProductRequest`** — `record`, POST body'si (DTO). Alanlar ve kuralları:

| Alan    | Tip       | Kural                                |
| ------- | --------- | ------------------------------------ |
| `name`  | `String`  | boş / sadece boşluk / eksik olamaz   |
| `stock` | `Integer` | eksik olamaz, **0'dan büyük** olmalı |

Hangi annotation'lar → **senin bulman gereken** (bu hafta hepsini kullandın).

---

#### C2. Repository (10p)

**`ProductRepository`** — `interface`, 4 metot:

```
List<Product>     findAll()
Optional<Product> findById(int id)
Product           create(String name, int stock)
boolean           existsByName(String name)
```

**`InMemoryProductRepository`** — interface'i implement eder, Spring bean'i olmalı.
- **Alanlar:** senin tasarım kararın (bir `Map` + bir sayaç önerilir).
- **`findAll()`** → bütün ürünler, **id küçükten büyüğe**.
- **`findById(id)`** → varsa dolu, yoksa boş `Optional`.
- **`create(name, stock)`** → ilk ürünün id'si **1**, sonra 2, 3 ... Yeni `Product`'ı sakla, döndür.
- **`existsByName(name)`** → aynı isimde (birebir eşit) ürün var mı.

---

#### C3. Exception'lar (4p)

İkisi de `RuntimeException`'dan türer, her biri ayrı dosyada.

| Sınıf                       | Constructor     | Mesaj (birebir)               |
| --------------------------- | --------------- | ----------------------------- |
| `ProductNotFoundException`  | `(int id)`      | `Product not found: 7`        |
| `DuplicateProductException` | `(String name)` | `Product already exists: Pen` |

---

#### C4. `ProductService` (10p)

Spring bean'i olmalı. **Alan:** `ProductRepository repo` — constructor ile **dışarıdan** gelir, içeride `new` **yok**.

| Metot                                     | Ne yapar                                                                                            |
| ----------------------------------------- | --------------------------------------------------------------------------------------------------- |
| `List<Product> findAll(Integer minStock)` | `minStock` `null` → bütün ürünler. Değilse → sadece `stock >= minStock` olanlar (id sırası korunur) |
| `Product findById(int id)`                | varsa ürün, yoksa `ProductNotFoundException`                                                        |
| `Product create(String name, int stock)`  | o isim zaten varsa `DuplicateProductException`; yoksa repo'ya kaydet, döndür                        |

---

#### C5. Hata cevapları (10p)

**`ErrorResponse`** — `record`: `int status`, `String message`.

**`GlobalExceptionHandler`** — bütün controller'lar için ortak hata masası. 3 handler:

| Exception                             | Status | Body örneği                                                                                            |
| ------------------------------------- | ------ | ------------------------------------------------------------------------------------------------------ |
| `ProductNotFoundException`            | 404    | `{"status":404,"message":"Product not found: 99"}`                                                     |
| `DuplicateProductException`           | 409    | `{"status":409,"message":"Product already exists: Pen"}`                                               |
| validation hatası (`@Valid` patlarsa) | 400    | `{"status":400,"message":"name must not be blank"}` → **ilk** hatalı alanın adı + boşluk + hata mesajı |

---

#### C6. `ProductController` (10p)

Alan: `ProductService service` (constructor ile).

| İstek                                                       | Başarılı cevap                                                           |
| ----------------------------------------------------------- | ------------------------------------------------------------------------ |
| `GET /products`                                             | 200 + liste. İsteğe bağlı query parametresi: `?minStock=5` (yoksa hepsi) |
| `GET /products/{id}`                                        | 200 + ürün                                                               |
| `POST /products` (body: `CreateProductRequest`, doğrulanır) | **201** + `Location: /products/{yeni id}` + body'de ürün                 |

---

#### Kendi kontrolün için (Postman, sırayla, uygulama yeni açılmış)

| #   | İstek                                        | Beklenen                          |
| --- | -------------------------------------------- | --------------------------------- |
| 1   | `POST /products` `{"name":"Pen","stock":10}` | 201, `Location: /products/1`      |
| 2   | `POST /products` `{"name":"Pen","stock":5}`  | 409 `Product already exists: Pen` |
| 3   | `POST /products` `{"name":"Cup"}`            | 400 `stock must not be null`      |
| 4   | `GET /products/99`                           | 404 `Product not found: 99`       |

(Bunlar benim 14 kontrolümün bir kısmı. Kalanları sen düşün: spec'teki her satır bir kontrol.)

---

## ☕ Bitince

`SINAV.md` + `exam/` kaydet, uygulamayı **durdur**, chat'e **"bitti"** yaz.
Ben: C'yi temiz açılmış uygulamada 14 istekle deniyorum, A + B'yi okuyorum → konu bazında not.
Sonra yanlışları birlikte düzeltiyoruz.

---

## 🧩 Sınavdan sonra — LeetCode (30 dk)

| #   | Problem                                                                                                                                                   | Konu                                           |
| --- | --------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------- |
| L1  | [203. Remove Linked List Elements](https://leetcode.com/problems/remove-linked-list-elements/)                                                            | linked list'ten silme (dummy düğüm)            |
| L2  | [1050. Actors and Directors Who Cooperated At Least Three Times](https://leetcode.com/problems/actors-and-directors-who-cooperated-at-least-three-times/) | iki kolonla `GROUP BY` + `HAVING` (PostgreSQL) |

---

## 🔧 GIT (10 dk)

```bash
git add hafta-08/gun-06
git status            # sadece .md, .java, pom.xml, mvnw, .mvn, application.properties
git commit -m "feat: day 49 - week 8 exam"
git push
```

Not verildikten sonra: `ILERLEME.md` → Gün 49 logu + **Haftalık Kontrol tablosunda Hafta 8 satırı** → `docs: day 49 progress log`.
(ILERLEME satırlarını ben hazırlarım.)

---

## ✅ Gün Sonu

- [ ] Kurulum (Maven panelinde `exam`, uygulama açılıyor)
- [ ] Tekrar 15 dk
- [ ] Sınav: `SINAV.md` A + B, `exam/` C1–C6
- [ ] Not → yanlışları düzelt
- [ ] LeetCode 203 + SQL 1050
- [ ] Commit + push

Sayaç: 97 + 1 (L2) = **98** SQL sorusu.
**Sonraki:** Hafta 9 — Spring Data JPA / Hibernate (randevu-api PostgreSQL'e geçer).
