# Hafta 10 · Gün 4 (Gün 59) — Spring Security: kim girebilir, kim ne yapabilir?

**Hedef:**
1. API'yi **herkese açık** olmaktan çıkarmak: kimin hangi isteği atabileceğine karar vermek.
2. **401** ile **403** arasındaki farkı canlı görmek.
3. Şifreleri **düz metin olarak değil**, BCrypt ile saklamak.
4. Controller testlerini güvenlikle birlikte çalışır hale getirmek.

Yeni olan 4 şey:
1. **Kimlik doğrulama / yetkilendirme** (sen kimsin? / buna iznin var mı?)
2. **`SecurityFilterChain`** — kuralları yazdığımız yer
3. **`PasswordEncoder` (BCrypt)** — şifreyi geri çevrilemez hale getirmek
4. **`@WithMockUser`** — testte "giriş yapmış biri" taklidi

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.
- Bugün **JWT yok**. Yarın (Gün 60) JWT + kullanıcıları veritabanına taşıma.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Şu test sınıfı çalışır mı? Çalışmazsa neden?
```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class AppointmentServiceDbTest {
    @Autowired AppointmentService service;
    ...
}
```

**S2.** Test içinde:
```java
Barber b = barberRepo.save(new Barber("Mehmet"));
Barber loaded = barberRepo.findById(b.getId()).get();
```
Arada `em.flush()` / `em.clear()` yok. İkinci satır veritabanına `SELECT` atar mı? `b == loaded` `true` mu `false` mu?

**S3.** `@DataJpaTest` sınıfından `@AutoConfigureTestDatabase(replace = NONE)` satırını sildin (projede H2 yok). Ne olur?

---

## 1. Ders

### 1.1 Sorun: şu an herkes her şeyi yapabiliyor

API'nin adresini bilen **herhangi biri** şunu atabilir:
```
curl -X DELETE http://localhost:8080/appointments/3
```
→ 204, randevu silindi. Kim sildi? Bilmiyoruz. Silmeye hakkı var mıydı? Sormadık.

Gerçek bir berber dükkânında:
- Müşteri randevuları **görebilir**, kendine randevu **alabilir**.
- Randevu **silmek**, yeni **berber eklemek** sadece **yöneticinin** işi.

Bunu yapmak için API'nin her istekte iki soru sorması lazım.

### 1.2 İki soru: "sen kimsin?" ve "buna iznin var mı?"

Otel benzetmesi:
1. Resepsiyona gidersin, **kimliğini** gösterirsin. Görevli "evet, bu Ali" der. → **Kimlik doğrulama** (authentication)
2. Sana bir **oda kartı** verir. Kart **senin odanı** ve spor salonunu açar, **mutfağı açmaz**. → **Yetkilendirme** (authorization)

Sıra hep aynı: önce kim olduğun anlaşılır, **sonra** neye iznin olduğuna bakılır.

API'de "kartın neyi açtığı" = **rol**. Bizde iki rol olacak:

| Rol     | Kim      | Ne yapabilir                                  |
| ------- | -------- | --------------------------------------------- |
| `USER`  | müşteri  | randevuları görür, randevu alır               |
| `ADMIN` | yönetici | yukarıdakiler + randevu siler, berber yönetir |

### 1.3 401 mi 403 mü?

İki ayrı "hayır" var:

| Kod   | Adı (yanıltıcı) | Gerçek anlamı                           | Otelde                                       |
| ----- | --------------- | --------------------------------------- | -------------------------------------------- |
| `401` | Unauthorized    | **Seni tanımıyorum.** Kimlik yok/yanlış | kimlik göstermeden asansöre binmeye çalıştın |
| `403` | Forbidden       | **Tanıyorum, ama izin yok.**            | kartın var ama mutfak kapısına okuttun       |

Adı "Unauthorized" olsa da 401 aslında "kimliği doğrulanmamış" demektir. Hata ayıklarken ilk soru: **401 mi 403 mü?** 401 → kimlik sorunu. 403 → rol/kural sorunu.

### 1.4 Spring Security nerede çalışır: kapıdaki güvenlik

Şimdiye kadar istek şöyle gidiyordu:
```
istek → Spring (DispatcherServlet) → controller → service → repo
```
Spring Security, isteğin önüne bir **güvenlik kapısı** koyar. Bu kapı aslında art arda çalışan küçük kontrollerden oluşur; bu sıraya **filtre zinciri** denir:
```
istek → [ GÜVENLİK FİLTRELERİ ] → DispatcherServlet → controller → ...
          1) kimlik bilgisi var mı, doğru mu?   yoksa → 401
          2) bu kural bu role izin veriyor mu?  yoksa → 403
```
Önemli sonuç: istek kapıda reddedilirse **controller hiç çalışmaz**. Service çağrılmaz, `@RestControllerAdvice` da devreye girmez. O yüzden 401/403 cevaplarında bizim `ErrorResponse` JSON'umuz yok, **gövde boş** gelir.

