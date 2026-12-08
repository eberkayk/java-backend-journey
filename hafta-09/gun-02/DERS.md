# Hafta 9 · Gün 2 (Gün 51) — Veritabanı kuralları (@Column) + ilk yeni özellik: randevu iptali

**Hedef:**
1. Veritabanı da kural koysun: isimsiz ya da aynı saate ikinci randevu **tabloya hiç giremesin**.
2. İlk yeni özellik ticket'ı: **randevu iptali** (`DELETE`). Önce sen planlarsın, sonra karşılaştırırız.

Yeni olan 2 şey:
1. **`@Column(nullable = false, unique = true)`** — sütuna kural koyan etiket
2. **`ddl-auto=update`'in sınırı** — var olan tabloyu neden değiştirmediğini kendi gözünle göreceksin

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Tablo boş. Ne yazdırır?
```java
Appointment a = new Appointment("Ali", LocalDateTime.of(2026, 12, 20, 14, 0));
System.out.println(a.getId());
Appointment saved = repo.save(a);
System.out.println(saved.getId());
```
(Hatırlatma: `id` alanı `Integer`, `@GeneratedValue(IDENTITY)` → id'yi veritabanı verir.)

**S2.** Entity'de alanın adı `startTime`. Repository'ye şunu yazdın — uygulama açılır mı?
```java
boolean existsByStartTme(LocalDateTime startTime);
```

**S3.** Liste `1 -> 2 -> 3 -> 4 -> 5`. Döngü bitince `slow.val` kaç?
```java
ListNode slow = head, fast = head;
while (fast != null && fast.next != null) {
    slow = slow.next;
    fast = fast.next.next;
}
```

**S4.** (SQL) Kaç satır döner, `Bora`'nın satırında `amount` ne yazar?
```sql
-- customers: (1,'Ali'), (2,'Bora')
-- orders:    (customer_id=1, amount=50)
SELECT c.name, o.amount
FROM customers c
LEFT JOIN orders o ON c.id = o.customer_id;
```

---

## 1. Ders

### 1.1 Sorun: kapıda görevli var, kasada kilit yok

DTO'da `@NotBlank customerName` var. Postman'den isimsiz randevu gelirse → 400. Güzel.

Ama bu kontrol **sadece API'den gelen** isteğe bakıyor. Veritabanına başka yollardan da yazılabilir:
- sen terminalden `psql` ile `INSERT` yazarsın,
- yarın başka bir uygulama (ör. bir admin paneli) aynı tabloya yazar,
- 3 ay sonra birisi yeni bir endpoint ekler ve `@Valid` yazmayı unutur.

Bu üçünde de DTO'daki görevli **hiç devrede değil**. Tablo şu an her şeyi kabul ediyor.

Benzetme: Dükkanın kapısında görevli var (DTO validation). Ama arka kapı da var ve orada kimse yok.
Çözüm: **kasanın kendisine** kilit takmak → veritabanı kısıtı (constraint). Kim, nereden gelirse gelsin, kural bozulursa PostgreSQL reddeder.

Bunu Görev A'da kendi tablonda **göreceksin**.

### 1.2 `@Column` — sütuna kural koymak

```java
@Column(nullable = false)
private String customerName;            // → customer_name ... NOT NULL

@Column(nullable = false, unique = true)
private LocalDateTime startTime;        // → start_time ... NOT NULL + UNIQUE
```

| Yazdığın           | Tabloda olan                             | Anlamı                        |
| ------------------ | ---------------------------------------- | ----------------------------- |
| `nullable = false` | sütun `NOT NULL`                         | bu sütun boş (null) olamaz    |
| `unique = true`    | sütuna `UNIQUE` kısıtı                   | aynı değer iki satırda olamaz |
| (hiçbir şey)       | `NULL` serbest, tekrar serbest (şu anki) | ne gelirse kabul              |

`unique = true` → aynı saate ikinci randevu **veritabanı seviyesinde** imkânsız.

**"Service zaten `existsByStartTime` ile kontrol ediyor, bu neden?"**
Aynı milisaniyede iki kişi aynı saate istek atsın:
1. İstek A: `existsByStartTime` → false
2. İstek B: `existsByStartTime` → false (A daha kaydetmedi)
3. A kaydeder, B kaydeder → **aynı saatte iki randevu**

Service kontrolü güzel bir 409 mesajı verir; `UNIQUE` ise bu nadir durumda **son savunma**dır. İkisi birlikte durur.

### 1.3 `ddl-auto=update`'in sınırı

Dün `ddl-auto=update` yazdın: "tablo yoksa Hibernate oluştursun".
Kelimeye dikkat: **yoksa**. `update` şunu yapar:
- tablo yoksa → oluşturur
- entity'de yeni bir alan varsa → sütunu ekler
- **var olan bir sütunun kuralı değiştiyse → hiçbir şey yapmaz**

Neden? Tabloda veri var. Hibernate "şu sütunu NOT NULL yap" derse ve içeride null bir satır varsa, değişiklik patlar; veriyi riske atmamak için hiç dokunmaz.

Senin `appointments` tablon dün oluştu. Bugün `@Column` eklesen bile tablo **değişmeyecek**. Görev B'de bunu gözünle göreceksin.

Şimdilik çözüm: tabloyu silip Hibernate'e baştan oluşturtmak (içindeki test randevuları gider, sorun değil).
Gerçek projede veri silinemez → bu yüzden haftanın sonunda **Flyway** geliyor: tablo değişikliklerini sırayla, kontrollü uygulayan araç.

### Kağıda Yaz

```
DTO validation = kapıdaki görevli: sadece API'den geleni kontrol eder
DB kısıtı = kasadaki kilit: psql, başka uygulama, unutulmuş @Valid — hepsini durdurur
@Column(nullable = false) → NOT NULL     @Column(unique = true) → UNIQUE
Service kontrolü = güzel 409 mesajı, UNIQUE = aynı anda gelen 2 istekte son savunma
ddl-auto=update: tablo/sütun EKLER, var olan sütunu DEĞİŞTİRMEZ (veri riski) → Flyway
```

---

## 2. Görev A — Arka kapıyı gör

Uygulama **kapalıyken** de olur, açıkken de. Terminal:

```
psql -U postgres -d randevu -c "INSERT INTO appointments (customer_name, start_time) VALUES (NULL, NULL)"
```

- **A1:** Ne yazdı? Kabul etti mi? ___
- **A2:** Şimdi `GET /appointments` (uygulama açık olsun) → bu satır nasıl görünüyor? ___
- **A3:** DTO'daki `@NotBlank` / `@NotNull` neden bu satırı durduramadı? (bir cümle) ___

---

## 3. Görev B — Kilidi tak

**B1.** `Appointment`'ta iki alana `@Column` ekle:
- `customerName` → `nullable = false`
- `startTime` → `nullable = false`, `unique = true`

**B2.** Uygulamayı yeniden başlat. Konsolda `create table` ya da `alter table` satırı **var mı**? ___
Terminal:
```
psql -U postgres -d randevu -c "\d appointments"
```
`Nullable` sütununda `customer_name` ve `start_time` için ne yazıyor? ___ (1.3'ü hatırla)

**B3.** Uygulamayı **durdur**. Tabloyu sil:
```
psql -U postgres -d randevu -c "DROP TABLE appointments"
```
Uygulamayı başlat. Konsoldaki `create table` satırını ve hemen altındaki `alter table` satırlarını yapıştır. ___
- Hangi sütunlarda `not null` var? `unique` hangi sütuna eklendi? ___

**B4.** A1'deki `INSERT`'ü **aynen** tekrar çalıştır → ne yazdı? ___

**B5.** Aynı saate iki satırı **psql ile** yazmayı dene (önce 1., sonra 2.):
```
psql -U postgres -d randevu -c "INSERT INTO appointments (customer_name, start_time) VALUES ('Ali', '2026-12-22 10:00')"
psql -U postgres -d randevu -c "INSERT INTO appointments (customer_name, start_time) VALUES ('Bora', '2026-12-22 10:00')"
```
İkincisi ne yazdı? ___

**B6.** Postman: `POST /appointments` `{ "customerName": "Cem", "startTime": "2026-12-22T10:00:00" }` → status ___
(Tabloya kim yazdı fark etmez: service `existsByStartTime` ile psql'in yazdığı satırı da görür.)

---

## 4. Görev C — Ticket RND-2 + senin planın

> **RND-2 · Randevu iptali**
> Müşteri randevusunu iptal edebilmeli.
> - `DELETE /appointments/{id}`
> - Randevu varsa silinir → **204 No Content**, body **yok**.
> - Randevu yoksa → **404**, mevcut hata formatıyla: `{"status":404,"message":"Appointment not found: 7"}`
> - İptal edilen saat boşalır: aynı saate yeniden `POST` → **201**.

6 katmanın: **entity → DTO+validation → repository → service+exception → advice → controller**

Chat'e yaz (**aşağıdaki "Plan karşılaştırma"ya bakmadan**). Sadece **değişen** yerleri yaz:
- **C1:** Hangi dosyalara ne eklenir? Her biri için: hangi metod, ne yapar (bir satır).
- **C2:** "Randevu yok" durumunu kim fark eder, nasıl 404'e dönüşür?
- **C3:** Yeni bir exception sınıfı ya da yeni bir handler gerekiyor mu? Neden?

---

## 5. Plan karşılaştırma (C'yi yazdıktan sonra)

| Dosya                               | Durum                                                                                    |
| ----------------------------------- | ---------------------------------------------------------------------------------------- |
| `AppointmentService`                | yeni `delete(int id)`: yoksa `AppointmentNotFoundException`, varsa `repo.deleteById(id)` |
| `AppointmentController`             | yeni `@DeleteMapping("/appointments/{id}")` → `service.delete(id)` → 204                 |
| `AppointmentRepository`             | **değişmez** — `existsById`, `deleteById` JpaRepository'den bedava                       |
| exception, `GlobalExceptionHandler` | **değişmez** — `AppointmentNotFoundException` → 404 zaten var                            |
| DTO, entity                         | **değişmez** — DELETE'in body'si yok                                                     |

Notlar:
- "Var mı?" kontrolü için iki yol da doğru: `repo.existsById(id)` **ya da** zaten yazdığın `findById(id)` metodunu çağırmak (o zaten 404 fırlatıyor).
- 204 = "işlem tamam, sana gönderecek bir şeyim yok". Body olmadığı için dönüş tipi `ResponseEntity<Void>`,
  oluşturma: `ResponseEntity.noContent().build()`.

---

## 6. Görev D — Kod + kanıtla

Planına göre yaz. Sonra Postman, **sırayla** (B6'dan sonra tabloda Ali'nin 22 Aralık 10:00 randevusu var):

- **D1:** `GET /appointments` → Ali'nin `id`'si kaç? ___
- **D2:** `DELETE /appointments/{Ali'nin id'si}` → status ___ , body var mı? ___
- **D3:** D2'den sonra konsola düşen `Hibernate:` satırlarını yapıştır. Kaç SQL çalıştı? ___
- **D4:** Aynı `DELETE`'i tekrar → status ___ , body ___
- **D5:** `POST /appointments` `{ "customerName": "Cem", "startTime": "2026-12-22T10:00:00" }` → status ___ (B6'da ne dönmüştü?)
- **D6:** `DELETE /appointments/abc` → status ___ (tahmin sorusu — bilmemen normal; `{id}` int bekliyor, `abc` int değil)

---

## 7. Görev E — LeetCode

- **E1:** LeetCode 1290 — Convert Binary Number in a Linked List to Integer
  (liste `1 -> 0 -> 1` = ikilik `101` = onluk 5)
- **E2:** LeetCode SQL 1683 — Invalid Tweets (PostgreSQL'de metin uzunluğu: `LENGTH(...)`) → **100. SQL sorun** 🎯

---

## ✅ Gün Sonu

- [ ] A: psql ile NULL satırı girebildiğini gördün
- [ ] B: `@Column` eklendi, `update`'in var olan tabloyu değiştirmediğini gördün, tablo yeniden oluştu
- [ ] B4/B5: veritabanı NULL'u ve aynı saati reddediyor
- [ ] RND-2 planı yazıldı, karşılaştırıldı
- [ ] `DELETE` → 204 / 404, iptal edilen saat yeniden alınabiliyor
- [ ] LC 1290 + SQL 1683 accepted
- [ ] Commit + push, ILERLEME.md
- [ ] Yarın (Gün 52): ilişkiler — `Barber` entity'si, bir berberin çok randevusu (1-N)
