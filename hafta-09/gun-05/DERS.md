# Hafta 9 · Gün 5 (Gün 54) — Pagination (sayfalama)

**Hedef:**
1. Randevu listesi büyüyünce neden hepsini birden göndermediğimizi anlamak.
2. `GET /appointments` listesini **sayfa sayfa** vermek: `?page=1&size=3`.
3. Dünkü kazancı kaybetmemek: sayfalı liste de N+1'siz kalsın.

Yeni olan 3 şey:
1. **SQL'de sayfa** — `LIMIT` / `OFFSET`
2. **`Pageable` ve `Page<T>`** — Spring'de "hangi sayfayı istiyorum" ve "al, işte sayfan"
3. **Eşit değerde sıra** — sayfalamada neden ikinci bir sıralama (id) şart

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Entity'de ilişki şöyle (varsayılan, EAGER):
```java
@ManyToOne
@JoinColumn(name = "barber_id", nullable = false)
private Barber barber;
```
6 randevu var, berberleri sırayla: Mehmet, Mehmet, Kaan, Kaan, Kaan, Mehmet.
`repo.findAll()` kaç SQL çalıştırır?

**S2.** Aynı 6 randevu. İlişkiyi `@ManyToOne(fetch = FetchType.LAZY)` yaptın. Controller `findAll()` listesini olduğu gibi JSON'a çeviriyor (her randevunun içinde `"barber": {"id":..,"name":..}` yazılıyor).
Kaç SQL? Neden?

**S3.** Bu sorgu uygulama açılırken hata verir. İki hatayı bul:
```java
@Query("select a from appointments a join fetch a.barber_id")
List<Appointment> findAllWithBarber();
```
(Entity sınıfının adı `Appointment`, içindeki alan `private Barber barber;`, tablo adı `appointments`, sütun adı `barber_id`.)

**S4.** Liste `1 -> 2 -> 3`, `k = 0`:
```java
ListNode dummy = new ListNode(0, head);
ListNode cur = dummy;
for (int i = 0; i < k; i++) cur = cur.next;
cur.next = cur.next.next;
return dummy.next;
```
Döndürülen liste ne? `dummy` olmasa (`cur = head` ile başlasan) bu durumda ne sorun çıkardı?

---

## 1. Ders

### 1.1 Neden hepsini birden göndermiyoruz?

Bir e-ticaret sitesinde "ayakkabı" ara. 40.000 sonuç var. Site sana 40.000 ürünü tek seferde göstermez;
**ilk 24'ü** gösterir, altta `1 2 3 ... 1667` diye sayfa düğmeleri olur.

Neden? Hepsini göndermek şu demek:
1. Veritabanı 40.000 satır okur.
2. Java 40.000 nesne kurar (bellek).
3. 40.000 ürünlük JSON ağdan gider (yavaş, telefonda internet paketi yer).
4. Kullanıcı zaten ilk 20'sine bakıp çıkar.

Bizim berber dükkânında bugün 6 randevu var. Bir yıl sonra 20.000 olur. `GET /appointments` her seferinde 20.000 randevu döndürürse uygulama yavaşlar.
Çözüm: istemci **"bana şu sayfayı ver, sayfada şu kadar olsun"** der, sunucu sadece o kadarını getirir. Buna **pagination (sayfalama)** denir.

### 1.2 SQL'de sayfa: LIMIT ve OFFSET

SQL zaten bunu biliyor. PostgreSQL'de:
```sql
SELECT customer_name, start_time
FROM appointments
ORDER BY start_time, id
LIMIT 3      -- en fazla 3 satır ver
OFFSET 3;    -- ama önce ilk 3 satırı atla
```
- `LIMIT n` → en fazla n satır
- `OFFSET k` → baştan k satırı atla

Sayfa ile bağlantısı: sayfalar **0'dan** başlar (Spring de öyle sayar).

| Sayfa (`page`) | `size = 3` | Atlanan (`OFFSET`) | Gelen satırlar |
| -------------- | ---------- | ------------------ | -------------- |
| 0              | 3          | 0                  | 1, 2, 3        |
| 1              | 3          | 3                  | 4, 5, 6        |
| 2              | 3          | 6                  | 7, 8, 9        |

