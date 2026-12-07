# Hafta 9 · Gün 1 (Gün 50) — Randevu API veritabanına bağlanıyor: Spring Data JPA

**Hedef:** Randevular artık map'te değil, **PostgreSQL**'de dursun.
Uygulamayı kapatıp açınca randevular **kaybolmasın**.

Yeni olan 3 şey:
1. **JPA / Hibernate** — Java nesnesi ↔ tablo satırı çevirisini senin yerine yapan araç
2. **`@Entity`** — "bu sınıf bir tabloya karşılık gelir" etiketi
3. **`JpaRepository`** — findAll / findById / save'i **hiç kod yazmadan** veren interface

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.
- Bugünden itibaren yeni işler **ticket** olarak gelir: önce **sen** planlarsın, sonra karşılaştırırız.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Ne olur?
```java
Optional<String> o = Optional.empty();
System.out.println(o.orElseThrow());
```

**S2.** Controller şöyle. `GET /books` isteği gelince ne olur, düzeltmek için **hangi kelime** değişir?
```java
@Controller
public class BookController {
    @GetMapping("/books")
    List<Book> all() { return service.findAll(); }
}
```

**S3.** `reverse` doğru çalışan bir linked list ters çevirme metodu. Liste `1 -> 2 -> 3`, `head` = 1 düğümü.
```java
ListNode newHead = reverse(head);
System.out.println(head.val + " " + newHead.val + " " + (head.next == null));
```

**S4.** (SQL)
```sql
CREATE TABLE t (id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name TEXT);
INSERT INTO t (name) VALUES ('Ali'), ('Bora');
DELETE FROM t WHERE id = 2;
INSERT INTO t (name) VALUES ('Cem');
SELECT * FROM t;
```
Kaç satır, `Cem`'in id'si kaç? ___

---

## 1. Ders

### 1.1 Sorun

Şu an randevular `InMemoryAppointmentRepository` içindeki **map**'te.
Map, programın hafızasında (RAM) yaşar. Uygulamayı durdurunca hafıza silinir → **bütün randevular gider**.

Gerçek bir berber, dükkanı kapatıp açınca defterinin boşalmasını istemez.
Çözüm: veriyi **diskte** tutan bir yere yazmak → veritabanı. Sende zaten PostgreSQL kurulu.

### 1.2 Bunu daha önce elle yaptın (Gün 36, JDBC)

expense-tracker'ı PostgreSQL'e bağlarken her iş için şunları **kendin** yazdın:
1. SQL'i metin olarak yaz: `"SELECT id, amount, ... FROM expenses"`
2. Çalıştır, `ResultSet` gelsin
3. Her satır için `rs.getInt("id")`, `rs.getString(...)` ile **tek tek** alanları çek
4. Bunlardan `new Expense(...)` oluştur

Her tablo, her sorgu için aynı angarya. Ve hep aynı iş: **satır → nesne**, **nesne → satır**.

### 1.3 ORM = tercüman

Java nesnelerle konuşur, PostgreSQL tablolarla. İkisi farklı dil.
Arada bir **tercüman** olsa: sen "şu nesneyi kaydet" dersin, o `INSERT INTO ...` yazar.
Sen "5 numarayı getir" dersin, o `SELECT ... WHERE id = 5` yazar ve sonucu **nesneye çevirip** verir.

Bu tercümanın adı **ORM** (Object-Relational Mapping = nesne ↔ tablo eşleme).

Üç isim duyacaksın, karışmasın:

| İsim                | Ne                                                                                    |
| ------------------- | ------------------------------------------------------------------------------------- |
| **JPA**             | Kurallar kitabı. "Tercüman şu etiketleri tanımalı" diyen standart. (`@Entity`, `@Id`) |
| **Hibernate**       | O kuralları uygulayan asıl tercüman. SQL'i **o** yazar.                               |
| **Spring Data JPA** | Hibernate'in üstüne Spring'in kolaylığı: repository metodlarını **sen yazmazsın**.    |

