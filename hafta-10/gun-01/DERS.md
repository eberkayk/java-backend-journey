# Hafta 10 · Gün 1 (Gün 56) — Service testi: JUnit 5 + Mockito

**Hedef:**
1. `AppointmentService`'i **veritabanı olmadan** test edebilmek.
2. Mockito ile sahte (mock) repository kurmak: "şunu sorarsa şunu dön".
3. "Service gerçekten kaydetti mi / silmedi mi?" sorusunu test etmek (`verify`).

Yeni olan 3 şey:
1. **Mock** — gerçek repository'nin yerine geçen sahte nesne
2. **`when(...).thenReturn(...)`** — mock'a ne döneceğini söylemek
3. **`verify(...)`** — "bu metot çağrıldı mı / hiç çağrılmadı mı?" kontrolü

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Entity:
```java
@Entity
public class Book {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String title;
    public Book(String title) { this.title = title; }
    public Integer getId() { return id; }
}
```
```java
Book b = new Book("Dune");
System.out.println(b.getId());   // (a)
Book saved = repo.save(b);
System.out.println(saved.getId()); // (b) tabloda başka kitap yok
```
(a) ve (b) ne yazar?

**S2.** `AppointmentService.create` içinden şu kontrolü sildin:
```java
if (repo.existsByBarberIdAndStartTime(barberId, startTime)) {
    throw new AppointmentConflictException(startTime);
}
```
Tabloda `UNIQUE (barber_id, start_time)` hâlâ var. Aynı berber + aynı saat için ikinci `POST /appointments` hangi status kodunu alır? Neden 409 değil?

**S3.** `Appointment` entity'sinde `price` diye bir alan yok.
`GET /appointments?sort=price` → hangi status kodu?

**S4.** 6 randevu, 3 farklı berber, ilişki EAGER. İki sorgu:
```java
@Query("select a from Appointment a join a.barber")        // (a)
@Query("select a from Appointment a join fetch a.barber")  // (b)
```
`GET /appointments` için (a) kaç SQL, (b) kaç SQL çalıştırır?

---

## 1. Ders

### 1.1 Sorun: service'i test etmek için veritabanı mı lazım?

Gün 40'ta `TodoRepositoryTest` yazmıştın. Orada test ettiğin sınıf (`InMemoryTodoRepository`) kimseye bağlı değildi: `new` yaptın, metodu çağırdın, sonuca baktın.

Şimdi `AppointmentService`'e bak:
```java
public AppointmentService(AppointmentRepository repo, BarberRepository barberRepo)
```
Service iki repository istiyor. Repository'ler de **PostgreSQL** istiyor.
Yani `create`'i test etmek için şunlar gerekir:
1. PostgreSQL açık olsun,
2. `randevu` veritabanı olsun, içinde berber olsun,
3. Her testten sonra eklenen randevular silinsin (yoksa ikinci çalıştırmada 409 alırsın).

Ama sen aslında **service'in kararlarını** test etmek istiyorsun:
- Berber yoksa → `BarberNotFoundException` atıyor mu?
- Saat doluysa → `AppointmentConflictException` atıyor mu? **Kaydetmeden** mi atıyor?
- Her şey yolundaysa → `save` çağrılıyor mu?

Bu kararların hiçbiri veritabanının **nasıl** çalıştığıyla ilgili değil. Service sadece repo'ya soru soruyor ("berber var mı?", "saat dolu mu?") ve cevaba göre karar veriyor.

### 1.2 Fikir: dublör (mock)

Filmde tehlikeli sahnede gerçek oyuncu yerine **dublör** oynar. Kamera (yani service) farkı anlamaz, sahne çekilir.

Testte de gerçek repository yerine **sahte bir repository** veririz. Buna **mock** denir.
Mock'un iki özelliği var:
1. **Ne söylersen onu cevaplar.** "Biri `findById(9)` derse boş Optional dön" dersin, öyle yapar. Veritabanına hiç gitmez.
2. **Kendisine ne sorulduğunu not alır.** Test sonunda "sana `save` dendi mi?" diye sorabilirsin.

