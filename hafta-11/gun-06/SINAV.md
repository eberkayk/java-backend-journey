# Hafta 11 Sınavı — Gün 67 (Docker · Compose · Logging · Testcontainers · CI · Deploy)

Başlangıç saati:
Bitiş saati:

Kapalı kitap: not, eski kod, internet, AI yok. **Tek istisna: en alttaki Syntax Kartı.** Ona istediğin kadar bak.
Komut, annotation ve ayar adı ezberi sorulmuyor. Puanlanan şey: ne olur, neden olur, neyi değiştirirsin.
Hiçbir şeyi çalıştırma. Sadece `Cevap:` satırlarını doldur. Cevaplar kısa olabilir.

---

## Bölüm A — Kavram (1–2 cümle) · 20 puan

**A1. (4p)** Her cümle hangisini anlatıyor: **image**, **container**, **volume**, **Dockerfile**?
```
(a) İçine ne konacağını satır satır yazan metin dosyası.
(b) O dosyadan üretilen, kendisi çalışmayan paket.
(c) O paketin çalışan hali. Silinip yeniden açılabilir.
(d) Çalışan şey silinse bile veritabanı dosyalarının kaldığı yer.
```
Cevap:a) Dockerfile b) image c) container d) volume

**A2. (3p)** Dockerfile'da şu iki satır var:
```dockerfile
RUN sh ./mvnw package -DskipTests
ENTRYPOINT ["java", "-jar", "app.jar"]
```
Container'ı 5 kez durdurup başlattın, image'ı yeniden üretmedin. Bu 5 başlatmada hangi satır çalışır, hangisi çalışmaz?
Cevap: ilk satır çalışır, ikinci satır çalışmaz

**A3. (3p)** Dockerfile'ında iki tane `FROM` var: ilkinde JDK, ikincisinde sadece JRE. İkinci bölüm ilkinden tek bir dosya alıyor. O dosya ne, ve bunu yapmanın faydası ne?
Cevap: bilmiyorum

**A4. (4p)** `BarberRepositoryTest` eskiden bilgisayarındaki `randevu_test` veritabanına bağlanıyordu, şimdi Testcontainers kullanıyor.
(a) Test başlarken ve bitince ne oluyor?
(b) Bu değişiklik olmasaydı test GitHub'ın makinesinde neden patlardı?
Cevap: a) test başlarken test veritabanı oluşturuluyor, bitince siliniyor b) test veritabanı oluşturulmasaydı github testleri çalıştıracağı bir veritabanı bulamazdı

**A5. (3p)** Projende iki ayrı `JWT_SECRET` değeri var: biri `ci.yml` dosyasında açıkça yazıyor, biri Render'ın ayarlarında duruyor. İlkinin herkese açık repoda durması neden sorun değil, ikincisininki neden sorun olurdu?
Cevap: çünkü ilki sadece benim bilgisayarımda çalıştığında işe yarar. ikincisi direkt sunucuya izinsiz erişime neden olur.

**A6. (3p)** `compose.yaml`'da şu satırları sildin:
```yaml
    depends_on:
      db:
        condition: service_healthy
```
Uygulama bazen açılıyor, bazen açılırken kapanıyor. Neden?
Cevap: bu satırlar önce database'in sağlıklı bir şekilde açılmasını bekleyip uygulamayı ondan sonra açmaya yarıyor. silinirse database açılmadan uygulama açılmaya çalışabilir bu da hata verir.

---

## Bölüm B — Tahmin (ÇALIŞTIRMADAN) · 40 puan

**B1. (5p)** `compose.yaml`'da `db` servisinin portunu değiştirdin:
```yaml
    ports:
      - "6000:5432"
```
Her yere hangi **host:port** yazılır?
```
(a) Uygulamayı IntelliJ'den çalıştırıyorsun, bu veritabanına bağlanacak.
(b) Uygulama compose'daki `app` container'ında çalışıyor, aynı veritabanına bağlanacak.
```
(c) (b)'de `localhost` yazsaydın ne olurdu, neden?
Cevap:
a) 5432
b) 6000
c) container içindeki db'e bağlanmaya çalışırdı olmadığı için patlardı