Mülakatta "JPA ile Hibernate farkı?" sorulur. Cevap: JPA **standart** (interface gibi), Hibernate **implementasyon**.

### 1.4 Entity: sınıf ↔ tablo

Tercümana hangi sınıfın hangi tabloya denk geldiğini etiketle söylersin:

```java
@Entity                          // bu sınıf bir tablo
@Table(name = "appointments")    // tablonun adı
public class Appointment {
    @Id                                                 // birincil anahtar (PRIMARY KEY)
    @GeneratedValue(strategy = GenerationType.IDENTITY) // id'yi veritabanı versin (S4'teki IDENTITY)
    private Integer id;
    private String customerName;                        // → customer_name sütunu
    private LocalDateTime startTime;                    // → start_time sütunu
    ...
}
```

Alan adı `customerName` → sütun adı `customer_name`. Bu çeviriyi de Hibernate kendisi yapar.

**Neden record değil, class?**
Hibernate veritabanından satır okurken şunu yapar:
1. **Boş** bir `Appointment` oluşturur (parametresiz constructor ile)
2. Sonra alanları **tek tek** doldurur

Record'da parametresiz constructor yok ve alanlar `final` — sonradan doldurulamaz. O yüzden entity = **class**.
Kurallar:
- parametresiz constructor olmalı (dışarıdan kullanılmasın diye `protected` yaparız)
- JSON'a dönüşebilmesi için **getter**'lar olmalı (`getId()`, ...)

**Neden `int` değil de `Integer`?**
Yeni randevu kaydedilmeden önce henüz id'si **yok**. `Integer` bunu `null` ile söyleyebilir; `int` söyleyemez (0 olur).

### 1.5 JpaRepository: hazır metodlar

```java
public interface AppointmentRepository extends JpaRepository<Appointment, Integer> {
}
```
`<Appointment, Integer>` = "Appointment entity'si, id'sinin tipi Integer".

Bu kadar. **İmplementasyon sınıfı yazmıyorsun.** Spring uygulama açılırken bu interface'i görür ve
arkada kendisi bir sınıf üretip bean yapar. Bedava gelen metodlardan bazıları:

| Metod            | Ne yapar                                                   |
| ---------------- | ---------------------------------------------------------- |
| `findAll()`      | `SELECT * FROM appointments` → `List<Appointment>`         |
| `findById(id)`   | `SELECT ... WHERE id = ?` → `Optional<Appointment>`        |
| `save(entity)`   | id'si yoksa `INSERT`, varsa `UPDATE`; kaydedileni döndürür |
| `deleteById(id)` | `DELETE ... WHERE id = ?`                                  |
| `count()`        | `SELECT COUNT(*) ...`                                      |

**Metod adından sorgu:** Hazırda olmayan bir sorgu lazımsa interface'e sadece **imzasını** yazarsın:
```java
boolean existsByStartTime(LocalDateTime startTime);
```
Spring adı parçalar: `exists` + `By` + `StartTime` → "startTime'ı bu olan satır var mı?" → SQL'i kendisi yazar.
Alan adını **doğru** yazmak zorundasın: `existsByStartTme` yazarsan uygulama **açılmaz**.

### 1.6 Şifre GitHub'a gitmez

Spring'in veritabanına bağlanması için adres + kullanıcı + **şifre** lazım. Bunlar `application.properties`'e yazılır.
Ama bu dosya GitHub'a gidiyor ve repo **herkese açık**. Şifreyi oraya düz yazarsan herkes görür.

Çözüm: dosyaya şifrenin kendisini değil, **bir değişkenin adını** yaz:
```properties
spring.datasource.password=${DB_PASSWORD}
```
`${DB_PASSWORD}` = "bunu ortam değişkeninden (environment variable) al". Değeri sadece **senin bilgisayarında**, IntelliJ'in çalıştırma ayarında durur.

### Kağıda Yaz

