# Hafta 10 · Gün 2 (Gün 57) — Controller testi: @WebMvcTest + MockMvc

**Hedef:**
1. Controller'ı **sunucu açmadan, veritabanı olmadan** test edebilmek.
2. Testten sahte HTTP isteği atmak (`MockMvc`) ve cevabın **status / JSON / header**'ına bakmak.
3. "Exception → doğru status kodu" ve "`@Valid` → 400" zincirini testle kanıtlamak.

Yeni olan 3 şey:
1. **`@WebMvcTest`** — Spring'in sadece **web katmanını** açar (controller + advice + JSON + validation)
2. **`MockMvc`** — testten sahte HTTP isteği atan araç (kodla yazılmış Postman)
3. **`@MockitoBean`** — Spring'in içine mock koymak (dünkü `@Mock`'un Spring'li hali)

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.
- Testleri **yeşil okla** çalıştır (`mvnw test` değil — o `contextLoads`'u da çalıştırır, DB ister).

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Dünkü test sınıfı:
```java
@Mock AppointmentRepository repo;
@InjectMocks AppointmentService service;

@Test
void test() {
    when(repo.findById(5)).thenReturn(Optional.of(new Appointment("Ali", t)));
    service.delete(5);
    verify(repo).deleteById(7);
}
```
Service'in `delete` metodu:
```java
public void delete(int id) {
    if (repo.findById(id).isEmpty()) throw new AppointmentNotFoundException(id);
    repo.deleteById(id);
}
```
Test yeşil mi kırmızı mı? Neden?

**S2.** Mock'a senaryo yazılmamış:
```java
@Mock AppointmentRepository repo;
...
boolean dolu = repo.existsByBarberIdAndStartTime(1, t);   // (a)
Appointment a = repo.save(new Appointment("Ali", t));     // (b)
```
(a) `dolu` ne olur? (b) `a` ne olur?

**S3.** (Flyway) `V2__add_barber_phone.sql` daha önce çalıştı, defterde (`flyway_schema_history`) kayıtlı. İçindeki `20`'yi `30` yaptın, uygulamayı açtın. Ne olur?

**S4.** (Flyway) `application.properties`'te `ddl-auto=validate` var. `Barber`'a `private String email;` ekledin ama **migration yazmadın**. Uygulama açılır mı? Açılmazsa hata hangi kolondan bahseder?

---

## 1. Ders

### 1.1 Sorun: dünkü testler neyi kaçırır?

Dün `AppointmentService`'i test ettin. Service'in kararları doğruysa testler yeşil.
Ama kullanıcı service'i çağırmaz — **HTTP isteği** atar. İstek ile service arasında bir katman daha var: **controller** (ve onun yanındaki advice, validation, JSON çevirme).

Service testlerinin **hepsi yeşilken** API'nin bozuk olabileceği durumlar:

| Bozukluk                                                     | Service testi | Kullanıcı ne görür              |
|--------------------------------------------------------------|---------------|---------------------------------|
| `GlobalExceptionHandler`'ın üstünde `@RestControllerAdvice` yok | yeşil         | 404 yerine **500**              |
| Controller'da `@Valid` unutuldu                              | yeşil         | boş isimle randevu **kaydedilir** |
| `ResponseEntity.created(...)` yerine `ok(...)` yazıldı       | yeşil         | 201 yerine **200**              |
| `@GetMapping("/appointment/{id}")` (s eksik)                 | yeşil         | **404** (adres yok)             |

İlk satır gerçek bir örnek: Hafta 9 sınavında `@RestControllerAdvice` eksikti. Service mantığın doğruydu ama hata cevapları 500 dönüyordu.
Bunları yakalamak için **controller'a HTTP isteği atan** test lazım.

### 1.2 Fikir: kodla yazılmış Postman

Şimdiye kadar controller'ı Postman / curl ile denedin. Her seferinde:
1. Uygulamayı aç (PostgreSQL açık olmalı, `DB_PASSWORD` gerekli),
2. Postman'da isteği yaz, gönder,
3. Status'a ve JSON'a **gözle** bak.

**`MockMvc`** bunu kodla yapar:
- İsteği sen yazarsın: "`GET /appointments/99` at".
- Cevabı **kod** kontrol eder: "status 404 olmalı, JSON'da `message` şu olmalı".
- **Gerçek sunucu açılmaz, port yok.** İstek Java içinde doğrudan Spring'in `DispatcherServlet`'ine verilir (gerçek istekte de istek oraya gider, sonra doğru controller metodunu bulur).

### 1.3 `@WebMvcTest`: Spring'in sadece yarısını aç

Uygulama açılırken Spring her şeyi kurar: controller'lar, service'ler, repository'ler, veritabanı bağlantısı, Flyway...

`@WebMvcTest(AppointmentController.class)` ise sadece **web katmanını** kurar:

| Açılır (web katmanı)                    | Açılmaz                          |
|-----------------------------------------|----------------------------------|
| `AppointmentController`                 | `AppointmentService`             |
| `GlobalExceptionHandler` (advice)       | repository'ler                   |
| JSON çevirici (nesne ↔ JSON)            | veritabanı, Flyway               |
| `@Valid` doğrulaması                    | diğer controller'lar             |

Sorun: controller'ın constructor'ı bir `AppointmentService` istiyor. Service açılmadı. Ne vereceğiz?
→ Dünkü fikir: **dublör (mock)**.

### 1.4 `@Mock` değil, `@MockitoBean` — neden?

Dün:
```java
@Mock AppointmentRepository repo;            // Mockito mock üretir
@InjectMocks AppointmentService service;     // Mockito: new AppointmentService(repo, ...)
```
Orada **Spring yoktu**. Service'i Mockito kendisi `new`'ledi.

Bugün controller'ı **Spring** oluşturuyor (`@WebMvcTest` Spring'i açıyor). Spring controller'ı oluştururken constructor'a koyacak bir `AppointmentService` arar — kendi kutusunun (container) içinde.
`@Mock` mock'u sadece test sınıfında tutar, Spring'in kutusuna koymaz → Spring bulamaz → test açılmaz.