Kural: **`OFFSET = page × size`**.

### 1.3 ORDER BY neden şart — ve neden `id` de var?

`ORDER BY` yazmazsan PostgreSQL satırları **istediği sırada** verir. Bugün 1. sayfada gördüğün randevu yarın 2. sayfada da çıkabilir.
Sayfalama ancak sıra **sabitse** anlamlı.

İkinci tuzak: **eşit değerler.** Sende 3 randevu aynı saatte (10:00): Ali, Bora, Deniz.
Sadece `ORDER BY start_time` dersen bu üçünün kendi arasındaki sırası garanti değil.
3'er kişilik sayfalarda sınır tam bu üçünün ortasına denk gelirse, Bora hem 1. sayfada hem 2. sayfada çıkabilir, Deniz hiç çıkmayabilir.
Çözüm: eşitlik olursa **ikinci bir sıralama**: `ORDER BY start_time, id`. id hiç tekrar etmez → sıra her zaman aynı.

### 1.4 Toplam kaç tane? — ikinci SQL

Sayfanın altında "Sayfa 2 / 3" yazmak için istemci **toplam kayıt sayısını** da bilmeli. `LIMIT`'li sorgu bunu söylemez.
Bu yüzden sayfalı bir istekte genelde **2 SQL** çalışır:
```sql
SELECT ... ORDER BY start_time, id LIMIT 3 OFFSET 3;   -- sayfanın kendisi
SELECT count(*) FROM appointments;                       -- toplam kaç tane
```
Toplam 8 kayıt, `size = 3` → `totalPages = 3` (3 + 3 + 2).

### 1.5 Spring'de: `Pageable` (istek) ve `Page<T>` (cevap)

Spring Data bu iki SQL'i senin yerine yazar. İki yeni tip öğreneceksin:

**`Pageable` = istek fişi.** İçinde 3 bilgi: kaçıncı sayfa, sayfada kaç tane, nasıl sıralı.
Repository metoduna **son parametre** olarak verirsin:
```java
Page<Appointment> findByCustomerName(String customerName, Pageable pageable);
```
Spring bunu görünce SQL'e `order by ... offset ... fetch first ... rows only` ekler (bu PostgreSQL'de `OFFSET ... LIMIT ...` ile aynı şey, standart SQL yazılışı) ve count sorgusunu da kendisi kurar.
`@Query` ile yazdığın metodlarda da çalışır — `Pageable` parametresini eklemen yeter.

**`Page<T>` = cevap paketi.** İçinde: o sayfanın kayıtları (`getContent()`), toplam kayıt (`getTotalElements()`), toplam sayfa (`getTotalPages()`), bu sayfanın numarası (`getNumber()`).
Liste değil, **liste + bilgi**.

