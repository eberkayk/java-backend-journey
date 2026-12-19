# Hafta 10 · Gün 3 (Gün 58) — Repository testi: @DataJpaTest

**Hedef:**
1. Repository'nin **gerçek bir PostgreSQL'de** doğru SQL çalıştırdığını test etmek.
2. Test verisinin veritabanında **kalmadığını** (rollback) görmek.
3. N-N ilişkinin (`barber_services`) gerçekten tabloya yazıldığını kanıtlamak.

Yeni olan 3 şey:
1. **`@DataJpaTest`** — Spring'in sadece **veri katmanını** açar (entity + repository + DB + Flyway)
2. **Test veritabanı + profil** — testler `randevu` yerine `randevu_test`'e gider
3. **`flush()` / `clear()`** — "hafızadan değil, gerçekten veritabanından oku"

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.
- Testleri **yeşil okla** çalıştır.
- Dünkü 2 düzeltme (`ResponseEntity<Void>`, `Integer getId()`) henüz commit'lenmedi → bugünkü commit'e girer.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Dünkü controller testinde şunu yazdın:
```java
@WebMvcTest(AppointmentController.class)
class AppointmentControllerTest {
    @Autowired MockMvc mvc;
    @Mock AppointmentService service;     // @MockitoBean yerine @Mock
    ...
}
```
Testler çalışır mı? Çalışmazsa neden?

**S2.** Service metodu: `create(String name, LocalDateTime t, int barberId)`. Test:
```java
verify(service, never()).create(any(), any(), 1);
```
Bu satırda ne yanlış?

**S3.** (N-N) `Barber`'da:
```java
@ManyToMany
@JoinTable(name = "barber_services",
        joinColumns = @JoinColumn(name = "barber_id"),
        inverseJoinColumns = @JoinColumn(name = "service_id"))
private Set<ServiceItem> services = new HashSet<>();
```
Şunu çalıştırdın:
```java
barber.getServices().add(sakal);
barberRepo.save(barber);
```
Hangi tabloya yeni satır eklenir? Satırda hangi kolonlar var?

**S4.** (Flyway) **Bomboş** yeni bir veritabanı oluşturdun, uygulamayı ona bağlayıp açtın. Migration'ların:
```
V1__init.sql              (barbers, appointments)
V2__add_barber_phone.sql
V3__barber_services.sql   (services, barber_services)
V4__seed_services.sql     INSERT INTO services (name) VALUES ('Saç kesimi'), ('Sakal'), ('Yıkama');
```
Açıldıktan sonra `services` tablosunda kaç satır olur? `barbers` tablosunda?

---

## 1. Ders

### 1.1 Sorun: repository'yi kim test ediyor?

Gün 56'da service testinde şunu yazdın:
```java
when(repo.existsByBarberIdAndStartTime(1, t)).thenReturn(true);
```
Mock'a **cevabı biz söyledik**. Test şunu kanıtladı: "repo `true` derse service doğru davranır."
Ama şunu kanıtlamadı: "repo gerçekten doğru cevabı **verir** mi?"

Repository'nin cevabı **SQL'den** gelir. Spring Data metodun adından SQL üretir. Dün log'da gördüğün gibi:
```
findByBarberIdOrderByStartTime(5)
→ select ... from appointments where barber_id=? order by start_time
```
Bu SQL'i yanlış üretecek bir hata yaparsan service testlerinin **hepsi yeşil kalır**:

| Bozukluk                                                   | Service testi | Controller testi | Gerçekte                     |
|------------------------------------------------------------|---------------|------------------|------------------------------|
| Metot adı `...OrderByStartTimeDesc` oldu                   | yeşil         | yeşil            | randevular **ters** sırada   |
| V1'de `UNIQUE (barber_id, start_time)` unutuldu            | yeşil         | yeşil            | aynı saate **2 randevu**     |
| `@JoinTable` / N-N hiç tabloya yazmıyor                    | yeşil         | yeşil            | berberin hizmetleri **boş**  |

Bunları yakalamak için repository'yi **gerçek veritabanında** çalıştıran test lazım.

### 1.2 `@DataJpaTest`: Spring'in veri yarısını aç

Dün `@WebMvcTest` sadece web katmanını açtı. Bugün tersi:

| Açılır (veri katmanı)                         | Açılmaz                         |
|-----------------------------------------------|---------------------------------|
| entity'ler (`Barber`, `Appointment`, ...)     | controller'lar                  |
| repository'ler                                | service'ler                     |
| veritabanı bağlantısı                         | advice, JSON, `@Valid`          |
| **Flyway** (migration'lar çalışır)            |                                 |

Service yok, mock da yok. Test doğrudan repository'yi çağırır, repository gerçek SQL atar.

### 1.3 Rollback: test bitince her şey geri alınır

Test içinde `barberRepo.save(new Barber("Mehmet"))` dedin → veritabanına gerçekten `INSERT` gider.
Peki 100 test çalışınca 100 tane "Mehmet" mi birikir?

Hayır. `@DataJpaTest` **her testi bir transaction içinde** çalıştırır ve test bitince **rollback** yapar.
Benzetme: Word'de belge açtın, yazdın, test bitince "kaydetmeden kapat". Yazarken her şey gerçekten belgedeydi (SQL'ler çalıştı), ama kapanınca hiçbiri kalmadı.

Sonuç: her test **temiz** bir veritabanıyla başlar, testler birbirini etkilemez.

### 1.4 Hangi veritabanı?

`@DataJpaTest` varsayılan olarak gerçek veritabanını bırakıp **hafızada çalışan** sahte bir veritabanı (H2) kurmaya çalışır. Bizde iki sorun var:
1. Projede H2 yok.
2. Migration'ların PostgreSQL SQL'i (`generated by default as identity`). H2'de test geçse bile PostgreSQL'de bozuk olabilir.

Çözüm: "veritabanımı değiştirme" demek:
```java
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
```

Ama testleri **`randevu`'ya bağlamayız**. Orada Postman'la eklediğin berberler, randevular var:
- "Mehmet'in 3 randevusu var" testi, senin eski verilerin yüzünden 5 bulabilir.
- Geliştirme verini test riskine açmış olursun.

→ Ayrı, boş bir veritabanı: **`randevu_test`**.
Bonus: Flyway bu boş veritabanını **V1'den V4'e sıfırdan** kurar. Yani testler "migration'larım boş bir DB'de çalışıyor mu?" sorusunu da cevaplar. (Gerçek sunucuya ilk kurulumda olacak şey tam olarak bu.)

### 1.5 Profil: testte sadece URL'yi değiştir

Testler `application.properties`'i okur (kullanıcı adı, şifre, `ddl-auto=validate`... hepsi lazım). Sadece **URL** farklı olmalı.

**Profil** = isimli ek ayar dosyası.
- `application.properties` → **her zaman** okunur.
- `application-test.properties` → **sadece "test" profili açıksa** okunur, üstüne yazar. Aynı anahtar varsa bu kazanır.

```properties
# src/test/resources/application-test.properties
spring.datasource.url=jdbc:postgresql://localhost:5432/randevu_test
```
Test sınıfında profili açmak:
```java
@ActiveProfiles("test")
```
Sonuç: test = ana ayarlar + URL `randevu_test`. Uygulamayı normal açınca bu dosya okunmaz (profil kapalı).

### 1.6 İlk test — satır satır

```java
@DataJpaTest                                                                 // (1)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // (2)
@ActiveProfiles("test")                                                      // (3)
class AppointmentRepositoryTest {

    @Autowired AppointmentRepository repo;                                   // (4)
    @Autowired BarberRepository barberRepo;

    LocalDateTime t = LocalDateTime.of(2030, 1, 1, 10, 0);

    @Test
    void exists_sameBarberSameTime_true() {
        Barber b = barberRepo.save(new Barber("Mehmet"));                    // (5)
        repo.save(new Appointment("Ali", t, b));                             // (6)

        assertTrue(repo.existsByBarberIdAndStartTime(b.getId(), t));         // (7)
    }
}
```
1. Veri katmanını aç, her testi rollback'le bitir.
2. H2 kurmaya çalışma, ayarlardaki PostgreSQL'i kullan.
3. `application-test.properties`'i de oku → URL `randevu_test`.
4. **Gerçek** repository (mock değil). Spring kendi kutusundan verir.
5. Önce berber: `appointments.barber_id` `NOT NULL` + `barbers`'a bağlı (FK). Berbersiz randevu kaydedemezsin. `save` sonrası `b.getId()` dolu — id'yi veritabanı verdi.
6. Randevuyu kaydet → gerçek `INSERT`.
7. Asıl test edilen: metot adından üretilen SQL doğru satırı buluyor mu?