```java
@MockitoBean AppointmentService service;
```
= "Bir mock üret **ve Spring'in kutusuna koy**. Biri `AppointmentService` isterse bunu ver."

`when(...)` ve `verify(...)` dünkü gibi aynen çalışır.

### 1.5 İlk test — satır satır

```java
@WebMvcTest(AppointmentController.class)                       // (1)
class AppointmentControllerTest {

    @Autowired MockMvc mvc;                                     // (2)
    @MockitoBean AppointmentService service;                    // (3)

    @Test
    void get_missing_returns404() throws Exception {            // (4)
        when(service.findById(99))
                .thenThrow(new AppointmentNotFoundException(99));   // (5)

        mvc.perform(get("/appointments/99"))                        // (6)
                .andExpect(status().isNotFound())                   // (7)
                .andExpect(jsonPath("$.status").value(404))         // (8)
                .andExpect(jsonPath("$.message").value("Appointment not found: 99"));
    }
}
```
1. Sadece web katmanını aç, controller olarak sadece `AppointmentController`.
2. `MockMvc`'yi Spring hazırlar; `@Autowired` ile "bana ver" diyoruz.
3. Service yerine mock, Spring'in kutusunda.
4. `perform` checked exception fırlatabilir → `throws Exception`.
5. **Yeni:** `thenThrow` — "biri `findById(99)` derse **exception at**". (Dün `thenReturn` = değer dön.)
6. Sahte istek: `GET /appointments/99`.
7. Status 404 mü? (`isOk()` = 200, `isCreated()` = 201, `isNoContent()` = 204, `isBadRequest()` = 400, `isNotFound()` = 404, `isConflict()` = 409)
8. Cevap JSON'unda `status` alanı 404 mü?

Akış:
```
MockMvc --GET /appointments/99--> Controller --findById(99)--> Mock service
                                                                 |  throw NotFound
            404 + JSON  <-- GlobalExceptionHandler <-------------+
```
Yani bu tek test **mapping + advice + JSON** üçünü birden kontrol eder.

### 1.6 `jsonPath` — JSON'un içinden alan seçmek

