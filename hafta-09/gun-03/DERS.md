# Hafta 9 · Gün 3 (Gün 52) — İlişkiler: bir berberin çok randevusu (1-N)

**Hedef:**
1. Dükkânda artık birden çok berber var. Her randevu **bir berbere** ait olsun.
2. İki ticket: **RND-3** (berber ekle / listele) ve **RND-4** (randevu berbere bağlı). Önce sen planlarsın, sonra karşılaştırırız.

Yeni olan 3 şey:
1. **Foreign key** — bir tablonun başka tablodaki satırı göstermesi (ve veritabanının buna kilit koyması)
2. **`@ManyToOne` + `@JoinColumn`** — Java'da bunu nesneyle yazmak
3. **İki sütunlu unique** — "aynı berber + aynı saat" yasak, "farklı berber + aynı saat" serbest

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** (tahmin sorusu — bilmemen normal) `ddl-auto=update` şunları yapar: tablo yoksa oluşturur, entity'de **yeni alan** varsa sütun **ekler**, var olan sütunun kuralını değiştirmez.
`appointments` tablosunda **3 satır** var. Entity'ye şunu ekleyip uygulamayı başlatıyorsun:
```java
@Column(nullable = false)
private String phone;
```
Hibernate `alter table appointments add column phone varchar(255) not null` dener.
(a) Var olan 3 satırın `phone` değeri ne olurdu? (b) PostgreSQL bu komutu kabul eder mi? (c) Uygulama açılır mı?

**S2.** Tabloda id=1 olan randevu var. Controller şöyle:
```java
@DeleteMapping("/appointments/{id}")
ResponseEntity<Void> deleteAppointment(@PathVariable int id) {
    return ResponseEntity.noContent().build();
}
```
`DELETE /appointments/1` → status ne? Satır silinir mi?

**S3.** Liste `1 -> 1 -> 0`. Her turdan sonra `n` kaç? Döngü bitince `n` kaç?
```java
int n = 0;
ListNode cur = head;
while (cur != null) {
    n = n * 2 + cur.val;
    cur = cur.next;
}
```

**S4.** (SQL) Hatırlatma: `COUNT(sütun)` o sütunda NULL olanları **saymaz**, `COUNT(*)` satırı sayar.
```sql
-- barbers:      (id=1,'Mehmet'), (id=2,'Kaan')
-- appointments: (id=1, barber_id=1), (id=2, barber_id=1)
SELECT b.name, COUNT(a.id)
FROM barbers b
LEFT JOIN appointments a ON a.barber_id = b.id
GROUP BY b.name;
```
(a) Kaç satır döner, her satırda sayı kaç? (b) `COUNT(a.id)` yerine `COUNT(*)` yazsaydık Kaan'ın sayısı kaç olurdu?

---

## 1. Ders

### 1.1 Sorun: randevu hangi berberin?

Dükkân büyüdü: Mehmet ve Kaan. Ali 22 Aralık 10:00'a randevu alıyor — **kimden**?

**Akla gelen ilk çözüm:** `appointments` tablosuna `barber_name` metin sütunu eklemek.

| id  | customer_name | start_time       | barber_name |
| --- | ------------- | ---------------- | ----------- |
| 1   | Ali           | 2026-12-22 10:00 | Mehmet      |
| 2   | Bora          | 2026-12-22 11:00 | mehmet      |
| 3   | Cem           | 2026-12-22 12:00 | Mehmt       |

Üç satır, üç farklı "Mehmet". Sorunlar:
- Yazım hatası → veritabanı için bunlar **üç ayrı kişi**.
- Mehmet soyadını eklemek isterse → yüzlerce randevu satırını tek tek güncelle.
- Berberin telefonunu da tutmak istersen → her randevu satırına telefon mu kopyalanacak?

**Doğru çözüm:** Berberler **kendi tablolarında**, her berber **bir kere** yazılır. Randevu, berberin sadece **id'sini** tutar.

```
barbers                    appointments
+----+--------+            +----+---------------+------------------+-----------+
| id  | name |     | id  | customer_name | start_time | barber_id |
+----+--------+            +----+---------------+------------------+-----------+
| 1   | Mehmet | <--------- | 1   | Ali  | 2026-12-22 10:00 | 1   |
| 2   | Kaan   | <--------- | 2   | Bora | 2026-12-22 10:00 | 2   |
+----+--------+            +----+---------------+------------------+-----------+
```

Mehmet'in adı değişirse → `barbers`'ta **tek satır** değişir. Bütün randevular otomatik olarak yeni adı görür,
çünkü onlar ismi değil **id'yi** tutuyor. İsmi görmek için zaten bildiğin şey: `JOIN barbers b ON a.barber_id = b.id`.