```
ORM = nesne <-> tablo tercümanı. JPA = standart (kurallar), Hibernate = uygulayan (SQL'i o yazar)
@Entity class (record olmaz: Hibernate boş nesne oluşturup alanları sonradan doldurur)
@Id + @GeneratedValue(IDENTITY) → id'yi veritabanı verir, tipi Integer (kaydedilmeden önce null)
interface X extends JpaRepository<Entity, IdTipi> → findAll/findById/save/deleteById bedava
existsByStartTime → metod adından sorgu, alan adı birebir doğru olmalı
Şifre properties'e değil: ${DB_PASSWORD} → ortam değişkeni
```

---

## 2. Görev A — Ticket + senin planın

> **RND-1 · Randevular kalıcı olsun**
> Uygulama yeniden başlatıldığında randevular kaybolmamalı. Veriler PostgreSQL'de, `randevu` adlı veritabanında tutulmalı.
> API'nin dışarıdan görünen davranışı **değişmemeli**: aynı endpoint'ler, aynı status kodları (201 / 400 / 404 / 409).
> Veritabanı şifresi repoya girmemeli.

6 katmanın: **record → DTO+validation → repo interface+InMemory → service+exception → advice → controller**

Chat'e yaz (bölümü okuduktan sonra, **aşağıdaki "Plan karşılaştırma"ya bakmadan**):
- **A1:** Hangi dosyalar **değişir**, ne değişir? (her biri için bir satır)
- **A2:** Hangi dosyalar **hiç değişmez**?
- **A3:** Hangi dosya **silinir**?
- **A4:** Kod dışında ne yapmak gerekir? (veritabanı, ayarlar...)

---

## 3. Plan karşılaştırma (A'yı yazdıktan sonra)

| Dosya                                     | Durum                                                                       |
| ----------------------------------------- | --------------------------------------------------------------------------- |
| `pom.xml`                                 | 2 bağımlılık eklenir                                                        |
| `application.properties`                  | veritabanı adresi, kullanıcı, `${DB_PASSWORD}`, 2 Hibernate ayarı           |
| `Appointment`                             | record → `@Entity` class                                                    |
| `AppointmentRepository`                   | kendi metodların gider, `extends JpaRepository` + `existsByStartTime` kalır |
| `InMemoryAppointmentRepository`           | **silinir**                                                                 |
| `AppointmentService`                      | `create` içinde **tek satır**: `repo.create(...)` → `repo.save(...)`        |
| `AppointmentController`                   | **tek ifade**: `appointment.id()` → `appointment.getId()`                   |
| DTO, exception'lar, advice, ErrorResponse | **değişmez**                                                                |

Hafta 8'de "sadece repository değişecek" demiştim. Neredeyse doğru: record → class geçişi yüzünden service ve controller'da **birer küçük** değişiklik var.
Mantık (dolu saat → 409, yok → 404) hiç değişmiyor.

---

## 4. Görev B — Kurulum

**B1. Veritabanını oluştur** (terminal):
```
psql -U postgres -c "CREATE DATABASE randevu"
```
→ `CREATE DATABASE` görmelisin.