`$` = cevabın kendisi (en dış süslü parantez). Nokta ile içeri girersin.
```json
{ "id": 7, "customerName": "Ali", "barber": { "id": null, "name": "Mehmet" } }
```
| Yazım                | Değer      |
|----------------------|------------|
| `$.customerName`     | `"Ali"`    |
| `$.barber.name`      | `"Mehmet"` |
| `$.id`               | `7`        |

### 1.7 POST: gövde (body) göndermek

```java
mvc.perform(post("/appointments")
                .contentType(MediaType.APPLICATION_JSON)     // "gövde JSON"
                .content("""
                        {"customerName": "Ali", "startTime": "2030-01-01T10:00:00", "barberId": 1}
                        """))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/appointments/7"));
```
- `contentType` yazmazsan Spring gövdeyi JSON olarak okumaz → **415**.
- `"""..."""` = text block: çok satırlı String, içindeki `"`'leri kaçırmana gerek yok.
- `header().string(ad, değer)` = cevap header'ı kontrolü.

**Dikkat — `when` eşleşmesi:** `when(service.create("Ali", t, 1))` yazdın ama JSON'daki saat `t` ile **aynı an** değilse mock senaryoyu tanımaz → varsayılan cevap `null` döner → controller `null.getId()` → hata. `t`'yi JSON'daki saatle aynı kur:
```java
LocalDateTime t = LocalDateTime.of(2030, 1, 1, 10, 0);   // = "2030-01-01T10:00:00"
```
Yıl neden 2030? `startTime`'da `@Future` var; geçmiş tarih → 400.

### 1.8 Mock'tan dönen nesnenin `id`'si yok

