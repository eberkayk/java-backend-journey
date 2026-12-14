# Hafta 9 · Gün 4 (Gün 53) — N+1 problemi, EAGER / LAZY, JOIN FETCH

**Hedef:**
1. Dün C10'da gördüğün "2 randevu → 3 SQL" neden oldu, anlamak. Adı: **N+1 problemi**.
2. Çözmek: randevu listesi **kaç randevu olursa olsun tek SQL** ile gelsin.
3. Yeni küçük özellik: bir berberin randevuları.

Yeni olan 3 şey:
1. **N+1** — listeyi getirmek 1 SQL, sonra her farklı berber için 1 SQL daha
2. **EAGER / LAZY** — ilişkiyi "hemen" mi, "biri isteyince" mi getir
3. **`@Query` + `JOIN FETCH`** — repository'ye kendi sorgunu yazmak; randevu + berber tek SQL'de

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** `appointments` tablosunda **3 satır** var. Entity'ye bu alanı ekleyip uygulamayı başlatıyorsun:
```java
@ManyToOne
@JoinColumn(name = "barber_id", nullable = false)
private Barber barber;
```
Hibernate şunu dener: `alter table appointments add column barber_id integer not null`
(a) Var olan 3 satırın `barber_id` değeri ne olurdu? (b) PostgreSQL bu komutu kabul eder mi? (c) Uygulama açılır mı?

**S2.** Yukarıdaki kodda `@JoinColumn(name = "barber_id")` içindeki `barber_id` nedir?
- A) `barbers` tablosunda berberin **adını** tutan sütun
- B) `appointments` tablosunda berberin **id'sini** tutan sütun
- C) `barbers` tablosunun kendi `id` sütunu

**S3.** İki liste. `[8]` ile işaretli düğüm **aynı nesne** (iki liste orada birleşiyor). İki `1` ise **farklı** nesneler, sadece değerleri aynı.
```
A: 4 -> 1 -> [8] -> 5
B: 6 -> 1 -> [8] -> 5
```
```java
Set<ListNode> seen = new HashSet<>();
for (ListNode cur = headA; cur != null; cur = cur.next) seen.add(cur);
for (ListNode cur = headB; cur != null; cur = cur.next) {
    if (seen.contains(cur)) return cur;
}
return null;
```
`ListNode` içinde `equals` yazılmamış (yani `contains` adres karşılaştırır). Dönen düğümün `val`'i kaç? Neden `1` değil?

**S4.** (SQL)
```sql
-- Person: (1,'a@x'), (2,'b@x'), (3,'a@x'), (4,'c@x'), (5,'b@x'), (6,'a@x')
SELECT email
FROM Person
GROUP BY email
HAVING COUNT(*) > 2;
```
Ne döner?

---

## 1. Ders

### 1.1 Dünkü C10: 2 randevu, 3 SQL — neden?

Dün `GET /appointments` konsola şunu yazdı:
```
Hibernate: select a1_0.id,a1_0.barber_id,a1_0.customer_name,a1_0.start_time from appointments a1_0
Hibernate: select b1_0.id,b1_0.name from barbers b1_0 where b1_0.id=?
Hibernate: select b1_0.id,b1_0.name from barbers b1_0 where b1_0.id=?
```

Adım adım ne oldu:
1. `repo.findAll()` → **1. SQL**: randevuları getir. Ama bu SQL'de `barbers` yok, sadece `barber_id` sayısı var.
2. Hibernate her randevu için `Barber` nesnesi kurmak zorunda (`getBarber()` dolu olmalı). Elinde sadece `barber_id = 1`.
3. Mehmet'i getirmek için → **2. SQL** (`where id = 1`).
4. Kaan'ı getirmek için → **3. SQL** (`where id = 2`).

**Garson benzetmesi:** 10 masalık bir sipariş listesi var. Garson mutfağa bir kere gidip listeyi alıyor (1).
Sonra her masanın tatlısı için mutfağa **ayrı ayrı** gidip geliyor (+N). Toplam N+1 yolculuk.
Akıllı garson: "listeyi ve tatlıları **tek seferde** ver" der → 1 yolculuk.