**B2. `pom.xml`** — `<dependencies>` içine, validation'ın altına:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
```
- 1.si: JPA + Hibernate + Spring Data. 2.si: PostgreSQL **sürücüsü** (Gün 36'da JDBC'de de kullandın).
- `runtime` = "derlerken lazım değil, sadece çalışırken". Kodunda sürücüye hiç dokunmuyorsun.
- Ekledikten sonra IntelliJ'de sağ üstte çıkan Maven yenileme (🔄) butonuna bas.

**B3. `application.properties`** — mevcut satırın altına:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/randevu
spring.datasource.username=postgres
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

| Satır             | Anlamı                                                                                            |
| ----------------- | ------------------------------------------------------------------------------------------------- |
| `url`             | hangi makine (`localhost`), hangi port (`5432`), hangi veritabanı (`randevu`)                     |
| `ddl-auto=update` | tablo yoksa entity'ye bakıp **Hibernate oluştursun**. (Bu haftanın sonunda yerine Flyway gelecek) |
| `show-sql=true`   | Hibernate'in yazdığı her SQL'i konsola bassın — tercümanı izleyeceğiz                             |

**B4. Şifreyi IntelliJ'e ver:** Run → Edit Configurations → `RandevuApiApplication` → Environment variables →
`DB_PASSWORD=senin_postgres_sifren` → OK.

(Henüz çalıştırma — kod değişmeden açılmaz.)

---

## 5. Görev C — Kod

### Sınıf: `Appointment` (record değil artık)
- Etiketler: `@Entity`, `@Table(name = "appointments")`
- Alanlar (hepsi `private`):
  - `Integer id` → `@Id` + `@GeneratedValue(strategy = GenerationType.IDENTITY)`
  - `String customerName`
  - `LocalDateTime startTime`
- Constructor'lar:
  - `protected Appointment()` — boş, Hibernate için
  - `public Appointment(String customerName, LocalDateTime startTime)` — **id almaz**, id'yi veritabanı verecek
- Getter'lar: `getId()`, `getCustomerName()`, `getStartTime()`. **Setter yok.**
- Import'lar `jakarta.persistence.*` paketinden.

### Interface: `AppointmentRepository`
- `extends JpaRepository<Appointment, Integer>`
- İçinde sadece: `boolean existsByStartTime(LocalDateTime startTime);`
- `findAll`, `findById`, `create` imzalarını **sil** (ilk ikisi JpaRepository'den geliyor, `create` yerine `save` var)

### `InMemoryAppointmentRepository` → **dosyayı sil**

### `AppointmentService` — sadece `create`'in son satırı
- `repo.create(customerName, startTime)` yerine: yeni bir `Appointment` oluşturup `repo.save(...)`'e ver, sonucunu döndür.

### `AppointmentController` — sadece `postAppointment`
- `appointment.id()` → `appointment.getId()`

- **C1:** Service'teki `findById(int id)` metoduna dokundun mu? Repo'nun `findById`'ı artık `Integer` istiyor, `int` veriyorsun — neden derleniyor? ___

---

## 6. Görev D — Çalıştır + kanıtla

Uygulamayı çalıştır. Konsolda `Hibernate: create table appointments (...)` satırını bul.
- **D1:** Hibernate tabloyu hangi sütunlarla oluşturdu? (konsoldaki satırı yapıştır) ___

Postman, **sırayla**:
- **D2:** `POST /appointments` `{ "customerName": "Ali", "startTime": "2026-12-20T14:00:00" }` → status ___ , body ___
- **D3:** Aynı isteği tekrar → status ___
- **D4:** D2'den sonra konsola düşen `insert` satırını yapıştır. `id` sütunu INSERT'te var mı? Neden? ___
- **D5:** Uygulamayı **durdur**, tekrar **başlat**. `GET /appointments` → ne döndü? ___ (Hafta 8'de ne dönerdi?)
- **D6:** Terminal: `psql -U postgres -d randevu -c "SELECT * FROM appointments"` → kaç satır? ___
- **D7:** `GET /appointments/99` → status ___ (404 hâlâ çalışıyor mu?)

---

## 7. Görev E — LeetCode

- **E1:** LeetCode 234 — Palindrome Linked List
  (ipucu: LC 876 ortayı bulma + LC 206 ters çevirme — ikisini de yazdın)
- **E2:** LeetCode SQL 1068 — Product Sales Analysis I (`JOIN`)

---

## ✅ Gün Sonu

- [ ] RND-1 planı yazıldı, karşılaştırıldı
- [ ] `randevu` veritabanı var, uygulama açılınca tablo oluştu
- [ ] Yeniden başlatınca randevular duruyor; 201 / 409 / 404 aynı
- [ ] Şifre `application.properties`'te **düz yazılı değil**
- [ ] LC 234 + SQL 1068 accepted
- [ ] Commit + push, ILERLEME.md
- [ ] Yarın (Gün 51): `@Column` kısıtları (NOT NULL), ilk yeni özellik ticket'ı