Bu işi yapan kütüphane: **Mockito**. Projende zaten var (Spring Boot'un test bağımlılıklarıyla geliyor), pom'a bir şey eklemen gerekmiyor.

### 1.3 JUnit hatırlatma (Gün 40)

```java
@Test
void adi() {
    // Arrange: hazırlık
    // Act: test edilen metodu çağır
    // Assert: sonucu kontrol et
    assertEquals(beklenen, gercek);                       // önce BEKLENEN
    assertThrows(XException.class, () -> metot());        // exception atmalı
}
```

### 1.4 İlk Mockito testi — satır satır

```java
@ExtendWith(MockitoExtension.class)               // (1)
class AppointmentServiceTest {

    @Mock AppointmentRepository repo;             // (2)
    @Mock BarberRepository barberRepo;            // (2)
    @InjectMocks AppointmentService service;      // (3)

    @Test
    void findById_missing_throws() {
        when(repo.findById(99)).thenReturn(Optional.empty());     // (4) Arrange

        AppointmentNotFoundException ex = assertThrows(            // (5) Act + Assert
                AppointmentNotFoundException.class,
                () -> service.findById(99));

        assertEquals("Appointment not found: 99", ex.getMessage()); // (6)
    }
}
```
1. **`@ExtendWith(MockitoExtension.class)`** — "Bu test sınıfında Mockito çalışsın, `@Mock` yazan alanları doldursun." Spring **açılmaz**, veritabanı **yok**. Test 1 saniyede biter.
2. **`@Mock`** — Bu tipte sahte bir nesne üret. `AppointmentRepository` bir interface; Mockito onun her metodunu "boş" olarak üretir.
3. **`@InjectMocks`** — `new AppointmentService(repo, barberRepo)` yap, ama içine **mock'ları** ver. (Spring'in constructor injection'ını Mockito taklit ediyor.)
4. **`when(...).thenReturn(...)`** — Dublöre senaryo: "Biri sana `findById(99)` derse `Optional.empty()` dön."
   Okuma şekli: **ne zaman** `repo.findById(99)` çağrılırsa → **şunu dön**.
5. Service'in `findById(99)` metodu repo'ya sorar, boş Optional alır, exception atar. `assertThrows` bunu yakalar ve exception'ı geri verir.
6. Exception'ın mesajı da doğru mu?

Import'lar (IntelliJ çoğunu kendisi önerir):
```java
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
```

### 1.5 Mock'a hiçbir şey söylemezsen ne döner?

Senaryo yazmadığın her çağrıda mock "boş" cevap verir:

| Dönüş tipi           | Mock'un cevabı      |
|----------------------|---------------------|
| `boolean`            | `false`             |
| `int` / `long`       | `0`                 |
| `Optional<...>`      | `Optional.empty()`  |
| `List<...>`          | boş liste `[]`      |
| diğer nesneler       | `null`              |
| `void`               | hiçbir şey yapmaz   |

Yani `save(...)` için senaryo yazmazsan `save` → `null` döner.

### 1.6 `verify` — "bu çağrıldı mı?"

Bazı metotlar bir şey döndürmez (`void delete`). Sonucuna bakamazsın. O zaman mock'a sorarsın:
```java
service.delete(5);
verify(repo).deleteById(5);                 // deleteById(5) TAM 1 KEZ çağrıldı mı?
```
Tersini de sorabilirsin — "çağrılMAdı mı?":
```java
verify(repo, never()).deleteById(any());    // deleteById HİÇ çağrılmadı mı? (parametre ne olursa olsun)
```
- **`any()`** = "parametre ne olursa olsun". `any(Appointment.class)` = "herhangi bir Appointment".

Neden önemli? Saat doluysa service exception atmalı **ve kayıt yapmamalı**. Exception'ı attı ama önce `save` çağırdıysa veritabanına çift randevu yazılmış olurdu. `never()` bunu yakalar.

### 1.7 Gereksiz senaryo = hata

Mockito (JUnit 5 ile) katıdır: Testte `when(...)` ile senaryo yazdın ama service o metodu **hiç çağırmadıysa**, test kırmızı olur:
```
UnnecessaryStubbingException: Unnecessary stubbings detected.
```
Neden? Kullanılmayan senaryo ya yanlış metodu taklit ettiğini ya da testin service'i yanlış anladığını gösterir. Çözüm: o `when` satırını sil.

### 1.8 Bu hangi test türü?

| Test türü         | Ne açılır                    | Hız     | Bu hafta |
|-------------------|------------------------------|---------|----------|
| Unit (bugün)      | Sadece service + mock'lar    | ~1 sn   | Gün 56   |
| `@WebMvcTest`     | Controller + Spring MVC      | birkaç sn | Gün 57 |
| `@DataJpaTest`    | Repository + veritabanı      | birkaç sn | Gün 58 |

---

## Görev A — İlk test (birlikte)

**A1.** `src/test/java/com/eberkayk/randevu_api/` altında `AppointmentServiceTest.java` oluştur.
1.4'teki sınıfı yaz (sınıf + 3 alan + `findById_missing_throws`).

**A2.** Test metodunun solundaki yeşil oka bas → **Run**.
- Yeşil mi?
- Konsolda `Mockito is currently self-attaching...` / `A Java agent has been loaded dynamically` uyarıları çıkabilir. **Zararsız**, test sonucunu etkilemez.

> Not: `mvnw test` **çalıştırma** — o zaman `RandevuApiApplicationTests` (contextLoads) da çalışır, o test Spring'i + veritabanını açmaya çalışır ve `DB_PASSWORD` olmadan patlar. Bugün sadece kendi test sınıfını yeşil okla çalıştır.

**A3.** (tahmin, chat'e yaz) Testte `when(...)` satırını sil. Test yeşil mi kırmızı mı? Neden? (1.5'teki tabloya bak.) Sonra çalıştırıp kontrol et, satırı geri koy.

---

## Görev B — Service kararlarını test et

Her test **ayrı bir `@Test` metodu**. İsim formatı: `metot_durum_beklenen`.
Her biri için önce chat'e kısaca yaz: **Arrange'da hangi `when`'ler var?** Sonra kodla.

**B1.** `create` — berber yok.
- `barberRepo.findById(9)` boş dönsün.
- `service.create("Ali", t, 9)` → `BarberNotFoundException`, mesaj `"Barber not found: 9"`.
- `repo.save` **hiç** çağrılmamış olmalı.

**B2.** `create` — saat dolu.
- Berber 1 var (`new Barber("Mehmet")`), ama berber 1 için saat `t` dolu.
- → `AppointmentConflictException`.
- `repo.save` **hiç** çağrılmamış olmalı.

**B3.** `create` — her şey yolunda.
- Berber 1 var, saat boş.
- `repo.save(...)` çağrılınca senin hazırladığın bir `Appointment` dönsün.
- Dönen randevunun müşteri adı `"Ali"` olmalı.
- `repo.save` **1 kez** çağrılmış olmalı.

**B4.** `delete` — randevu yok (id 99).
- → `AppointmentNotFoundException`.
- `repo.deleteById` **hiç** çağrılmamış olmalı.

**B5.** `delete` — randevu var (id 5).
- `service.delete(5)` exception atmamalı.
- `repo.deleteById(5)` **1 kez** çağrılmış olmalı.

Saat için sınıfa bir alan koyabilirsin:
```java
LocalDateTime t = LocalDateTime.of(2026, 12, 20, 14, 0);
```

---

## Görev C — Kodu boz, testi izle

Her adımda önce **tahmin** (chat'e), sonra çalıştır, sonra **service'i geri düzelt**.

**C1.** `AppointmentService.create` içindeki `existsByBarberIdAndStartTime` `if`'ini yorum satırı yap.
Hangi test(ler) kırmızı olur? Hata mesajı ne der?

**C2.** `AppointmentService.delete` içindeki `repo.deleteById(id);` satırını yorum satırı yap.
Hangi test kırmızı olur? Mesajın ilk satırı ne?

**C3.** B4 testine fazladan şu satırı ekle: `when(barberRepo.findById(1)).thenReturn(Optional.empty());`
Ne olur? Neden?

---

## Görev D — Algoritma + SQL

**D1.** LeetCode **328 — Odd Even Linked List** (Medium).
Önce chat'e: `1 -> 2 -> 3 -> 4 -> 5` için sonuç ne? Kaç pointer tutman gerekiyor?

**D2.** LeetCode SQL **1667 — Fix Names in a Table** (yeni: metin fonksiyonları `UPPER`, `LOWER`, `SUBSTRING` / `LEFT`, `||`).
PostgreSQL seç.

---

## Kağıda Yaz

```
MOCKITO (service testi, DB yok)
@ExtendWith(MockitoExtension.class)  -> Spring açılmaz
@Mock Repo repo;  @InjectMocks Service s;  -> s = new Service(mock)
when(repo.x(1)).thenReturn(...)  -> senaryo
Senaryo yoksa: false / 0 / Optional.empty / [] / null
verify(repo).save(any())         -> 1 kez çağrıldı mı
verify(repo, never()).save(any()) -> hiç çağrılmadı mı
Kullanılmayan when -> UnnecessaryStubbingException
```

---

## Gün Sonu

- [ ] A1–A3, B1–B5, C1–C3 bitti, tüm testler yeşil, service geri düzeltildi
- [ ] D1, D2 Accepted
- [ ] Commit + push
- [ ] ILERLEME.md Gün 56
- [ ] **Bugün bir oturum daha var: Flyway.**
