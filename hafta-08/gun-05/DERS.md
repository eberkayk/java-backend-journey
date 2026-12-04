# Hafta 8 · Gün 5 (Gün 48) — Proje 1 başlıyor: Randevu API iskeleti

**Hedef:** CV'ye girecek asıl projenin ilk günü. Yeni bir Spring Boot projesi aç,
randevu oluştur / listele / tek getir çalışsın. Yeni olan 3 şey:
1. JSON'da **tarih-saat** (`LocalDateTime`)
2. `@NotNull`, `@Future` validation
3. **409 Conflict** — "isteğin düzgün ama o saat dolu"

Gün sonunda: `POST /appointments` aynı saate ikinci randevuyu **409** ile reddediyor.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- todo-api'deki kendi kodunu açıp bakmak **serbest**. Bugün çoğu şey tekrar, yeni olan az.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Ne yazdırır?
```java
ListNode a = new ListNode(1);
ListNode b = new ListNode(2);
a.next = b;
a.next = a.next.next;
System.out.println(a.next);
```

**S2.** `GlobalExceptionHandler`'da **sadece** şu handler var:
```java
@ExceptionHandler(TodoNotFoundException.class)
ResponseEntity<ErrorResponse> handleNotFound(TodoNotFoundException e) { ... 404 ... }
```
Service'te şu satır çalışıyor: `throw new IllegalStateException("bozuk");`
İstemci hangi status'u görür? ___

**S3.** (tahmin sorusu — bilmemen normal. İpucu: `LocalDate`'i expense-tracker'da kullandın, bu onun saatli hali.)
```java
LocalDateTime a = LocalDateTime.of(2026, 12, 10, 14, 0);   // 10 Aralık 14:00
LocalDateTime b = LocalDateTime.of(2026, 12, 10, 15, 0);   // 10 Aralık 15:00
System.out.println(a.isBefore(b));
System.out.println(a.equals(LocalDateTime.of(2026, 12, 10, 14, 0)));
```

**S4.** (SQL) Tablo `appointments`:

| id | customer |
| -- | -------- |
| 1  | Ali      |
| 2  | Bora     |
| 3  | Ali      |

```sql
SELECT customer, COUNT(*) FROM appointments GROUP BY customer HAVING COUNT(*) > 1;
```
Kaç satır, ne döner? ___

---

## 1. Ders

### 1.1 Neden yeni proje?

todo-api **antrenman** sahasıydı. Randevu API ise **CV'ye girecek** proje.
Önümüzdeki 4 hafta hep bunun üstüne ekleyeceğiz:

| Hafta | Randevu API'ye ne eklenecek              |
| ----- | ---------------------------------------- |
| 8     | iskelet (bugün) — veriler map'te         |
| 9     | PostgreSQL + JPA (map gidiyor)           |
| 10    | testler + kullanıcı girişi (JWT)         |
| 11    | Docker, CI, Swagger, internete yayınlama |

Hafta 9'da map yerine veritabanı gelince **sadece repository** değişecek.
Controller ve service'e dokunmayacağız. Repository'yi interface + implementasyon diye ikiye ayırmamızın sebebi buydu.

### 1.2 Senaryo

Bir berber düşün. Müşteri "20 Aralık saat 14:00'e randevu istiyorum" der.
- Berber deftere yazar, randevuya bir numara verir → `id`
- Kimin randevusu? → `customerName`
- Ne zaman? → `startTime`
- O saatte başka biri zaten yazılıysa: **"O saat dolu"** der.

Bugün her randevu tek bir saat noktası. "14:00 dolu" = başka biri **tam olarak** 14:00'ü almış.
(Süreli randevu, 14:00–14:30 ile 14:15 çakışması gibi şeyler sonra.)

### 1.3 Tarih-saat JSON'da nasıl gider?

JSON'da tarih tipi **yok**. Sadece metin, sayı, true/false, liste, nesne var.
O yüzden tarih-saat **metin** olarak gider, belli bir formatta:
```
"2026-12-20T14:00:00"
 yıl  ay gün  saat:dk:sn
```
Ortadaki `T` sadece "buradan sonra saat başlıyor" ayıracı. Bu formatın adı **ISO-8601**.