`save` gerçekten çalışmıyor → kimse `id` vermiyor → `new Appointment(...)`'ın `id`'si `null`.
O zaman `Location` header `/appointments/null` olur.
Testte id'yi elle koymak için:
```java
Appointment saved = new Appointment("Ali", t, new Barber("Mehmet"));
ReflectionTestUtils.setField(saved, "id", 7);     // private alana zorla 7 yaz (sadece testte!)
```
`id` için setter yok (bilerek — id'yi veritabanı verir). `ReflectionTestUtils` Spring'in test aracı: private alanı adıyla bulup yazar. **Sadece test kodunda** kullanılır.

### 1.9 "Çağrılmadı mı?" — matcher kuralı

400 dönen istekte service **hiç çağrılmamalı** (doğrulama controller'a girmeden durdurur):
```java
verify(service, never()).create(any(), any(), anyInt());
```
- `create(String, LocalDateTime, int)` → 3 parametre, 3 matcher.
- `int` parametre için `any()` değil **`anyInt()`** (`any()` `null` döner, `int`'e `null` konamaz → NPE).
- Kural: bir parametrede matcher kullandıysan **hepsinde** kullan. `create(any(), any(), 1)` → hata (`1` yerine `eq(1)`).

### 1.10 Import'lar

```java
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;   // get, post, delete
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;    // status, jsonPath, header
```
> İnternette `@MockBean` ve `org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest` görürsen: **eski** Spring Boot (3.x). Boot 4'te `@MockBean` yok, `@MockitoBean` var.

### 1.11 Üç test türü — nerdeyiz

| Test türü           | Ne açılır                          | Service    | DB    | Gün |
|---------------------|------------------------------------|------------|-------|-----|
| Unit (Mockito)      | Hiç Spring yok, sadece service     | gerçek     | mock repo | 56 |
| `@WebMvcTest`       | Spring web katmanı                 | **mock**   | yok   | 57  |
| `@DataJpaTest`      | Spring veri katmanı                | yok        | gerçek | 58 |

---

## Görev A — İlk test (birlikte)

**A1.** `src/test/java/com/eberkayk/randevu_api/AppointmentControllerTest.java` oluştur. 1.5'teki sınıfı yaz. Yeşil okla çalıştır. Yeşil mi?
(Konsolda Spring logosu çıkar — bu sefer Spring açılıyor. Dünkünden birkaç saniye uzun sürer, normal.)

**A2.** (tahmin, chat'e) `GlobalExceptionHandler`'ın üstündeki `@RestControllerAdvice` satırını sil. A1 testi ne olur: yeşil / kırmızı? Kırmızıysa status 500 mü görürsün, başka bir şey mi? Çalıştır, hata mesajının ilk satırını chat'e yaz. Sonra **satırı geri koy**.

---

## Görev B — Controller'ı test et

Her test **ayrı `@Test`**. İsim: `metot_durum_beklenen`.
Spec ritüeli: her test için önce chat'e yaz → **(1) hangi `when`, (2) hangi istek, (3) hangi `andExpect`'ler, (4) `verify` var mı?** Sonra kodla.

**B1.** `GET /appointments/5` — randevu var.
- Service `findById(5)` → `new Appointment("Ali", t, new Barber("Mehmet"))`.
- Status **200**, `customerName` = `"Ali"`, berberin adı = `"Mehmet"`.

**B2.** `POST /appointments` — geçerli istek.
- Gövde: `customerName` `"Ali"`, `startTime` `"2030-01-01T10:00:00"`, `barberId` `1`.
- Service `create("Ali", t, 1)` → id'si **7** olan bir randevu (1.8).
- Status **201**, header `Location` = `/appointments/7`, JSON `id` = `7`.

**B3.** `POST /appointments` — `customerName` boş (`""`).
- Status **400**, `message` = `"customerName must not be blank"`.
- Service'in `create`'i **hiç** çağrılmamış olmalı.

**B4.** `POST /appointments` — saat dolu.
- B2'deki gövde. Service `create("Ali", t, 1)` → `AppointmentConflictException(t)` atsın.
- Status **409**, `message` = `"Slot already taken: 2030-01-01T10:00"`.

**B5.** `DELETE /appointments/5` — randevu var.
- Status **204**.
- Service'in `delete(5)`'i **1 kez** çağrılmış olmalı.

---

## Görev C — Controller'ı boz, testi izle

Her adımda önce **tahmin** (chat'e: hangi test kırmızı + neden), sonra çalıştır, sonra **controller'ı geri düzelt**.

**C1.** `postAppointment`'taki `@Valid`'i sil (`@RequestBody` kalsın).
Hangi test kırmızı olur? Hata mesajı neden `NullPointerException` diyor olabilir?

**C2.** `postAppointment`'ın son satırını şununla değiştir:
```java
return ResponseEntity.ok(appointment);
```
Hangi test kırmızı olur? Mesaj ne der?

**C3.** (tahmin) B2'de `ReflectionTestUtils.setField(...)` satırını silsen, hangi `andExpect` kırmızı olur ve "was" kısmında ne yazar?

---

## Görev D — Algoritma + SQL

**D1.** LeetCode **86 — Partition List** (Medium).
Önce chat'e: `1 -> 4 -> 3 -> 2 -> 5 -> 2`, `x = 3` için sonuç ne? Gün 56'daki 328'e (tek/çift) neresi benziyor?

**D2.** LeetCode SQL **619 — Biggest Single Number** (Easy).
PostgreSQL seç. İpucu: hiç "tek" sayı yoksa cevap `null` olmalı — `MAX`'in boş kümede ne döndüğünü düşün.

---

## Kağıda Yaz

```
@WEBMVCTEST (controller testi, sunucu yok, DB yok)
@WebMvcTest(XController.class) -> sadece web katmanı (+advice, JSON, @Valid)
@MockitoBean XService s;  -> mock'u SPRING'e koy (@Mock koymaz)
@Autowired MockMvc mvc;
mvc.perform(get("/x/5")).andExpect(status().isOk()).andExpect(jsonPath("$.ad").value("Ali"))
post: .contentType(MediaType.APPLICATION_JSON).content("""{...}""")
when(...).thenThrow(new XException()) -> advice'ı test et
int parametre -> anyInt(); bir matcher varsa hepsi matcher
```

---

## Gün Sonu

- [ ] A1–A2, B1–B5, C1–C3 bitti, tüm testler yeşil, controller + advice geri düzeltildi
- [ ] D1, D2 Accepted
- [ ] Commit + push
- [ ] ILERLEME.md Gün 57
- [ ] **Bugün bir oturum daha var: N-N.**