### 1.7 Tuzak: hafızadan okumak (`flush` / `clear`)

Hibernate bir transaction içinde gördüğü nesneleri bir **deftere** yazar (bu deftere "1. seviye cache" denir).
`findById(5)` dediğinde önce deftere bakar. Defterde varsa **SQL atmaz**, defterdeki nesneyi verir.

Sorun: test içinde berberi kaydedip hemen `findById` ile okursan, **kendi elindeki nesneyi** geri alırsın. Veritabanına hiç gidilmez. N-N tabloya yazılmamış olsa bile test yeşil çıkabilir.

Çözüm, iki komut:
```java
@Autowired EntityManager em;     // Hibernate'in "defter tutan" nesnesi (jakarta.persistence)

em.flush();   // bekleyen değişiklikleri ŞİMDİ veritabanına yaz
em.clear();   // defteri sil → sonraki findById gerçekten SELECT atar
```
Sıra önemli: önce `flush` (yaz), sonra `clear` (unut). Ters yaparsan yazılmamış değişiklik de silinir.

### 1.8 Kısıt ihlali: hangi exception?

V1'de `UNIQUE (barber_id, start_time)` var. Aynı berbere aynı saatte 2. randevu → PostgreSQL reddeder.
Spring bu hatayı şu exception'a çevirir:
```java
org.springframework.dao.DataIntegrityViolationException
```
Testte: `assertThrows(DataIntegrityViolationException.class, () -> ...)`.

> Ek bilgi: `save()` `INSERT`'i hemen atar, çünkü id'yi veritabanı veriyor (`IDENTITY`) — Hibernate id'yi öğrenmek için beklemez. Bu yüzden hata `save` satırında patlar.

### 1.9 Pom + import'lar

`pom.xml`'e (diğer test bağımlılıklarının yanına):
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa-test</artifactId>
    <scope>test</scope>