**B2. (8p)** Compose ile uygulama ve veritabanı açık. `POST /barbers` ile "Can" eklendi. Her şık **ayrı** senaryo, hep bu durumdan başla.
```
a) docker compose down       sonra  docker compose up -d
   Can duruyor mu? Flyway kaç migration çalıştırır?
b) docker compose down -v    sonra  docker compose up -d
   Can duruyor mu? Flyway kaç migration çalıştırır?     (projede V1–V5 var)
c) Java kodunda bir metodu değiştirdin  →  docker compose up -d
   Hangi kod çalışır, eski mi yeni mi?
d) Java kodunda bir metodu değiştirdin  →  docker compose up -d --build
   Hangi kod çalışır? Can duruyor mu?
```
Cevap:
a) can durur. 0 migration çalışır
b) can durmaz. 5 migration çalışır
c) eski
d) yeni kod. can durur

**B3. (8p)** Her şık **ayrı** senaryo. Güvenlik kuralı: `GET /barbers` herkese açık, `/error` adresi de herkese açık.
```
a) Uygulama çalışıyor, sadece veritabanı container'ı durduruldu. GET /barbers.
   Bir status kodu gelir mi? Gelirse kaç?
b) Uygulama container'ı durduruldu, veritabanı çalışıyor. GET /barbers.
   Bir status kodu gelir mi? Gelirse kaç?
c) Ayar satırı:  spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/randevu}
   Uygulamayı bir container'da DB_URL vermeden başlattın. Hangi adrese bağlanmaya çalışır, sonuç ne olur?
d) Aynı ayar satırı. DB_URL verildi, uygulama açıldı. Bir saat sonra o veritabanı çöktü.
   Uygulama localhost:5432'ye geçer mi? Neden?
```
Cevap:
a) gelmez
b) gelmez
c) localhost'a bağlanmaya çalışır ve patlar
d) geçmez çünkü o yedek db değil. sadece açılışta hangi db'e bağlanacağı belirlenir

**B4. (7p)** `AppointmentService.create` metodunun içi (kısaltılmış):
```java
log.debug("Create appointment: barberId={}", barberId);                  // 1
if (repo.existsByBarberIdAndStartTime(barberId, startTime)) {
    log.warn("Time slot is already taken: barberId={}", barberId);       // 2
    throw new AppointmentConflictException(startTime);
}
Appointment appointment = repo.save(...);
log.info("Appointment created: barberId={}", barberId);                  // 3
return appointment;
```
Hangi satırlar log'a yazılır? (1, 2, 3 veya "hiçbiri")
```
a) seviye DEBUG,  saat dolu
b) seviye INFO,   saat boş
c) seviye WARN,   saat boş
d) seviye WARN,   saat dolu
```
(e) Biri `AuthController`'a `log.info("Login: {} {}", username, password);` eklemiş. Neden yanlış?
Cevap:
a) 1, 2
b) 3
c) 3
d) 2
e) henüz giriş yapmadığı için username ve password yok

**B5. (6p)** CI her push'ta bütün testleri çalıştırıyor. Render'daki ayar: **After CI Checks Pass**. Her şık **ayrı** push.
```
a) SecurityConfig'te DELETE /appointments/* kuralını hasAnyRole("USER", "ADMIN") yaptın.
   Bir test USER ile silmeyi deneyip 403 bekliyor.
   CI yeşil mi kırmızı mı?   Canlıdaki adreste hangi sürüm çalışır?
b) Arkadaşının bilgisayarında PostgreSQL kurulu değil. JDK 25 ve çalışan Docker var, JWT_SECRET tanımlı.
   Testler onda geçer mi?
c) Aynı arkadaş Docker'ı kapattı.  Mockito ile yazılmış AppointmentServiceTest geçer mi?
   Testcontainers kullanan BarberRepositoryTest geçer mi?
```
Cevap:
a) kırmızı, eski sürüm çalışır
b) geçer
c) ikisi de geçmez