**Controller'da `Pageable` nereden gelir?** URL'den. Controller metoduna `Pageable` parametresi koyarsan Spring adresteki şu parçaları okuyup doldurur:
```
GET /appointments?page=1&size=3&sort=customerName,desc
```
- `page` → sayfa numarası (0'dan)
- `size` → sayfada kaç tane
- `sort` → `alan,yön` (yön `asc` ya da `desc`). Birden fazla sıralama: `&sort=startTime&sort=id`

Adreste hiçbiri yoksa varsayılanı sen söylersin:
```java
@GetMapping("/appointments")
Page<Appointment> getAppointments(@PageableDefault(size = 5, sort = {"startTime", "id"}) Pageable pageable) { ... }
```
(Import'lar: `org.springframework.data.domain.Page`, `org.springframework.data.domain.Pageable`, `org.springframework.data.web.PageableDefault`.)

### 1.6 İki ayar (application.properties)

**JSON şekli.** `Page`'i olduğu gibi döndürürsen Spring konsola bir WARN basar ("Serializing PageImpl instances as-is is not supported")
ve JSON'a `pageable`, `sort`, `first`, `last`, `empty`... gibi bir sürü iç alan yazar. Bu ayarla JSON sade ve sabit olur:
```properties
spring.data.web.pageable.serialization-mode=via-dto
```
Cevap şu şekle girer:
```json
{
  "content": [ {randevu}, {randevu}, {randevu} ],
  "page": { "size": 3, "number": 1, "totalElements": 8, "totalPages": 3 }
}
```

**Üst sınır.** İstemci `?size=1000000` yazarsa sayfalamanın anlamı kalmaz. Spring'in varsayılan üst sınırı 2000. Kendi sınırını koy:
```properties
spring.data.web.pageable.max-page-size=50
```
Artık `size=5000` istense de en fazla 50 gelir (hata vermez, sessizce 50'ye indirir).

### Kağıda Yaz

```
Pagination: hepsini değil, istenen sayfayı gönder (page 0'dan başlar)
SQL: LIMIT n OFFSET k  →  OFFSET = page × size
Sayfalamada ORDER BY şart; eşit değer varsa ikinci sıralama: start_time, id
Sayfalı istek = 2 SQL: sayfa (limit/offset) + count(*)
Pageable = istek (page, size, sort) · Page<T> = cevap (content + toplam bilgisi)
Controller: Pageable parametresi URL'den dolar; @PageableDefault ile varsayılan
properties: serialization-mode=via-dto (sade JSON) · max-page-size=50
```

---

## 2. Görev A — SQL'de sayfa

**A1.** Postman ile 2 randevu ekle (Furkan'ın id'si 4, Kaan 2 — sende farklıysa `GET /barbers` ile bak):
- `POST /appointments` → `{ "customerName": "Gizem", "startTime": "2026-12-22T09:00:00", "barberId": 4 }`
- `POST /appointments` → `{ "customerName": "Hakan", "startTime": "2026-12-22T13:00:00", "barberId": 2 }`

Şimdi 8 randevu var.

**A2.** psql'de (`psql -U postgres -d randevu`) çalıştır, çıkan isimleri yaz:
```sql
SELECT id, customer_name, start_time FROM appointments ORDER BY start_time, id;
```
Sıra: ___

**A3.** Çalıştırmadan **önce** tahmin et, sonra çalıştır:
```sql
SELECT customer_name FROM appointments ORDER BY start_time, id LIMIT 3 OFFSET 3;
```
Tahmin: ___ · Gerçek: ___

**A4.** (hesap) `size = 3` ile **2 numaralı** sayfa (üçüncü sayfa) için `OFFSET` kaç? ___ Kaç satır gelir? ___ · `size = 5` ile toplam kaç sayfa? ___

---

## 3. Görev B — Ticket + senin planın

> **RND-7 · Randevu listesi sayfalı**
> - `GET /appointments` artık **sayfa** döndürsün: `?page=1&size=3` → 2. sayfa, 3 randevu.
> - Parametre yoksa: ilk sayfa, **5** randevu.
> - Varsayılan sıra: `startTime` erkenden geçe; **aynı saattekiler `id`'ye göre**.
> - `?sort=customerName,desc` gibi başka sıralama da çalışsın.
> - Cevap şekli: `{"content":[...], "page":{"size":..,"number":..,"totalElements":..,"totalPages":..}}` — konsolda "Serializing PageImpl" WARN'ı **olmasın**.
> - `size` en fazla **50**.
> - Olmayan sayfa (`?page=99`) → **200**, `content` boş.
> - N+1 geri gelmesin: sayfanın kendisi **tek SQL (join'li)**, artı count.

Chat'e yaz (**aşağıdaki "Plan karşılaştırma"ya bakmadan**). Sadece **değişen ve yeni** şeyleri yaz:
- **B1:** Repository'de ne değişir? (metodun parametresi ve dönüş tipi)
- **B2:** Service'te ne değişir?
- **B3:** Controller'da ne değişir? Varsayılan 5 ve sıralamayı nereye yazarsın?
- **B4:** `application.properties`'e ne eklenir?

---

## 4. Plan karşılaştırma (B'yi yazdıktan sonra)

| Dosya                    | Değişiklik                                                                                                                                       |
| ------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------ |
| `AppointmentRepository`  | `findAllWithBarber()`: `List<Appointment> findAllWithBarber()` → `Page<Appointment> findAllWithBarber(Pageable pageable)` (aynı `@Query` kalır)  |
| `AppointmentService`     | `findAll()` → `Page<Appointment> findAll(Pageable pageable)`, içinde `repo.findAllWithBarber(pageable)`                                           |
| `AppointmentController`  | `getAppointments(@PageableDefault(size = 5, sort = {"startTime", "id"}) Pageable pageable)`, dönüş `Page<Appointment>`                            |
| `application.properties` | + `spring.data.web.pageable.serialization-mode=via-dto` · + `spring.data.web.pageable.max-page-size=50`                                          |

Notlar:
- `@Query`'ye `order by` **yazma**: sıralama `Pageable`'ın içinden gelir, Spring sorgunun sonuna kendisi ekler. Sen de yazarsan `?sort=` ile çakışır.
- Count sorgusunu Spring kendisi kurar: `select count(a1_0.id) from appointments a1_0` (join fetch'i count'a taşımaz).
- Yeni exception yok: olmayan sayfa hata değil, boş sayfadır.
- `BarberController`, `GET /barbers/{id}/appointments` **değişmez** (bugünkü ticket sadece `GET /appointments`).

---

## 5. Görev C — Kanıtla

Uygulamayı yeniden başlat. Postman, **sırayla**:

- **C1:** `GET /appointments` (parametresiz) → kaç randevu geldi? ___ `page` kısmı: ___
  Konsoldaki `Hibernate:` satırları: kaç SQL? ___ Birincisinde `join` ve `order by` var mı? ___
- **C2:** `GET /appointments?page=1&size=3` → isimler ___ (A3'teki cevabınla aynı mı?) · `page.number` ___
- **C3:** `GET /appointments?page=2&size=3` → kaç randevu? ___ `totalPages` ___
- **C4:** `GET /appointments?page=99` → status ___ · `content` ___
- **C5:** `GET /appointments?size=5000` → `page.size` kaç? ___
- **C6:** `GET /appointments?sort=customerName,desc&size=3` → isimler ___ · SQL'deki `order by` ne? ___
- **C7:** (tahmin sorusu — bilmemen normal) `GET /appointments?size=20` → toplam 8 randevu var, sayfa 20'lik. Kaç SQL çalışır? Tahmin: ___ Gerçek: ___
  İpucu: Spring ilk sayfada 8 kayıt aldı, sayfa 20 kişilikti. Toplamı öğrenmek için count'a ihtiyacı var mı?
- **C8:** Konsolda "Serializing PageImpl" yazan bir WARN var mı? ___

---

## 6. Görev D — LeetCode

- **D1:** LeetCode 2095 — Delete the Middle Node of a Linked List
  Ortadaki düğümün indeksi `n / 2` (n = düğüm sayısı, 0'dan sayarak).
  Planla (chat'e): **K1:** `1 -> 3 -> 4 -> 7 -> 1 -> 2 -> 6` → silinen düğümün değeri ne? Hangi düğümün `next`'i değişir?
  **K2:** Tek düğüm `[1]` → ne döndürürsün?
  (Ortayı bulmak LC 876'daki slow/fast ile de olur; ama burada ortanın **bir öncekinde** durman lazım.)
- **D2:** LeetCode SQL 1873 — Calculate Special Bonus
  Yeni yapı: `CASE WHEN koşul THEN değer ELSE başka_değer END` → bir sütunun değerini koşula göre seçer.
  ```sql
  SELECT name, CASE WHEN age >= 18 THEN 'yetişkin' ELSE 'çocuk' END AS grup FROM people;
  ```
  PostgreSQL'de tek sayı: `x % 2 = 1` · "M ile başlamıyor": `name NOT LIKE 'M%'`.
  **K1:** Bonus hangi iki koşul **birlikte** sağlanınca `salary`, yoksa 0?

---

## ✅ Gün Sonu

- [ ] A: `LIMIT 3 OFFSET 3` → 4., 5., 6. kayıt; `OFFSET = page × size`
- [ ] RND-7: `GET /appointments` sayfalı, varsayılan 5, `startTime, id` sıralı, max 50, sade JSON
- [ ] C: 2 SQL (join'li sayfa + count), boş sayfa 200, WARN yok
- [ ] LC 2095 + SQL 1873 accepted
- [ ] Commit + push, ILERLEME.md