Güzel haber: Record'da alanı `LocalDateTime` yaparsan Spring bu metni **kendisi** çevirir.
- Gelen JSON `"2026-12-20T14:00:00"` → Java'da `LocalDateTime`
- Dönen `LocalDateTime` → JSON'da yine `"2026-12-20T14:00:00"`

Format bozuksa (`"yarın 14"`) Spring daha senin metoduna gelmeden **400** döner (bozuk JSON gibi).

### 1.4 İki yeni validation

| Etiket     | Ne kontrol eder                                  |
| ---------- | ------------------------------------------------ |
| `@NotNull` | alan JSON'da hiç yoksa / `null`sa → 400          |
| `@Future`  | tarih **şu andan sonra** değilse → 400           |

Neden `startTime` için `@NotBlank` değil? `@NotBlank` sadece **metin** içindir ("boş/sadece boşluk").
`LocalDateTime` metin değil; onun için "hiç gelmedi mi?" sorusu = `@NotNull`.

### 1.5 Validation mı, iş kuralı mı? → 409

İki tür "hayır" var:

1. **Validation:** Sadece gelen isteğe bakarak cevaplanır.
   "İsim boş mu?", "tarih geçmişte mi?" → başka hiçbir şeye bakmaya gerek yok → **400**, etiketle çözülür.
2. **İş kuralı:** Cevaplamak için **mevcut verilere** bakmak gerekir.
   "Bu saat dolu mu?" → tek başına istek düzgün; ama defterdeki diğer randevularla çakışıyor.
   Etiket bunu bilemez, defteri bilen **service** kontrol eder.

İkinci durumun status kodu: **409 Conflict** = "isteğin düzgün ama sunucudaki mevcut durumla çelişiyor".

Akış:
```
Controller --@Valid--> (bozuksa 400, metoda hiç girmez)
     |
  Service: o saat dolu mu? → doluysa AppointmentConflictException fırlat
     |
GlobalExceptionHandler: AppointmentConflictException → 409
```

### Kağıda Yaz

```
Tarih-saat JSON'da metin: "2026-12-20T14:00:00" (ISO-8601), Spring LocalDateTime'a kendi çevirir
@NotBlank = metin için, @NotNull = metin olmayan alan için, @Future = gelecekte mi
Validation (400): sadece isteğe bakarak → etiket
İş kuralı (409): mevcut veriye bakmak gerekir → service kontrol eder, exception fırlatır
409 Conflict = istek düzgün ama mevcut durumla çakışıyor
Repository interface'i → Hafta 9'da sadece implementasyon değişecek
```

---

## 2. Görev A — Proje oluştur