**B6. (6p)** Canlı veritabanında (Neon) V1–V5 zaten çalışmış. CI'daki testler ise her seferinde **boş** bir veritabanıyla başlıyor. Her şık **ayrı** push.
```
a) V6__add_note.sql eklendi. CI yeşil. Canlı veritabanındaki tabloyu kim, ne zaman değiştirir?
b) V5__users.sql'deki admin hash'i değiştirildi. Yeni dosya yok.
   CI yeşil mi kırmızı mı?   Yeni sürüm canlıda açılır mı?   İkisi için de neden?
```
Cevap:
a) bilmiyorum
b) yeşil, açılmaz. boş veritabanında migrationlar çalışır ve o yüzden yeşil olur. fakat canlıda migrationlar zaten çalışmış olduğu için değiştirilemez bu yüzden açılmaz

---

## Bölüm C — Yazma · 40 puan

**C1. (12p)** `orders` tablosu:
```
id | customer_id | status    | amount
---+-------------+-----------+-------
 1 |           1 | PAID      |    150
 2 |           1 | PAID      |    200
 3 |           1 | CANCELLED |    300
 4 |           2 | PAID      |    120
 5 |           2 | PAID      |     80
 6 |           3 | PAID      |    500
 7 |           4 | PAID      |     90
 8 |           4 | CANCELLED |     60
```
(a) (2p) Bu sorgu hangi `customer_id`'leri döner?
```sql
SELECT customer_id FROM orders
WHERE status = 'PAID'
GROUP BY customer_id
HAVING COUNT(*) = 2;
```
(b) (2p) Aynı sorgudan `WHERE` satırını silersek hangileri döner?
(c) (4p) Yaz: tutarı 100'den **büyük** en az 2 siparişi olan müşteriler. (Beklenen: 1)
(d) (4p) Yaz: **toplamda tek siparişi** olan ve o siparişi `PAID` olan müşteriler. (Beklenen: sadece 3. Müşteri 4'ün iki siparişi var, gelmemeli.)
Cevap:
a) 1, 2
b) 2, 4
c)
```sql
SELECT customer_id
FROM orders
WHERE amount > 100
GROUP BY customer_id
HAVING COUNT(*) >= 2;

```
d)
```sql
SELECT customer_id
FROM orders
WHERE status = 'PAID'
GROUP BY customer_id
HAVING COUNT(*) = 2

```

**C2. (14p)** Ticket.

**RND-13 — Randevu başka berbere taşınabilsin**
```
PUT /appointments/{id}/barber/{barberId}
    → 200 + güncellenmiş randevu. Saat değişmez, sadece berber değişir.
    → randevu yok 404
    → berber yok 404
    → yeni berberin o saati dolu 409
    → sadece ADMIN
    → başarılı olunca log'a bir INFO satırı
```
Constructor değişmiyor: `repo` ve `barberRepo` zaten var. Exception'lar hazır, advice onları 404 ve 409'a çeviriyor.
Randevu zaten o berberdeyse ayrıca kontrol gerekmez.
`AppointmentService`'teki metodun tamamını yaz: `public Appointment changeBarber(int appointmentId, int barberId)`

Önce koşulları kendine listele, sonra yaz.
Cevap:
```java
public Appointment changeBarber(int appointmentId, int barberId) {
    if(repo.findById(appointmentId).isEmpty()) {
        throw new AppointmentNotFoundException(appointmentId);
    }
    if(barberRepo.findById(barberId).isEmpty()) {
        throw new BarberNotFoundException(barberId);
    }
    if(repo.existsByTime(repo.findById(appointmentId).get().time)) {
        throw new TimeSlotOccupiedExcepiton;
    }
    repo.save(repo.existsByTime(repo.findById(appointmentId).get().time), barberId);
    log.info("Appointment changed: barberId={}", barberId);
}
```