Adı buradan: **N+1** = 1 (liste) + N (her ilişkili kayıt için bir tane daha).

**Bir detay — Hibernate'in defteri:** Hibernate bir istek boyunca getirdiği nesneleri bir deftere yazar.
Aynı berberi ikinci kez isteyen randevu olursa veritabanına gitmez, defterden verir.
Yani N = **randevu sayısı değil, farklı berber sayısı.**

| Randevu | Farklı berber | SQL     |
| ------- | ------------- | ------- |
| 2       | 2             | 1+2 = 3 |
| 6       | 3             | 1+3 = 4 |
| 100     | 1             | 1+1 = 2 |
| 100     | 100           | 1+100   |

Bugün 3 berberde fark etmez. Ama 500 berberli bir zincirde tek bir liste isteği **501 SQL** demek — her biri ağ üzerinden veritabanına gidip gelen ayrı bir yolculuk. Sayfa yavaşlar, veritabanı yorulur.
Mülakatlarda en çok sorulan JPA sorusu budur.

### 1.2 EAGER ve LAZY — "hemen mi, isteyince mi?"

Hibernate'e ilişkiyi **ne zaman** getireceğini söyleyebilirsin:

| Ayar    | Anlamı                                                                      | `@ManyToOne` için |
| ------- | --------------------------------------------------------------------------- | ----------------- |
| `EAGER` | randevuyu getirince berberi de **hemen** getir                              | **varsayılan**    |
| `LAZY`  | berberi **biri isteyince** (`getBarber().getName()` çağrılınca) getir       | elle yazarsın     |

Yazılışı:
```java
@ManyToOne(fetch = FetchType.LAZY)
```

**LAZY'de ne olur?** Hibernate randevuyu getirir, `barber` alanına gerçek berber yerine **vekil (proxy)** koyar:
içinde sadece `id` olan boş bir kutu. Biri kutudan `getName()` isterse **o an** SQL atıp kutuyu doldurur.

Tuzak: LAZY **N+1'i çözmez, sadece erteler.** Controller listeyi JSON'a çevirirken her randevunun berberinin adını yazmak zorunda
→ her kutu açılır → yine aynı sayıda SQL. Görev B'de kendin göreceksin.

### 1.3 Çözüm: JOIN FETCH — "listeyi ve berberleri tek seferde ver"

Senin SQL bilgin zaten cevabı biliyor:
```sql
SELECT a.*, b.*
FROM appointments a
JOIN barbers b ON b.id = a.barber_id;
```
Tek SQL, her satırda randevu + berberi. Hibernate'e bunu yaptırmak için repository'ye **kendi sorgunu** yazarsın:

```java
@Query("select a from Appointment a join fetch a.barber")
List<Appointment> findAllWithBarber();
```

Bu sorgu SQL değil, **JPQL**. Farkı:

| SQL (tablo dünyası)                       | JPQL (Java dünyası)                     |
| ----------------------------------------- | --------------------------------------- |
| tablo adı: `appointments`                 | **sınıf** adı: `Appointment`            |
| sütun: `a.barber_id`                      | **alan**: `a.barber`                    |
| `JOIN barbers b ON b.id = a.barber_id`    | `join a.barber` (ON'u Hibernate bilir)  |

- `select a from Appointment a` → "Appointment nesnelerini getir, kısaca `a` de".
- `join fetch a.barber` → "berberle **join** yap ve gelen berberi `barber` alanına **doldur** (fetch)". Artık doldurmak için ayrı SQL gerekmez.
- `@Query` → Spring metod adından sorgu üretmeye çalışmaz, senin yazdığını çalıştırır. Import: `org.springframework.data.jpa.repository.Query`.
- Hibernate bunu senin yazdığın SQL'e çevirir: `... from appointments a1_0 join barbers b1_0 on b1_0.id=a1_0.barber_id`.

### 1.4 Derived query'de sıralama

Metod adından sorgu üretmeyi biliyorsun (`existsByBarberIdAndStartTime`). Sonuna `OrderBy<Alan>` eklersen sıralar:
```java
List<Appointment> findByCustomerNameOrderByStartTime(String customerName);
// ... where customer_name = ? order by start_time
```
(Varsayılan küçükten büyüğe. Tersi: `...OrderByStartTimeDesc`.)

### Kağıda Yaz

```
N+1: liste için 1 SQL + her farklı ilişkili kayıt için 1 SQL daha
Hibernate defteri: aynı berberi bir istekte ikinci kez getirmez → N = farklı berber sayısı
@ManyToOne varsayılanı EAGER (hemen getir); LAZY = isteyince getir (proxy kutu)
LAZY N+1'i çözmez, sadece erteler (JSON yazılırken kutular açılır)
Çözüm JOIN FETCH: @Query("select a from Appointment a join fetch a.barber") → tek SQL
JPQL = tablo/sütun değil sınıf/alan adı yazılır
Derived query + OrderByStartTime → order by start_time
```

---

## 2. Görev A — N+1'i büyüt, say

Dünkü veritabanında Mehmet (1) ve Kaan (2) var, Ali → Mehmet ve Bora → Kaan randevuları var.
(id'ler sende farklıysa `GET /barbers` ile bak, kendi id'lerini kullan.)

**A1.** Postman ile ekle:
- `POST /barbers` `{ "name": "Emre" }`
- `POST /appointments` → `{ "customerName": "Cem", "startTime": "2026-12-22T11:00:00", "barberId": 1 }`
- `POST /appointments` → `{ "customerName": "Deniz", "startTime": "2026-12-22T10:00:00", "barberId": 3 }`
- `POST /appointments` → `{ "customerName": "Ece", "startTime": "2026-12-22T11:00:00", "barberId": 3 }`

**A2.** Şimdi 5 randevu, 3 farklı berber var. `GET /appointments` atmadan **önce** tahmin: kaç SQL? ___
Sonra at, konsoldaki `Hibernate:` satırlarını say: ___

**A3.** (hesap) 100 randevu, hepsi **farklı** berberde → kaç SQL? ___ · 100 randevu, hepsi **Mehmet**'te → kaç SQL? ___

---

## 3. Görev B — LAZY'yi dene

**B1.** `Appointment`'ta `@ManyToOne` → `@ManyToOne(fetch = FetchType.LAZY)` yap. Uygulamayı yeniden başlat.
`GET /appointments` atmadan önce tahmin: SQL sayısı azalır mı? ___
At → kaç SQL? ___

**B2.** Gelen JSON'da berberin içine bak. `id` ve `name` dışında hangi alan var? ___
(O alan proxy kutusunun kendi iç parçası; Jackson kutuyu gerçek berber sanıp onu da yazdı.)

**B3.** `fetch = FetchType.LAZY`'yi **geri sil** (`@ManyToOne` kalsın).
Neden: LAZY gerçek projelerde sık tercih edilir, ama entity'yi doğrudan JSON'a verdiğimiz sürece o tuhaf alan çıkıyor.
Cevap için ayrı bir sınıf (response DTO) kullanmayı öğrendiğimizde LAZY'ye döneceğiz.

---

## 4. Görev C — İki ticket + senin planın

> **RND-5 · Randevu listesi tek sorgu**
> - `GET /appointments` veritabanında **kaç randevu ve kaç berber olursa olsun tek SQL** çalıştırsın.
> - Cevap aynı kalsın (her randevuda `"barber": {"id":..,"name":..}`).

> **RND-6 · Bir berberin randevuları**
> - `GET /barbers/{id}/appointments` → **200**, o berberin randevuları, `startTime`'a göre **erkenden geçe** sıralı
> - Berberin hiç randevusu yok → **200**, boş liste `[]`
> - O id'de berber yok → **404**: `{"status":404,"message":"Barber not found: 9"}`

Chat'e yaz (**aşağıdaki "Plan karşılaştırma"ya bakmadan**). Sadece **değişen ve yeni** şeyleri yaz:
- **C1 (RND-5):** Hangi dosyada ne değişir? (repository'ye ne eklenir, service'te hangi satır değişir)
- **C2 (RND-6):** Repository'ye hangi metod? Service'e hangi metod, içinde ne kontrol? Endpoint hangi controller'a?
- **C3:** RND-6'da 404'ü kim fark eder? Yeni exception gerekiyor mu?

---

## 5. Plan karşılaştırma (C'yi yazdıktan sonra)

**RND-5**

| Dosya                   | Değişiklik                                                                                                  |
| ----------------------- | ----------------------------------------------------------------------------------------------------------- |
| `AppointmentRepository` | + `@Query("select a from Appointment a join fetch a.barber") List<Appointment> findAllWithBarber();`         |
| `AppointmentService`    | `findAll()` içinde `repo.findAll()` → `repo.findAllWithBarber()`                                             |

Controller değişmez: o hâlâ `service.findAll()` çağırıyor. Değişiklik bir katmanda kalıyor — katmanların faydası bu.

**RND-6**

| Dosya                   | Değişiklik                                                                                                                                    |
| ----------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| `AppointmentRepository` | + `List<Appointment> findByBarberIdOrderByStartTime(Integer barberId);`                                                                       |
| `AppointmentService`    | + `findByBarber(int barberId)`: berber yoksa `BarberNotFoundException`; varsa `repo.findByBarberIdOrderByStartTime(barberId)`                 |
| Controller              | + `@GetMapping("/barbers/{id}/appointments")` → `service.findByBarber(id)`. `AppointmentController`'a da `BarberController`'a da konabilir — **bu senin tasarım kararın** |

Notlar:
- **Berber kontrolü neden şart?** Kontrol olmasa olmayan berber için sorgu boş liste döner → 200 `[]`. Ticket 404 istiyor; "berber yok" ile "berber var, randevusu yok" ayrı durumlar.
- Kontrol için `barberRepo.findById(barberId).isEmpty()` (dün `create`'te yaptığın) ya da `!barberRepo.existsById(barberId)` — ikisi de olur.
- **Yeni exception yok:** `BarberNotFoundException` ve 404 handler'ı dün yazıldı.
- Sıralamayı service'te stream ile yapmak da çalışır; ama veritabanına yaptırmak (`order by`) daha doğal.

---

## 6. Görev D — Kanıtla

Uygulamayı yeniden başlat. Postman, **sırayla**:

- **D1:** `GET /appointments` → kaç `Hibernate:` satırı? ___ İçinde `join` geçiyor mu? ___
- **D2:** Bir randevu daha ekle (Mehmet, 12:00), `GET /appointments` → SQL sayısı değişti mi? ___
- **D3:** `GET /barbers/3/appointments` → status ___ , sıra (Deniz 10:00 önce mi?) ___
- **D4:** `GET /barbers/9/appointments` → status ___ , body ___
- **D5:** `POST /barbers` `{ "name": "Furkan" }`, sonra `GET /barbers/{Furkan'ın id'si}/appointments` → status ___ , body ___
- **D6:** D3'teki `Hibernate:` satırlarını yapıştır. Kaç SQL? ___ Her biri ne getiriyor (bir kelime)? ___

---

## 7. Görev E — LeetCode

- **E1:** LeetCode 19 — Remove Nth Node From End of List
  Planla (chat'e): **K1:** `1 -> 2 -> 3 -> 4 -> 5`, `n = 2` → hangi düğüm silinir, hangi düğümün `next`'i değişir?
  **K2:** `1 -> 2`, `n = 2` → baş düğüm silinir; ne döndürürsün? (LC 203'teki dummy düğüm aklına gelsin.)
- **E2:** LeetCode SQL 197 — Rising Temperature
  PostgreSQL'de tarihe sayı eklenir: `DATE '2026-12-14' + 1` = `2026-12-15`.
  **K1:** Hangi tabloyu kendisiyle join'lersin? ON koşulu ne olur (bir cümle)?

---

## ✅ Gün Sonu

- [ ] A: N+1'i saydın (5 randevu / 3 berber → ___ SQL)
- [ ] B: LAZY'nin SQL sayısını değiştirmediğini gördün, geri aldın
- [ ] RND-5: `GET /appointments` tek SQL (join)
- [ ] RND-6: `GET /barbers/{id}/appointments` 200 sıralı / 200 `[]` / 404
- [ ] LC 19 + SQL 197 accepted
- [ ] Commit + push, ILERLEME.md