Bu ilişkinin adı **bire-çok (1-N)**: **bir** berberin **çok** randevusu var; her randevunun **bir** berberi var.

### 1.2 Foreign key — `barber_id` için kilit

Dün öğrendiğin fikir: veritabanının kendisi kural koysun (kasadaki kilit).

Soru: biri `barber_id = 99` olan bir randevu yazarsa? Öyle bir berber yok. Randevu **sahipsiz** kalır.

**Foreign key (yabancı anahtar)** tam bunu engeller: "`appointments.barber_id` içindeki her değer, `barbers.id`'de **gerçekten var olmak** zorunda."
Olmayan bir berberi gösteren satırı PostgreSQL reddeder — psql'den, başka uygulamadan, nereden gelirse gelsin. Görev C'de kendin deneyeceksin.

### 1.3 Java'da: id değil, **nesne** tutarsın

Veritabanında randevu `barber_id` (sayı) tutar. Java'da ise `Appointment` doğrudan **`Barber` nesnesini** tutar:

```java
@ManyToOne
@JoinColumn(name = "barber_id", nullable = false)
private Barber barber;
```

| Yazdığın                             | Anlamı                                                                      |
| ------------------------------------ | --------------------------------------------------------------------------- |
| `private Barber barber;`             | randevunun berberi — sayı değil, nesnenin kendisi                           |
| `@ManyToOne`                         | **çok** randevu (bu sınıf) → **bir** berbere (alanın tipi). Soldan sağa oku |
| `@JoinColumn(name = "barber_id")`    | tabloda bu ilişki `barber_id` sütununda durur                               |
| `@JoinColumn(..., nullable = false)` | berbersiz randevu olamaz → `barber_id NOT NULL`                             |

Hibernate senin yerine çeviri yapar:
- **Kaydederken:** `barber` nesnesinin id'sini alıp `barber_id` sütununa yazar.
- **Okurken:** `barber_id = 1`'i görür, `barbers`'tan 1 numaralı satırı da okur, `Barber` nesnesini kurar, `appointment.getBarber()`'a koyar.
- **Tabloyu kurarken:** foreign key'i de kendisi ekler (Görev B'de konsolda göreceksin).

Bugün ilişkiyi **sadece** `Appointment` tarafına yazıyoruz. `Barber` sınıfı randevulardan habersiz: içinde sadece `id` ve `name` var.

JSON'da berber, randevunun **içinde nesne olarak** görünür:
```json
{"id":1, "customerName":"Ali", "startTime":"2026-12-22T10:00:00", "barber":{"id":1, "name":"Mehmet"}}
```
(Alanların sırası sende farklı çıkabilir, önemli değil.)

### 1.4 "Aynı saat" kuralı değişiyor

Dün: `startTime` → `unique = true`. Yani 10:00'da **tüm dükkânda** tek randevu.
Bugün yanlış: Mehmet de Kaan da 10:00'da müşteri alabilir. Yasak olan: **aynı berber + aynı saat**.

Yani tek sütun değil, **iki sütunun birlikte** tekrar etmemesi lazım. Bu kural bir alana değil, **tabloya** yazılır:

```java
@Table(name = "appointments",
       uniqueConstraints = @UniqueConstraint(columnNames = {"barber_id", "start_time"}))
```
- `columnNames` içine **tablodaki** sütun adlarını yazarsın (`barber_id`, `start_time`), Java alan adlarını değil.
- `startTime`'daki `unique = true` **kalkar** (`nullable = false` kalır).

| barber_id | start_time       | Sonuç                                 |
| --------- | ---------------- | ------------------------------------- |
| 1         | 2026-12-22 10:00 | kabul                                 |
| 2         | 2026-12-22 10:00 | kabul (başka berber)                  |
| 1         | 2026-12-22 10:00 | **red** (aynı berber + aynı saat var) |

**Service kontrolü de değişmeli.** `existsByStartTime` artık yanlış soruyu soruyor. Spring Data, metod adında ilişkinin **içine** de girebilir:

```java
boolean existsByBarberIdAndStartTime(Integer barberId, LocalDateTime startTime);
```
Spring bunu şöyle okur: `Barber` → randevunun `barber` alanı, `Id` → onun `id`'si, `And StartTime` → ve `startTime`'ı.
Ürettiği SQL: `... where barber_id = ? and start_time = ?`

### Kağıda Yaz