**C3. (6p)** Aynı ticket, güvenlik ve controller. `SecurityConfig`'in bugünkü kuralları (ilgili kısım):
```java
.requestMatchers(HttpMethod.GET, "/appointments/**").permitAll()
.requestMatchers(HttpMethod.POST, "/appointments").hasAnyRole("USER", "ADMIN")
.requestMatchers(HttpMethod.DELETE, "/appointments/*").hasAnyRole("ADMIN")
.requestMatchers("/barbers/**").hasRole("ADMIN")
.anyRequest().authenticated()
```
(a) (2p) Hiç yeni kural yazmazsan, `ali` (USER) geçerli token ile bu PUT'u atınca hangi status gelir? Randevu ve berber var, saat boş.
(b) (2p) Ekleyeceğin kural satırı ve yeri.
(c) (2p) Controller metodu.
Cevap:
a) 200
b) en üste .requestMatchers(HttpMethod.PUT, "/appointments/*/barber/*").hasAnyRole("ADMIN")
c)
```java

```

**C4. (8p)** Ağaçtaki **yaprak sayısını** dönen metot. Yaprak: iki çocuğu da `null` olan düğüm. Boş ağaçta sonuç 0.
```
      5
     / \
    4   8
   /   / \
  11  13  4        → 3   (11, 13, 4)
```
(a) (2p) `countLeaves(8)` kaç döner? `countLeaves(4)` (soldaki 4) kaç döner?
(b) (6p) Metodu yaz.
Cevap:
a)
b)
```java
int countLeaves(TreeNode root) {
    int count = 0;
    if(root == null) {
        return count;
    }
    
    if(root.left == null && root.right == null) {
        count++;
        return count;
    }
    
    int left = countLeaves(root.left);
    int right = countLeaves(root.right);
    
    count = count + left + right;
    return count;
}
```

---

## Syntax Kartı (serbest)

**Docker**
```
docker compose up -d            container'ları aç
docker compose up -d --build    önce image'ı üret, sonra aç
docker compose down             container'ları sil
docker compose down -v          container'ları ve volume'ları sil
"DIŞ:İÇ"                        ports satırının yazılışı
```

**Log**
```java
log.info("Metin: alan={}, alan2={}", deger, deger2);
```

**SQL**
```sql
SELECT ... FROM ... WHERE ... GROUP BY ... HAVING ... ;
kolon IN (SELECT ...)      COUNT(*)      MIN(kolon)      MAX(kolon)
```

**Repository, entity, exception (projende olanlar)**
```java
Optional<X> x = repo.findById(id);      x.isEmpty()      x.get()      repo.save(nesne)
repo.existsByBarberIdAndStartTime(barberId, startTime)      // boolean
appointment.getStartTime()      appointment.setBarber(barber)      // setBarber eklendi say
new AppointmentNotFoundException(id)      new BarberNotFoundException(id)
new AppointmentConflictException(startTime)
```

**Security ve controller**
```java
.requestMatchers(HttpMethod.PUT, "/yol/*/alt/*").hasRole("ROL")

@PutMapping("/yol/{a}/alt/{b}")
X metot(@PathVariable int a, @PathVariable int b) { ... }      // 200 + gövde
```

**Ağaç**
```java
class TreeNode { int val; TreeNode left; TreeNode right; }
```

---

## Değerlendirme

| Bölüm      | Puan           |
| ---------- | -------------- |
| A          | 13 / 20        |
| B          | 29.5 / 40      |
| C          | 26 / 40        |
| **Toplam** | **68.5 / 100** |

- A: A1 4 · A2 0 (tersi: RUN image üretilirken, ENTRYPOINT her başlatmada çalışır) · A3 0 (jar; son image'da JDK, Maven ve kaynak kod kalmaz, küçük olur) · A4 4 · A5 2 (ci.yml'deki değer sahte, sadece testlerde kullanılıyor) · A6 3
- B: B1 2 (a: localhost:6000, b: db:5432) · B2 8 · B3 6 (a: uygulama ayakta olduğu için 500 gelir) · B4 4.5 (c: hiçbiri, INFO < WARN; e: şifre log'a yazılmaz) · B5 5 (c: Mockito testi Docker'sız geçer) · B6 4 (a: Flyway, yeni sürüm canlıda açılırken)
- C: C1 8 (d: WHERE status CANCELLED satırları saymadan önce atar; ayrıca COUNT = 1 olmalı) · C2 8 (iki 404 ve log doğru; saat kontrolünde berber yok, setBarber yok, save'e randevu verilmemiş, return yok) · C3 4 (c boş) · C4 6 (a boş: 2 ve 1; metot tam doğru)
