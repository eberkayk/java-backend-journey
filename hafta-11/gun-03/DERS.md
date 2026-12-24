# Hafta 11 · Gün 3 (Gün 64) — Logging + Testcontainers

**Bugünün hedefi:**
1. Uygulamanın ne yaptığını log'a yazdırmak.
2. Repository testini, Docker'ın o an açtığı boş bir Postgres'te çalıştırmak.
3. Bir ağaç problemi, bir SQL.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Yeni test yazmak **yok**. Var olan bir testin sadece veritabanını değiştireceğiz.
- Takılırsan "1 ipucu ver" de.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** `orders(id, customer_id, amount)` tablosu var. İstenen: tutarı 100'den büyük siparişlerden **en az 3 tane** vermiş müşteriler.
```sql
SELECT customer_id
FROM orders
WHERE ____
GROUP BY customer_id
HAVING ____;
```
İki boşluğa ne gelir?

**S2.** `compose.yaml`'da `app` servisinin adresi şu:
```yaml
DB_URL: jdbc:postgresql://db:5432/randevu
```
`db` yerine `localhost` yazsaydık uygulama neden bağlanamazdı?

**S3.** Java kodunu değiştirdin ve `docker compose up -d` yazdın. Uygulama hâlâ eski kodla çalışıyor. Komutta ne eksik?

---

## 1. Logging

### 1.1 Neden var?

Uygulama sunucuda çalışırken IntelliJ ve debugger yok. Bir müşteri "dün randevu alamadım" dediğinde elindeki tek bilgi, uygulamanın o sırada yazdığı satırlardır. Bu satırlara **log** denir.

### 1.2 Neden `System.out.println` değil?

Log satırında saat, seviye ve sınıf adı kendiliğinden yazılır. Ayrıca hangi seviyelerin yazılacağını kodu değiştirmeden ayarlarsın.

### 1.3 Kullanımı

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

private static final Logger log = LoggerFactory.getLogger(BarberService.class);

log.info("Barber created: id={}, name={}", id, name);
```

- `getLogger(...)` içine **bulunduğun sınıf** yazılır. Log satırında o ad görünür.
- `{}` yerine sıradaki değer gelir.
- Kütüphane eklemiyoruz, Spring Boot ile hazır geliyor.

### 1.4 Seviyeler

| Seviye  | Ne zaman                                                 | Örnek                       |
| ------- | -------------------------------------------------------- | --------------------------- |
| `ERROR` | Bir şey bozuldu, bakılması lazım                         | Veritabanına bağlanılamadı  |
| `WARN`  | Uygulama çalışıyor ama dikkat çeken bir durum var        | Dolu saate randevu isteği   |
| `INFO`  | Normal, önemli bir olay                                  | Randevu oluşturuldu         |
| `DEBUG` | Geliştirirken lazım olan ayrıntı                         | Metoda gelen değerler       |

Varsayılan ayar `INFO`: `INFO`, `WARN`, `ERROR` yazılır, `DEBUG` yazılmaz. Değiştirmek için `application.properties`:
```properties
logging.level.com.eberkayk.randevu_api=DEBUG
```

### 1.5 Log'a yazılmayacaklar

Şifre, JWT token, kart numarası gibi bilgiler. Log dosyasını birçok kişi okuyabilir.

---

## 2. Testcontainers

### 2.1 Hangi sorunu çözüyor?

`BarberRepositoryTest` şu an senin bilgisayarındaki `randevu_test` veritabanına bağlanıyor. Projeyi indiren birinde veya GitHub'ın sunucusunda o veritabanı yok, test orada patlar.

Testcontainers, test başlarken Docker'da boş bir Postgres açar, test bitince siler. Gereken tek şey Docker.

### 2.2 `pom.xml`'e eklenecekler

Sürüm yazılmıyor, Spring Boot belirliyor.
```xml
<dependency>
	<groupId>org.springframework.boot</groupId>
	<artifactId>spring-boot-testcontainers</artifactId>
	<scope>test</scope>
</dependency>
<dependency>
	<groupId>org.testcontainers</groupId>
	<artifactId>testcontainers-junit-jupiter</artifactId>
	<scope>test</scope>
</dependency>
<dependency>
	<groupId>org.testcontainers</groupId>
	<artifactId>testcontainers-postgresql</artifactId>
	<scope>test</scope>
</dependency>
```

### 2.3 Test sınıfına eklenecekler

```java
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers          // sınıfın üstüne
```
```java
@Container
@ServiceConnection
static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");
```

| Parça                | Ne yapar                                                                |
| -------------------- | ----------------------------------------------------------------------- |
| `@Testcontainers`    | `@Container` alanlarını testten önce aç, sonra kapat                    |
| `@Container`         | Açılacak container bu                                                   |
| `@ServiceConnection` | Adresi, kullanıcıyı ve şifreyi Spring'e ver (properties'teki yerine)    |
| `static`             | Sınıftaki bütün testler için tek container                              |

Veritabanı boş açıldığı için Flyway V1–V5'i baştan çalıştırır.

---

## Görevler (chat'te sırayla)

- **A.** `AppointmentService`'e log: randevu oluşunca `INFO`, saat doluysa `WARN`.
- **B.** `DEBUG` satırı ekle, görünmediğini gör, ayarla görünür yap.
- **C.** `BarberRepositoryTest`'i Testcontainers'a geçir.

---

## Görev D — Algoritma + SQL

**D1.** LeetCode **100 — Same Tree** (Easy). İki ağaç verilir; hem şekilleri hem değerleri aynıysa `true`.
Önce chat'e: (a) iki düğüm de `null` ise ne dönersin? (b) sadece biri `null` ise? (c) ikisi de dolu ve değerleri eşitse, `true` demeden önce neye daha bakman gerekir?

**D2.** LeetCode SQL **1070 — Product Sales Analysis III** (Medium, PostgreSQL). Her ürünün **ilk satıldığı yıldaki** bütün satışları.
Önce chat'e: (a) her ürünün ilk yılını hangi sorgu verir? (b) bir ürünün ilk yılında 2 satışı varsa sonuçta kaç satır olur?

---

## Kağıda Yaz

```
LOGGING + TESTCONTAINERS
log = uygulamanın çalışırken yazdığı kayıt (saat + seviye + sınıf adı)
ERROR bozuldu | WARN dikkat | INFO önemli olay | DEBUG ayrıntı
Varsayılan INFO -> DEBUG yazılmaz | logging.level.<paket>=DEBUG ile açılır
log.info("id={}", id) -> {} yerine değer gelir
Şifre ve token log'a YAZILMAZ
Testcontainers = test başlarken boş Postgres açar, bitince siler -> sadece Docker lazım
@ServiceConnection = container'ın adresini Spring'e verir
WHERE = satırı eler (gruplamadan önce) | HAVING = grubu eler (COUNT burada)
```

---

## Gün Sonu

- [x] S1–S3 ve A–C bitti
- [x] D1, D2 Accepted
- [x] Commit + push
- [x] ILERLEME.md Gün 64