```
1-N: bir berberin çok randevusu; randevu tablosu berberin id'sini tutar (barber_id)
Foreign key: barber_id'deki değer barbers.id'de olmak ZORUNDA, yoksa DB reddeder
Java'da id değil nesne: @ManyToOne @JoinColumn(name="barber_id", nullable=false) Barber barber
@ManyToOne = "çok (bu sınıf) → bir (alanın tipi)"
İki sütun birlikte unique → @Table(uniqueConstraints=@UniqueConstraint(columnNames={...}))
Derived query ilişkinin içine girer: existsByBarberIdAndStartTime → barber.id + startTime
```

---

## 2. Görev A — İki ticket + senin planın

> **RND-3 · Berber ekleme ve listeleme**
> - `POST /barbers` body `{ "name": "Mehmet" }` → **201**, `Location: /barbers/{id}`, body'de oluşan berber (id + name)
> - `name` boş ya da yok → **400**, mevcut hata formatıyla: `{"status":400,"message":"name must not be blank"}`
> - `GET /barbers` → **200**, tüm berberler (liste)

> **RND-4 · Randevu bir berbere ait**
> - `POST /appointments` body'sine `barberId` eklenir: `{ "customerName": "Ali", "startTime": "2026-12-22T10:00:00", "barberId": 1 }`
> - `barberId` yok → **400** (`barberId must not be null`)
> - O id'de berber yok → **404**: `{"status":404,"message":"Barber not found: 9"}`
> - **Aynı berber + aynı saat** dolu → **409** (mevcut mesaj)
> - **Farklı berber + aynı saat** → **201**
> - Randevu cevabında (POST ve GET) berber görünür: `"barber": {"id":1,"name":"Mehmet"}`
> - Veritabanı da korusun: olmayan berbere randevu yazılamasın, aynı berber + aynı saat iki kere yazılamasın.

6 katmanın: **entity → DTO+validation → repository → service+exception → advice → controller**

Chat'e yaz (**aşağıdaki "Plan karşılaştırma"ya bakmadan**). Sadece **değişen ve yeni** dosyaları yaz:
- **A1 (RND-3):** Hangi yeni dosyalar? Her biri için: içinde ne var (alan / metod), bir satır.
- **A2 (RND-4):** Var olan hangi dosyalar değişir? Her biri için: ne eklenir / ne değişir, bir satır.
- **A3:** "Berber yok" durumunu kim fark eder? O sınıf berberi bulmak için neye ihtiyaç duyar?
- **A4:** Yeni exception ve handler gerekiyor mu? Neden?

---

## 3. Plan karşılaştırma (A'yı yazdıktan sonra)

**RND-3 — yeni dosyalar**

| Dosya                 | İçinde                                                                                                                                                    |
| --------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Barber`              | `@Entity @Table(name="barbers")`: `Integer id` (IDENTITY), `@Column(nullable=false) String name`, `protected` boş ctor, `Barber(String name)`, getter'lar |
| `CreateBarberRequest` | record: `@NotBlank String name`                                                                                                                           |
| `BarberRepository`    | `extends JpaRepository<Barber, Integer>` — içi boş                                                                                                        |
| `BarberService`       | `findAll()`, `create(String name)` → `repo.save(new Barber(name))`                                                                                        |
| `BarberController`    | `GET /barbers`, `POST /barbers` (`@Valid`, 201 + Location)                                                                                                |

**RND-4 — değişen dosyalar**

| Dosya                            | Değişiklik                                                                                                                                                                                        |
| -------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Appointment`                    | + `@ManyToOne @JoinColumn(name="barber_id", nullable=false) Barber barber`; ctor'a `Barber barber`; `getBarber()`; `@Table`'a iki sütunlu unique; `startTime`'dan `unique = true` kalkar          |
| `CreateAppointmentRequest`       | + `@NotNull Integer barberId`                                                                                                                                                                     |
| `AppointmentRepository`          | `existsByStartTime` → `existsByBarberIdAndStartTime(Integer barberId, LocalDateTime startTime)`                                                                                                   |
| `AppointmentService`             | ctor'a **ikinci repository**: `BarberRepository`. `create(..., int barberId)`: berberi bul, yoksa `BarberNotFoundException`; çakışma kontrolü yeni metodla; `new Appointment(name, time, barber)` |
| `BarberNotFoundException` (yeni) | mesaj: `"Barber not found: " + id`                                                                                                                                                                |
| `GlobalExceptionHandler`         | `BarberNotFoundException` → 404 (yeni metod **ya da** var olan 404 metoduna eklemek)                                                                                                              |
| `AppointmentController`          | `service.create(...)`'e `req.barberId()` geçer                                                                                                                                                    |