### 1.5 Starter eklenince ne olur?

`spring-boot-starter-security` eklediğin an, hiçbir kod yazmasan da:
- **Her** endpoint kilitlenir (GET'ler dahil).
- Spring tek bir kullanıcı uydurur: adı `user`, şifresi her açılışta **rastgele**, konsola yazılır:
```
Using generated security password: 7d3f4a10-e0b9-...
```
Bu "her şeyi kilitle, sonra sen aç" yaklaşımıdır. Unutulan bir endpoint açık kalmaz, kilitli kalır.

### 1.6 HTTP Basic: istemci kim olduğunu nasıl söyler?

En basit yol: **her istekte** kullanıcı adı ve şifreyi bir header'da göndermek.
```
Authorization: Basic YWxpOmFsaTEyMw==
```
`YWxpOmFsaTEyMw==` = `ali:ali123`'ün **Base64** hali. Base64 **şifreleme değildir**, sadece yazım biçimidir; herkes geri çevirebilir. Bu yüzden HTTP Basic sadece **HTTPS** ile kullanılır.

curl'de `-u` bunu senin yerine yapar:
```
curl -u ali:ali123 http://localhost:8080/barbers
```
Dezavantaj: şifre **her istekte** yolda. Yarın bunun yerine **JWT** gelecek: bir kez giriş yap, bir **bilet** al, sonra bileti göster.

### 1.7 Kendi kurallarımız: `SecurityFilterChain`

"Her şey kilitli" varsayılanını kendi kurallarımızla değiştirmek için bir `@Configuration` sınıfında `SecurityFilterChain` bean'i tanımlarız:

```java
@Bean
SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .csrf(csrf -> csrf.disable())                                          // (1)
        .sessionManagement(s -> s.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS))                              // (2)
        .authorizeHttpRequests(auth -> auth                                    // (3)
            .requestMatchers(HttpMethod.GET, "/appointments/**").permitAll()   // (4)
            .requestMatchers(HttpMethod.DELETE, "/appointments/*").hasRole("ADMIN") // (5)
            .anyRequest().authenticated())                                     // (6)
        .httpBasic(Customizer.withDefaults());                                 // (7)
    return http.build();
}
```
1. **CSRF korumasını kapat.** CSRF, tarayıcının **cookie**'yi kendiliğinden göndermesini kötüye kullanan bir saldırı. Bizim API'de kimlik her istekte header'la, elle geliyor; cookie yok → bu koruma gereksiz. Açık bırakırsan doğru şifreyle bile POST/PUT/DELETE **403** döner.
2. **Oturum tutma.** Sunucu "bu kişi az önce giriş yaptı" diye hatırlamaz; her istek kendini yeniden kanıtlar. (REST'in "her istek kendi başına" kuralı.)
3. Kurallar başlıyor.
4. `GET /appointments/...` → **herkese açık**, giriş gerekmez.
5. `DELETE /appointments/{id}` → sadece `ADMIN` rolü.
6. Yukarıdakilere uymayan **her şey** → giriş yapmış olmak yeterli.
7. Kimlik, HTTP Basic header'ından okunsun.

**Kural sırası önemli:** Spring kuralları **yukarıdan aşağı** okur, **ilk eşleşen** kazanır. Genel kural (`anyRequest`) hep **en sona**.

`*` ve `**` farkı:

| Desen              | Eşleşir                                                 | Eşleşmez            |
| ------------------ | ------------------------------------------------------- | ------------------- |
| `/appointments/*`  | `/appointments/5`                                       | `/appointments/5/x` |
| `/appointments/**` | `/appointments`, `/appointments/5`, `/appointments/5/x` | —                   |

Kural metotları:

| Metot                         | Anlamı                 |
| ----------------------------- | ---------------------- |
| `permitAll()`                 | herkes, giriş gerekmez |
| `authenticated()`             | giriş yapmış herkes    |
| `hasRole("ADMIN")`            | sadece bu rol          |
| `hasAnyRole("USER", "ADMIN")` | bu rollerden biri      |

### 1.8 Şifreler: neden düz metin saklanmaz?

Veritabanında `ali | ali123` yazıyorsa, veritabanı bir gün sızdığında (olur) herkesin şifresi açıkta. İnsanlar aynı şifreyi e-postada da kullanır.

Çözüm: şifreyi **hash**'leyerek saklamak.
Benzetme: **kıyma makinesi**. Etten kıyma yaparsın, kıymadan eti geri yapamazsın. Ama elindeki eti makineye atıp "bu kıymayla aynı mı?" diye **karşılaştırabilirsin**.
- Kayıtta: `ali123` → makine → `$2a$10$Xk3...` (bunu sakla)
- Girişte: gelen şifreyi makineye at, sonucu saklananla karşılaştır.

**BCrypt** bunu yapan algoritma. Bir özelliği daha var: her seferinde rastgele bir **tuz** (salt) ekler. Yani `ali123`'ü iki kez hash'lersen **iki farklı** sonuç çıkar; yine de ikisi de `ali123` ile **eşleşir**. (Böylece aynı şifreyi kullanan iki kişinin hash'i aynı görünmez.)

```java
@Bean
PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```
- `encoder.encode("ali123")` → hash üretir
- `encoder.matches("ali123", hash)` → `true`/`false` (girişte Spring bunu senin yerine çağırır)

### 1.9 Kullanıcılar nereden gelir? (bugün: hafızada)

Spring kullanıcıyı bulmak için `UserDetailsService` tipinde bir bean arar. Bugün kullanıcıları **hafızada** tutan hazır sınıfı kullanacağız:
```java
@Bean
UserDetailsService users(PasswordEncoder encoder) {
    UserDetails ali = User.withUsername("ali")
            .password(encoder.encode("ali123"))
            .roles("USER")
            .build();
    return new InMemoryUserDetailsManager(ali /*, başka kullanıcılar */);
}
```
- `roles("USER")` içeride `ROLE_USER` olarak saklanır; `hasRole("USER")` da `ROLE_USER` arar. Sen sadece `USER` yaz.
- Yarın bu kullanıcılar **`users` tablosuna** (Flyway V5) taşınacak.

### 1.10 Testler: `@WebMvcTest` güvenliği nasıl görür?

İki şey bilmen lazım:

**(a) `@WebMvcTest` senin `SecurityConfig`'ini yüklemez.** Güvenliği açar ama **Spring'in varsayılanıyla** (her şey kilitli + CSRF açık). Senin kurallarınla test etmek için:
```java
@WebMvcTest(AppointmentController.class)
@Import(SecurityConfig.class)
class AppointmentControllerTest { ... }
```

**(b) Testte gerçek şifre göndermek yerine "giriş yapmış biri" taklidi:**
```java
@Test
@WithMockUser                       // rol: USER, adı: "user"
void post_...() { ... }

@Test
@WithMockUser(roles = "ADMIN")
void delete_...() { ... }
```
Annotation yoksa istek **anonim** gider.

### 1.11 Pom + import'lar

`pom.xml`:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

`SecurityConfig` import'ları:
```java
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
```
Test import'ları:
```java
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
```
> İnternette `extends WebSecurityConfigurerAdapter` görürsen: **çok eski** (Spring Security 5.7 öncesi), artık yok.

---

## Görev A — Starter ekle, kilidi gör (birlikte)

**A1.** `pom.xml`'e **sadece** `spring-boot-starter-security`'yi ekle (test olanı C'de), Maven'ı yenile, uygulamayı başlat.
Konsolda `Using generated security password` satırını bul → chat'e: şifre ne?

**A2.** (tahmin, chat'e) Şu istek kaç döner?
```
curl -i http://localhost:8080/barbers
```
Sonra çalıştır. Cevapta `WWW-Authenticate` header'ı var mı?

**A3.** Aynı isteği `-u user:<A1'deki şifre>` ile at. Kaç döndü?

**A4.** `-v` ile at, `Authorization: Basic ...` satırını bul. Git Bash'te çöz:
```
echo '<Basic'ten sonraki kısım>' | base64 -d
```
Ne çıktı? Bu header'ı yolda gören biri ne öğrenir?

---

## Görev B — Ticket RND-9: Yetkilendirme

> **RND-9 — API'yi rollere göre kilitle**
>
> **Kullanıcılar** (şimdilik kodda, şifreler **BCrypt** ile):
>
> | Kullanıcı | Şifre      | Rol     |
> | --------- | ---------- | ------- |
> | `ali`     | `ali123`   | `USER`  |
> | `admin`   | `admin123` | `ADMIN` |
>
> **Kurallar:**
> - Randevuları, berberleri, berberin hizmetlerini **görmek** (tüm GET'ler): **herkes**, giriş gerekmez.
> - Randevu **oluşturmak**: giriş yapmış herkes (`USER` ya da `ADMIN`).
> - Randevu **silmek**: sadece `ADMIN`.
> - Berber **eklemek**, berbere hizmet **atamak**: sadece `ADMIN`.
> - Listede olmayan her istek: giriş zorunlu.
>
> **Beklenen cevaplar:** kimlik yok / yanlış şifre → `401`. Kimlik doğru ama rol yetmiyor → `403`.

**B1. Plan (chat'e, kod yok):**
1. Hangi yeni sınıf(lar)? Üstünde hangi annotation?
2. Hangi `@Bean` metotları? Her biri ne döndürüyor?
3. Kuralların **sırası**: her kural için `HTTP metodu + yol deseni → kural metodu`. (Sıra bilerek seçilmeli, 1.7'deki "ilk eşleşen kazanır".)

Planı karşılaştırdıktan sonra:

**B2.** Kodla. Uygulamayı başlat. A1'deki "generated password" satırı hâlâ çıkıyor mu? (tahmin + bak)

**B3.** Uygulama açıkken bana "hazır" de: kontrol curl'lerini **ben** çalıştırıp sonuçları yazacağım.

---

## Görev C — Testler + boz/izle

Her adımda önce **tahmin** (chat'e), sonra çalıştır. Bozduğun şeyi **geri düzelt**.

**C1.** `pom.xml`'e `spring-boot-starter-security-test`'i ekle. `AppointmentControllerTest`'e **dokunmadan** çalıştır.
- Hangi testler kırmızı? Her biri için "expected X but was Y"deki **Y** ne?
- (ipucu: 1.10 (a) — hangi kurallarla çalıştı?)

**C2.** Sınıfa `@Import(SecurityConfig.class)` ekle, tekrar çalıştır.
- Şimdi hangileri kırmızı, Y ne? C1'den farkı ne, neden?

**C3.** Kırmızıları düzelt (1.10 (b)). Her test için **hangi rolle** çalışması gerektiğine RND-9'a bakarak sen karar ver. Hepsi yeşil.

**C4.** İki yeni test (spec ritüeli: önce chat'e **istek, beklenen status, verify**):
- `post_anonymous_returns401` — giriş yok → `401`, service'in `create`'i **hiç** çağrılmadı.
- `delete_asUser_returns403` — `USER` ile sil → `403`, service'in `delete`'i **hiç** çağrılmadı.

**C5.** `SecurityConfig`'te "tüm GET'ler herkese açık" kuralını, **"berber işlemleri sadece ADMIN"** kuralının **altına** taşı. Uygulamayı yeniden başlat.
- (tahmin) Giriş yapmadan `GET /barbers` kaç döner? `GET /appointments`?
- Bana söyle, curl'ü ben atayım. Sonra sırayı geri al.

---

## Görev D — Algoritma + SQL

**D1.** LeetCode **2 — Add Two Numbers** (Medium).
Sayılar listede **ters** sırada: `2 -> 4 -> 3` = 342.
Önce chat'e: `(2 -> 4 -> 3) + (5 -> 6 -> 4)` sonucu hangi liste? (342 + 465 = ?) Her adımda hangi iki değeri topluyorsun, **elde** (carry) ne oluyor?

**D2.** LeetCode SQL **586 — Customer Placing the Largest Number of Orders** (Easy).
PostgreSQL seç. Önce chat'e: hangi kolona göre **grupluyorsun**, neye göre **sıralıyorsun**, kaç satır alıyorsun?

---

## Kağıda Yaz

```
SPRING SECURITY
Kimlik doğrulama = sen kimsin? | Yetkilendirme = buna iznin var mı? (rol)
401 = seni tanımıyorum (kimlik yok/yanlış) | 403 = tanıyorum, izin yok
Güvenlik filtreleri controller'DAN ÖNCE çalışır -> reddedilirse controller/advice çalışmaz
SecurityFilterChain: requestMatchers(METOD, "/yol/**").permitAll / hasRole / authenticated
Kurallar yukarıdan aşağı, ilk eşleşen kazanır -> anyRequest() en sona
REST API: csrf kapalı + STATELESS; HTTP Basic = her istekte Base64 (şifreleme DEĞİL)
Şifre: BCrypt hash (geri çevrilemez, tuzlu) -> encode / matches
Test: @WebMvcTest + @Import(SecurityConfig.class) + @WithMockUser(roles = "ADMIN")
```

---

## Gün Sonu

- [ ] A1–A4, B1–B3, C1–C5 bitti, tüm testler yeşil, C5'teki sıra geri alındı
- [ ] D1, D2 Accepted
- [ ] Commit + push
- [ ] ILERLEME.md Gün 59