</dependency>
```
Ekledikten sonra Maven'ı yenile (sağ üstteki Maven ikonu / "Load Maven Changes").

```java
import jakarta.persistence.EntityManager;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;
```
> İnternette `org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest` görürsen: **eski** Spring Boot (3.x).

### 1.10 Üç test türü — tamamlandı

| Test türü       | Ne açılır                       | Service | DB                 | Gün |
|-----------------|---------------------------------|---------|--------------------|-----|
| Unit (Mockito)  | Spring yok, sadece service      | gerçek  | mock repo          | 56  |
| `@WebMvcTest`   | Spring web katmanı              | mock    | yok                | 57  |
| `@DataJpaTest`  | Spring veri katmanı + Flyway    | yok     | gerçek PostgreSQL  | 58  |

> Gerçek projelerde test DB'si genelde **Testcontainers** ile her test çalışmasında Docker'da sıfırdan açılır. Bilgisayarında Docker yok; aynı fikri elle kurulmuş `randevu_test` ile yapıyoruz.

---

## Görev A — Kurulum + ilk test (birlikte)

**A1.** `randevu_test` veritabanını oluştur (pgAdmin'de Databases → Create, ya da psql'de):
```sql
CREATE DATABASE randevu_test;
```

**A2.** `pom.xml`'e 1.9'daki bağımlılığı ekle, Maven'ı yenile.

**A3.** `src/test/resources/application-test.properties` oluştur (klasör yoksa aç), 1.5'teki tek satırı yaz.

**A4.** `src/test/java/com/eberkayk/randevu_api/AppointmentRepositoryTest.java` oluştur, 1.6'daki sınıfı yaz, çalıştır. Yeşil mi?
Konsolda `Migrating schema` satırlarını bul → chat'e: **kaç migration** uygulandı, isimleri ne?

**A5.** Testi **bir kez daha** çalıştır. (tahmin, chat'e) Migration'lar yine çalışır mı? Konsolda ne yazıyor?

---

## Görev B — Repository'yi test et

Her test **ayrı `@Test`**. İsim: `metot_durum_beklenen`.
Spec ritüeli: her test için önce chat'e yaz → **(1) ne kaydedeceksin, (2) hangi repo metodunu çağıracaksın, (3) hangi assert'ler.** Sonra kodla.

`AppointmentRepositoryTest` içine:

**B1.** `existsByBarberIdAndStartTime` — **başka saat**.
- Mehmet'e 10:00 randevusu kaydet.
- Aynı berber, **11:00** için sor → `false` olmalı.

**B2.** `findByBarberIdOrderByStartTime` — sadece o berber, saate göre sıralı.
- İki berber kaydet: Mehmet, Kemal.
- Mehmet'e bu sırayla kaydet: `"C"` 12:00, `"A"` 10:00, `"B"` 11:00.
- Kemal'e: `"X"` 11:00.
- Mehmet'in id'siyle çağır → **3** randevu, sıra `"A"`, `"B"`, `"C"`.

**B3.** Aynı berber + aynı saat → veritabanı reddetmeli.
- Mehmet'e 10:00 `"Ali"` kaydet.
- Mehmet'e 10:00 `"Veli"` kaydetmeye çalış → `DataIntegrityViolationException` (1.8).

Yeni dosya `BarberRepositoryTest` (aynı 3 annotation) içine:

**B4.** Seed kontrolü: `services` tablosunda **3** satır var mı? (`ServiceItemRepository`'nin hazır bir sayma metodu var — `JpaRepository`'den gelir, adını tahmin et.)

**B5.** N-N gerçekten tabloya yazılıyor mu?
- Berber kaydet.
- Veritabanından `"Sakal"` hizmetini bul. (Nasıl bulacağın **senin tasarım kararın**.)
- Berberin hizmetlerine ekle, kaydet.
- `flush` + `clear` (1.7).
- Berberi id'siyle **yeniden oku** → hizmet sayısı **1**, adı `"Sakal"`.

---

## Görev C — Gözle, boz, izle

Her adımda önce **tahmin** (chat'e), sonra çalıştır/bak. Bozduğun şeyi **geri düzelt**.

**C1.** B1–B5'in hepsi çalıştı. psql/pgAdmin'de `randevu_test`'e bağlan:
```sql
SELECT count(*) FROM barbers;
SELECT count(*) FROM appointments;
```
Tahmin: kaç çıkar? Neden?

**C2.** B5'te `em.clear();` satırını yorum satırı yap, çalıştır.
- Test yeşil mi kırmızı mı?
- Konsolun sonundaki `Hibernate:` satırlarına bak: `barber_services ... join services` içeren bir `select` var mı? `clear` açıkken var mıydı?
- Bu ne demek: test neyi okudu?

**C3.** `AppointmentRepository`'de metot adını IntelliJ'nin **Rename**'i ile (`Shift+F6`) `findByBarberIdOrderByStartTimeDesc` yap (service ve test de otomatik değişir).
- Hangi test kırmızı olur? Mesajda "expected" ve "but was" ne yazar?
- Gün 56'daki service testleri bu hatayı yakalar mıydı? Neden?
Sonra adı geri al.

---

## Görev D — Algoritma + SQL

**D1.** LeetCode **24 — Swap Nodes in Pairs** (Medium).
Önce chat'e: `1 -> 2 -> 3 -> 4` için sonuç ne? `1 -> 2 -> 3` için?
Kural: düğümlerin `val`'ini değiştirmek **yasak**, sadece `next`'leri değiştir.

**D2.** LeetCode SQL **607 — Sales Person** (Easy).
PostgreSQL seç. Önce chat'e: "RED şirketiyle **hiç** satışı olmayan" kişileri bulmak için hangi tabloları birleştirmen gerekiyor?

---

## Kağıda Yaz

```
@DATAJPATEST (repository testi, GERÇEK DB)
@DataJpaTest -> entity + repo + DB + Flyway; her test sonunda ROLLBACK
@AutoConfigureTestDatabase(replace = NONE) -> H2 kurma, PostgreSQL kullan
@ActiveProfiles("test") -> application-test.properties da okunur (URL randevu_test)
Ayrı test DB: eski veri sayıları bozmaz + Flyway V1..Vn sıfırdan denenir
em.flush() = şimdi DB'ye yaz, em.clear() = defteri sil -> sonra findById gerçek SELECT
UNIQUE ihlali -> DataIntegrityViolationException
Mock'lu test "repo X derse" der; repo testi "repo gerçekten X der mi" der
```

---

## Gün Sonu

- [ ] A1–A5, B1–B5, C1–C3 bitti, tüm testler yeşil, metot adı geri alındı
- [ ] D1, D2 Accepted
- [ ] Commit + push (dünkü `ResponseEntity<Void>` + `Integer getId()` düzeltmeleri de dahil)
- [ ] ILERLEME.md Gün 58