Notlar:
- **Validation handler'ı değişmez:** `@NotBlank name` ve `@NotNull barberId` hataları zaten `MethodArgumentNotValidException` → 400 handler'ına düşüyor.
- **Berber neden service'te bulunuyor?** `Appointment`'ın ctor'u `Barber` **nesnesi** istiyor, elinde ise sadece `barberId` (sayı) var. Nesneyi veritabanından getirmek service'in işi → service'in `BarberRepository`'ye ihtiyacı var. Spring ikisini de ctor'dan verir.
- **Sıra:** önce berberi bul (yoksa 404), sonra çakışma kontrolü (409), sonra kaydet.
- `BarberService` yazmadan controller'ı doğrudan repository'ye bağlamak da çalışır; ama tarifimiz controller → service → repository.

---

## 4. Görev B — Kodu yaz, tabloyu yeniden kur

**B1.** Planına göre kodu yaz. Uygulamayı **tabloyu silmeden** başlat.
Konsolda `ERROR` / `contains null values` içeren satırı bul, yapıştır. ___
Uygulama açıldı mı (`Started RandevuApiApplication`)? ___
Neden bu hata? (S1'i hatırla: tabloda eski randevular var.) ___

**B2.** Uygulamayı **durdur**. Eski tabloyu sil (berbersiz eski randevular gider, sorun değil):
```
psql -U postgres -d randevu -c "DROP TABLE appointments"
```
Uygulamayı başlat. Konsoldaki `Hibernate: create table` ve `alter table` satırlarını yapıştır. ___
- `barber_id` sütunu hangi satırda, `not null` mı? ___
- Foreign key'i ekleyen satır hangisi? ___
- Unique kısıtı hangi sütunlara eklendi? ___

---

## 5. Görev C — Kanıtla

Postman, **sırayla**:

- **C1:** `POST /barbers` `{ "name": "Mehmet" }`, sonra `{ "name": "Kaan" }` → status'lar ve id'ler ___
- **C2:** `POST /barbers` `{ "name": "" }` → status ___ , body ___
- **C3:** `GET /barbers` → body ___
- **C4:** `POST /appointments` `{ "customerName": "Ali", "startTime": "2026-12-22T10:00:00", "barberId": 1 }` → status ___ , body'de berber nasıl görünüyor? ___
- **C5:** Aynı saat, **Kaan**: `{ "customerName": "Bora", "startTime": "2026-12-22T10:00:00", "barberId": 2 }` → status ___
- **C6:** Aynı saat, **Mehmet**: `{ "customerName": "Cem", "startTime": "2026-12-22T10:00:00", "barberId": 1 }` → status ___
- **C7:** `{ "customerName": "Cem", "startTime": "2026-12-22T11:00:00", "barberId": 9 }` → status ___ , body ___
- **C8:** `{ "customerName": "Cem", "startTime": "2026-12-22T11:00:00" }` (barberId yok) → status ___ , body ___
- **C9:** Arka kapı — olmayan berbere psql ile yaz:
  ```
  psql -U postgres -d randevu -c "INSERT INTO appointments (customer_name, start_time, barber_id) VALUES ('X', '2026-12-23 10:00', 99)"
  ```
  Ne yazdı? ___
- **C10:** `GET /appointments` → konsola düşen `Hibernate:` satırlarını yapıştır. Kaç SQL çalıştı? ___
  (tahmin sorusu — bilmemen normal: tabloda 2 randevu, 2 farklı berber. Sayıyı tahmin etmeden önce satırlara bak.
  Bu sayı yarının konusu.)

---

## 6. Görev D — LeetCode

- **D1:** LeetCode 160 — Intersection of Two Linked Lists
  (İki liste bir noktada **aynı düğümde** birleşiyor; o düğümü döndür. Değer değil **düğümün kendisi** — `==` ile karşılaştır.)
- **D2:** LeetCode SQL 182 — Duplicate Emails

---

## ✅ Gün Sonu

- [ ] RND-3 + RND-4 planı yazıldı, karşılaştırıldı
- [ ] B1: eski tabloyla `barber_id` eklenemediğini gördün; B2: tablo yeniden kuruldu, foreign key + iki sütunlu unique var
- [ ] `POST/GET /barbers` çalışıyor (201 / 400 / 200)
- [ ] Randevu berbere bağlı: 201 / 409 aynı berber / 201 farklı berber / 404 olmayan berber / 400 barberId yok
- [ ] C9: veritabanı olmayan berberi reddediyor
- [ ] LC 160 + SQL 182 accepted
- [ ] Commit + push, ILERLEME.md
- [ ] Yarın (Gün 53): C10'daki SQL sayısı — **N+1 problemi**, lazy / eager