**A1.** Önce todo-api çalışıyorsa **durdur** (ikisi de 8080'i ister).

**A2.** https://start.spring.io

| Alan            | Değer                                  |
| --------------- | -------------------------------------- |
| Project         | Maven                                  |
| Language        | Java                                   |
| Spring Boot     | 4.2.0                                  |
| Group           | `com.eberkayk`                         |
| Artifact / Name | `randevu-api`                          |
| Package name    | `com.eberkayk.randevu_api`             |
| Packaging       | Jar                                    |
| Java            | 25                                     |
| Dependencies    | **Spring Web** + **Validation**        |

GENERATE → zip'i aç → `C:\dev\roadmap backend\projects\randevu-api`. IntelliJ'de `randevu-api` klasörünü aç.
Çalıştır → `A2: port ___`

---

## 3. Görev B — Veri: record'lar + repository

### Record: `Appointment`
- Alanlar: `int id`, `String customerName`, `LocalDateTime startTime`

### Record: `CreateAppointmentRequest`
- Alanlar: `String customerName`, `LocalDateTime startTime`
- `customerName` → `@NotBlank`
- `startTime` → `@NotNull` **ve** `@Future` (ikisi birden)

### Interface: `AppointmentRepository`
- `List<Appointment> findAll()`
- `Optional<Appointment> findById(int id)`
- `Appointment create(String customerName, LocalDateTime startTime)`
- `boolean existsByStartTime(LocalDateTime startTime)` → o saatte randevu var mı

### Sınıf: `InMemoryAppointmentRepository` (`@Repository`, interface'i implement eder)
- Alanlar: `Map<Integer, Appointment>` + `int nextId = 1` (todo-api'deki gibi)
- Constructor'da örnek veri **yok** — boş başlasın.
- `create`: yeni id ver, map'e koy, döndür.
- `existsByStartTime`: map'teki randevulardan herhangi birinin `startTime`'ı verilene **eşit** mi.
  Döngüyle de olur, stream'le de — **senin tasarım kararın**.

- **B1:** `existsByStartTime` içinde saatleri karşılaştırırken `==` mi kullandın `.equals` mi? Neden? ___

---

## 4. Görev C — Service + hatalar

### Sınıf: `AppointmentNotFoundException` (`RuntimeException`'dan)
- Constructor `(int id)` → mesaj: `"Appointment not found: " + id`

### Sınıf: `AppointmentConflictException` (`RuntimeException`'dan)
- Constructor `(LocalDateTime startTime)` → mesaj: `"Slot already taken: " + startTime`

### Sınıf: `AppointmentService` (`@Service`)
- Alan: `AppointmentRepository repo` (constructor ile gelir)
- `List<Appointment> findAll()`
- `Appointment findById(int id)` → yoksa `AppointmentNotFoundException`
- `Appointment create(String customerName, LocalDateTime startTime)`
  - O saat doluysa → `AppointmentConflictException`
  - Değilse → `repo.create(...)` sonucunu döndür

### Record: `ErrorResponse`
- todo-api'deki ile aynı (`int status`, `String message`). Kopyalayabilirsin.

### Sınıf: `GlobalExceptionHandler` (`@RestControllerAdvice`)
- todo-api'dekini kopyala, sonra:
  - `TodoNotFoundException` → `AppointmentNotFoundException` (404)
  - **yeni** handler: `AppointmentConflictException` → **409**
  - validation handler (400) aynen kalsın
  - `IllegalArgumentException` handler'ı bu projede gereksiz, silebilirsin

- **C1:** 409 için `HttpStatus.___` kullandın.

---

## 5. Görev D — Controller + test

### Sınıf: `AppointmentController` (`@RestController`)
- `GET /appointments` → `List<Appointment>`
- `GET /appointments/{id}` → `Appointment`
- `POST /appointments` → `@Valid @RequestBody CreateAppointmentRequest` alır, **201** + `Location` header + body
  (todo-api'deki `postTodo` ile aynı kalıp)

Test (Postman, **sırayla**, arada uygulamayı yeniden başlatma):

- **D1:** `POST /appointments` `{ "customerName": "Ali", "startTime": "2026-12-20T14:00:00" }` → status ___ , `Location` ___
- **D2:** `POST` `{ "customerName": "Cem", "startTime": "2026-12-20T14:00:00" }` → status ___ , body ___
- **D3:** `POST` `{ "customerName": "Cem", "startTime": "2020-01-01T10:00:00" }` → status ___ , message ___
- **D4:** `POST` `{ "customerName": "Cem" }` → status ___ , message ___
- **D5:** `POST` `{ "customerName": "Cem", "startTime": "yarin 14" }` → status ___ . Bu cevap **senin** handler'ından mı geldi? ___
- **D6:** `GET /appointments/99` → status ___ , body ___
- **D7:** D2 ile D3 ikisi de "hayır" dedi. Biri 409 biri 400. Farkı **bir cümleyle**: ___

---

## 6. Görev E — LeetCode

- **E1:** LeetCode 141 — Linked List Cycle (ipucu: LC 876'da kullandığın yavaş/hızlı işaretçi)
- **E2:** LeetCode SQL 1729 — Find Followers Count (`GROUP BY` + `COUNT` + `ORDER BY`)

---

## ✅ Gün Sonu

- [ ] `randevu-api` projesi açıldı ve çalışıyor
- [ ] POST 201, aynı saat 409, geçmiş tarih 400, olmayan id 404
- [ ] LC 141 + SQL 1729 accepted
- [ ] Commit + push, ILERLEME.md
- [ ] Yarın (Gün 49): **Hafta 8 sınavı**
