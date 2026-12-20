# Hafta 10 · Gün 5 (Gün 60) — JWT + kullanıcılar veritabanında

**Hedef:**
1. Kullanıcıları koddan çıkarıp **`users` tablosuna** taşımak (Flyway V5).
2. "Her istekte şifre gönder" yerine **bir kez giriş yap → bilet al → bileti göster** düzenine geçmek (JWT).
3. Sahte/değiştirilmiş biletin **neden** işe yaramadığını canlı görmek.

Yeni olan 4 şey:
1. **`UserDetailsService`'i veritabanından beslemek**
2. **JWT** — imzalı bilet (header.payload.signature)
3. **`POST /auth/login`** — şifreyi kontrol edip bilet veren endpoint
4. **Resource server** — gelen bileti Spring'in hazır filtresinin kontrol etmesi

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Bugün konu **yeni** → planı ben veriyorum (sınıflar, bean'ler, sıra). Sen kodlarsın.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.
- Yarın (Gün 61) Hafta 10 sınavı.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Kurallar bu sırada:
```java
.requestMatchers(HttpMethod.GET, "/barbers/**").permitAll()
.requestMatchers("/barbers/**").hasRole("ADMIN")
.anyRequest().authenticated()
```
`ali` (rolü `USER`, şifresi doğru) şu isteği atıyor: `POST /barbers`. Kaç döner: 200/201, 401, 403?

**S2.** Aynı kurallarla, **hiç kimlik göndermeden** `POST /barbers` atılıyor. Kaç döner?

**S3.**
```java
String h1 = encoder.encode("ali123");
String h2 = encoder.encode("ali123");
```
(`encoder` = `BCryptPasswordEncoder`) (a) `h1.equals(h2)` true mu false mu? (b) `encoder.matches("ali123", h2)` true mu false mu?

---

## 1. Ders

### 1.1 Dünkü düzenin iki sorunu

Dün her istekte şunu gönderdik:
```
Authorization: Basic YWxpOmFsaTEyMw==      (= ali:ali123)
```
1. **Şifre her istekte yolda.** 100 istek = şifre 100 kez ağdan geçti. İstemci (mobil uygulama, web sayfası) şifreyi bir yerde **saklamak** zorunda.
2. **Kullanıcılar kodun içinde.** Yeni müşteri kaydolunca kodu değiştirip yeniden mi derleyeceğiz? Olmaz → kullanıcılar **veritabanına**.

Bugün ikisini de çözüyoruz. Önce kolay olanı (veritabanı), sonra JWT.

### 1.2 Kullanıcılar veritabanında: Spring neyi bekliyor?

Dün Spring, kullanıcıyı bulmak için `UserDetailsService` tipinde bir bean aradı; biz ona hafızadaki listeyi (`InMemoryUserDetailsManager`) verdik.

`UserDetailsService`'in **tek bir** metodu var:
```java
UserDetails loadUserByUsername(String username);
```
Spring giriş sırasında bunu çağırır: "bana `ali`'yi getir". Biz `ali`'yi **nereden** getirdiğimizi değiştirebiliriz; Spring umursamaz. Bugün: `users` tablosundan.

Akış:
```
Spring: loadUserByUsername("ali")
  → biz: repo.findByUsername("ali")       → users tablosundan satır (AppUser)
  → biz: AppUser'ı Spring'in anladığı UserDetails'e çeviririz
  → Spring: gelen şifreyi BCrypt ile hash'le karşılaştırır (matches)
```
Kullanıcı yoksa `UsernameNotFoundException` fırlatırız.

Tek metotlu bir arayüz olduğu için lambda ile yazılabilir (Comparator'da yaptığın gibi):
```java
@Bean
UserDetailsService users(AppUserRepository repo) {
    return username -> repo.findByUsername(username)
            .map(u -> User.withUsername(u.getUsername())
                    .password(u.getPassword())          // BCrypt hash, olduğu gibi
                    .roles(u.getRole())                 // "USER" -> ROLE_USER
                    .build())
            .orElseThrow(() -> new UsernameNotFoundException(username));
}
```
`findByUsername` `Optional<AppUser>` döndürür: `map` = "varsa çevir", `orElseThrow` = "yoksa fırlat".

**İsimler:**
- Entity adı `AppUser`, `User` değil: `User` adını Spring Security zaten kullanıyor (`User.withUsername(...)`), aynı dosyada ikisi çakışır.
- Tablo adı `users`, `user` değil: PostgreSQL'de `user` **ayrılmış kelime**.

### 1.3 JWT: bir kez kimlik göster, bilet al

Konser benzetmesi:
1. Girişte **bir kez** biletini ve kimliğini gösterirsin.
2. Görevli koluna **bileklik** takar.
3. İçeride her kapıda sadece bilekliğe bakılır; kimliğini tekrar sormazlar.

API'de:
```
1) POST /auth/login  {"username":"ali","password":"ali123"}
      sunucu şifreyi kontrol eder (BCrypt) → doğruysa:
   200 {"token":"eyJhbGciOi..."}                    ← bileklik

2) POST /appointments
   Authorization: Bearer eyJhbGciOi...              ← her istekte bileklik
      sunucu bileti kontrol eder → şifreye, veritabanına BAKMAZ
```
Şifre **sadece bir kez** yolda. Sonra hep bilet.

`Bearer` = "bunu taşıyan". Bileti kim taşıyorsa o kabul edilir → bilet çalınırsa çalan kişi de girer. Bu yüzden biletlerin **son kullanma süresi** var (bizde 1 saat).

### 1.4 Bilet sahte olamaz mı? İmza

JWT üç parçadır, aralarında nokta:
```
eyJhbGciOiJIUzI1NiJ9 . eyJzdWIiOiJhbGkiLCJyb2xlcyI6WyJST0xFX1VTRVIiXX0 . AA7owoVIxEJND3qa...
       header                          payload                                signature
```
İlk iki parça **Base64** (dünkü gibi: şifreleme değil, herkes okur). Çözünce:
```
header : {"alg":"HS256"}
payload: {"sub":"ali","roles":["ROLE_USER"],"iat":1797765394,"exp":1797768994}
```
| Alan    | Anlamı                              |
| ------- | ----------------------------------- |
| `sub`   | bilet kimin (subject)               |
| `roles` | rolleri (bu alanı biz ekliyoruz)    |
| `iat`   | ne zaman verildi (issued at)        |
| `exp`   | ne zaman geçersiz olur (expires at) |

**Herkes okuyabiliyorsa, biri `ROLE_USER`'ı `ROLE_ADMIN` yapıp göndermez mi?**
İşte üçüncü parça: **imza**. Sunucu bileti verirken header + payload'ı **sadece kendisinin bildiği gizli anahtarla** (secret) karıştırıp bir imza üretir:
```
imza = HMAC-SHA256( header + "." + payload , gizli anahtar )
```
Bilet geri geldiğinde sunucu imzayı **yeniden hesaplar** ve gelenle karşılaştırır:
- Payload'da tek harf değiştiyse → hesaplanan imza tutmaz → **401**.
- Yeni bir imza üretmek için gizli anahtar lazım → saldırganda yok.

Benzetme: bileklik herkesin okuyabileceği şekilde yazılmış, ama üstünde **organizatörün mührü** var. Yazıyı değiştirirsen mühür bozulur.

İki sonuç:
1. Payload'a **asla şifre / gizli bilgi** koyma; herkes okur.
2. Gizli anahtar sızarsa herkes istediği bileti üretir → anahtar **koda yazılmaz**, ortam değişkeninde durur (`DB_PASSWORD` gibi).

**Stateless:** sunucu verdiği biletleri bir yerde **tutmaz**. Bilet gelince imzaya ve `exp`'e bakar, o kadar. (Dezavantaj: verilmiş bir bileti süresi dolmadan iptal etmek zor → süreleri kısa tutulur.)

### 1.5 Gizli anahtar: `JWT_SECRET`

HS256 için anahtar **en az 32 bayt** (256 bit) olmalı. Rastgele üretmek için Git Bash:
```
openssl rand -base64 32
```
Çıkan metni ortam değişkeni yap (PowerShell):
```
setx JWT_SECRET "<çıkan metin>"
```
`setx` sadece **yeni açılan** programlara etki eder → IntelliJ'yi tamamen kapatıp aç (File → Exit).

`application.properties`'e yeni satır:
```
jwt.secret=${JWT_SECRET}
```
> Dikkat: dosyanın son satırı `spring.flyway.baseline-on-migrate=true` ve sonunda satır sonu yok. Yeni satırı **alt satıra** yaz, yoksa iki satır birleşir ve uygulama açılmaz.

### 1.6 Bilet üretmek: `TokenService`

Spring'in hazır JWT araçlarını kullanacağız (yeni starter, 1.9'da). Bilet üretmek için `JwtEncoder`, kontrol etmek için `JwtDecoder` bean'i lazım; ikisi de aynı gizli anahtarı kullanır:
```java
@Bean
SecretKey jwtKey(@Value("${jwt.secret}") String secret) {
    return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
}

@Bean
JwtEncoder jwtEncoder(SecretKey key) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(key));
}

@Bean
JwtDecoder jwtDecoder(SecretKey key) {
    return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
}
```
`@Value("${jwt.secret}")` = "application.properties'teki `jwt.secret` değerini bu parametreye koy".

Bileti üreten servis:
```java
@Service
public class TokenService {
    private final JwtEncoder encoder;

    public TokenService(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    public String createToken(Authentication auth) {
        Instant now = Instant.now();
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)          // "ROLE_USER", ...
                .filter(a -> a.startsWith("ROLE_"))
                .toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(auth.getName())                      // sub = "ali"
                .issuedAt(now)                                // iat
                .expiresAt(now.plus(1, ChronoUnit.HOURS))     // exp
                .claim("roles", roles)                        // roles = ["ROLE_USER"]
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
```
`Authentication` = "kimliği doğrulanmış kişi" nesnesi: adı (`getName()`) ve yetkileri (`getAuthorities()`) içinde.
`filter(... "ROLE_")` neden? Spring Security 7, giriş yapan kişiye rollerin yanında `FACTOR_PASSWORD` diye bir yetki daha ekliyor ("şifreyle giriş yaptı" bilgisi). Bilete sadece rolleri koyuyoruz.

### 1.7 Bilet vermek: `POST /auth/login`

Controller şifreyi **kendisi** kontrol etmez. Bu işi Spring'in **`AuthenticationManager`**'ına verir. O da arkada: `UserDetailsService` ile kullanıcıyı bulur → `PasswordEncoder.matches` ile şifreyi karşılaştırır.

`AuthenticationManager` bean'i (SecurityConfig'e):
```java
@Bean
AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
    provider.setPasswordEncoder(encoder);
    return new ProviderManager(provider);
}
```
Controller:
```java
@PostMapping("/login")
public TokenResponse login(@Valid @RequestBody LoginRequest request) {
    Authentication auth = authManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
    return new TokenResponse(tokenService.createToken(auth));
}
```
- `UsernamePasswordAuthenticationToken.unauthenticated(...)` = "henüz doğrulanmamış bir kimlik iddiası: ali, ali123".
- Doğruysa `authenticate` doğrulanmış `Authentication` döndürür.
- Yanlışsa `BadCredentialsException` fırlatır.

**Bu exception controller'ın İÇİNDE fırlıyor** → dünün aksine bizim `@RestControllerAdvice`'ımız yakalayabilir:
```java
@ExceptionHandler(BadCredentialsException.class)
ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException e) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(new ErrorResponse(401, "Invalid username or password"));
}
```
Kullanıcı **yoksa** da Spring aynı `BadCredentialsException`'ı fırlatır (bilerek). Neden? "Böyle kullanıcı yok" ile "şifre yanlış" farklı mesaj olsaydı, saldırgan hangi kullanıcı adlarının **var olduğunu** öğrenirdi.

### 1.8 Bileti kontrol etmek: resource server

Gelen her istekte `Authorization: Bearer ...` header'ını okuyup imzayı ve süreyi kontrol eden filtreyi **biz yazmıyoruz**; Spring'de hazır. Tek satırla açılır (dünkü `httpBasic(...)` satırının yerine):
```java
.oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
```
Bu filtre bileti `JwtDecoder` ile kontrol eder:
- imza tutmuyor / süresi dolmuş / bozuk → **401**
- geçerli → kişi "giriş yapmış" sayılır, sonra dünkü kurallar (`hasRole`...) aynen çalışır.

Filtre rolleri bilette nerede bulacağını bilmeli. Varsayılan olarak `scope` adlı alana bakar; biz `roles` dedik ve değerler zaten `ROLE_` ile başlıyor:
```java
@Bean
JwtAuthenticationConverter jwtAuthenticationConverter() {
    JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
    roles.setAuthoritiesClaimName("roles");   // rolleri "roles" alanından oku
    roles.setAuthorityPrefix("");             // başına bir şey ekleme (zaten ROLE_ var)
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(roles);
    return converter;
}
```
> İnternette çoğu örnek `jjwt` kütüphanesiyle **kendi** `JwtFilter extends OncePerRequestFilter` sınıfını yazar. Aynı işi yapar. Biz Spring'in hazır filtresini kullanıyoruz: güvenlik kodunu elle yazmak = hata yapma fırsatı. Mülakatta "JWT filtresi ne yapar?" sorulursa: header'dan bileti al → imza + süre kontrol → geçerliyse kişiyi SecurityContext'e koy → değilse 401.

### 1.9 Pom + import'lar

`pom.xml` (yeni starter):
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-oauth2-resource-server</artifactId>
</dependency>
```

`SecurityConfig` import'ları (dünküler + yeniler; IntelliJ çoğunu Alt+Enter ile ekler, burası kontrol listesi):
```java
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
```
`TokenService` import'ları:
```java
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
```
`AuthController` import'ları:
```java
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
```
`MacAlgorithm`'ı seçerken dikkat: `org.springframework.security.oauth2.jose.jws.MacAlgorithm` (başka paketlerde de aynı isim var).

---

## Görev A — Kavram kontrolü (chat'e)

**A1.** Şu payload'lı bir bilet geliyor, imzası geçerli:
```
{"sub":"ali","roles":["ROLE_USER"],"exp":<1 saat sonrası>}
```
`DELETE /appointments/3` kaç döner? Peki aynı istek **bilet olmadan**?

**A2.** Saldırgan bu bileti alıyor, payload'da `ROLE_USER` → `ROLE_ADMIN` yapıyor, imzaya dokunmuyor. Sunucu ne yapar, neden?

**A3.** Biri "JWT payload'ına kullanıcının şifresini de koyalım, lazım olur" diyor. Neden kötü fikir?

---

## Görev B — Kullanıcılar veritabanına (hâlâ HTTP Basic)

Plan (benden): önce **sadece** kullanıcıların yerini değiştir, giriş yöntemi dünkü gibi kalsın. Böylece bir şey bozulursa sebebi tek.

**B1.** `src/main/resources/db/migration/V5__users.sql`:
```sql
CREATE TABLE users (
    id integer not null generated by default as identity PRIMARY KEY,
    username varchar(50) not null unique,
    password varchar(100) not null,
    role varchar(20) not null
);

INSERT INTO users (username, password, role) VALUES
    ('ali',   '$2a$10$Yr6cUsAWa0uL1OtaaRngluAjTzTbMiKprZu3YgRscHnJdYeCjNoYi', 'USER'),
    ('admin', '$2a$10$MS/ahPK9LUG3X0X.QgA7LOiTX.Bbyiy7arwD8ss7Yfrhpa8mQo9dO', 'ADMIN');
```
Hash'ler `encoder.encode("ali123")` ve `encoder.encode("admin123")` ile üretildi. Düz şifre tabloda **yok**.

**B2.** `AppUser` entity — tablo `users`.
- Alanlar: `Integer id` (identity), `String username`, `String password`, `String role` (üçü de `nullable = false`; `username` ayrıca `unique = true`)
- `protected AppUser() {}` (JPA için)
- Sadece getter'lar (setter yok, constructor yok: kullanıcılar şimdilik sadece V5'ten geliyor)

**B3.** `AppUserRepository extends JpaRepository<AppUser, Integer>`:
- `Optional<AppUser> findByUsername(String username);`

**B4.** `SecurityConfig`: `users(...)` bean'ini 1.2'deki veritabanı versiyonuyla **değiştir** (InMemory olan gider).

**B5.** Uygulamayı başlat. Konsolda Flyway'in `5 - users` satırını gör. Bana "hazır" de → dünkü curl'lerden birkaçını (Basic ile) ben atarım.

---

## Görev C — JWT

Plan (benden):

| #   | Ne                                             | Nerede                                          |
| --- | ---------------------------------------------- | ----------------------------------------------- |
| C1  | starter + `JWT_SECRET` + `jwt.secret` satırı   | `pom.xml`, PowerShell, `application.properties` |
| C2  | `LoginRequest`, `TokenResponse` record'ları    | yeni dosyalar                                   |
| C3  | `jwtKey`, `jwtEncoder`, `jwtDecoder` bean'leri | `SecurityConfig` (1.6)                          |
| C4  | `TokenService`                                 | yeni dosya (1.6)                                |
| C5  | `authenticationManager` bean'i                 | `SecurityConfig` (1.7)                          |
| C6  | `AuthController` + advice'a 401 handler        | yeni dosya + `GlobalExceptionHandler` (1.7)     |
| C7  | `jwtAuthenticationConverter` + kurallar        | `SecurityConfig` (1.8)                          |

**C1.** 1.9'daki starter'ı ekle, Maven'ı yenile. 1.5'teki gibi `JWT_SECRET`'ı oluştur, IntelliJ'yi kapat-aç, `jwt.secret` satırını ekle.

**C2.** İki record:
- `LoginRequest(String username, String password)` — ikisi de `@NotBlank`
- `TokenResponse(String token)`

**C3–C5.** 1.6 ve 1.7'deki kodlar.

**C6.** `AuthController`: `@RestController`, `@RequestMapping("/auth")`, constructor'dan `AuthenticationManager` + `TokenService` alır, metodu 1.7'deki `login`. Advice'a `BadCredentialsException` → 401 handler'ı.

**C7.** `SecurityConfig.filterChain`:
- En üste yeni kural: `POST /auth/login` → `permitAll()` (giriş yapmak için giriş yapmış olmak gerekmesin!)
- `.httpBasic(Customizer.withDefaults())` satırını sil, yerine `.oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))`
- 1.8'deki `jwtAuthenticationConverter` bean'ini ekle.
- Dünkü diğer kurallar **aynen** kalır.

**C8.** Uygulamayı başlat. **Kendin** giriş yap (Git Bash):
```
curl -i -X POST http://localhost:8080/auth/login -H "Content-Type: application/json" -d '{"username":"ali","password":"ali123"}'
```
- Status ne? Gelen token'ın **ortadaki** parçasını (iki nokta arası) kopyala, çöz:
```
echo '<ortadaki parça>' | base64 -d
```
(Sonunda "invalid input" uyarısı çıkabilir, önemli değil: Base64'te sondaki `=` dolgusu JWT'de silinmiş.)
→ chat'e: payload'da hangi alanlar var? Şifre var mı?

**C9.** Bana "hazır" de → kontrol curl'lerini **ben** atıp sonuçları yazacağım (yanlış şifre, olmayan kullanıcı, boş alan, `ali` ile berber ekleme, `admin` ile silme...).

---

## Görev D — Testler

Her adımda önce **tahmin** (chat'e), sonra çalıştır.

**D1.** `AppointmentControllerTest`'e **dokunmadan** çalıştır.
- (tahmin) Hepsi yeşil mi? Değilse hata mesajındaki **"No qualifying bean of type ..."** kısmında hangi tip yazıyor? Neden o tip test ortamında yok?
- (ipucu: `@WebMvcTest` hangi bean'leri yükler, hangilerini yüklemez? `SecurityConfig`'teki `users(...)` bean'i neye ihtiyaç duyuyor?)

**D2.** Düzelt: test sınıfına bir alan ekleyerek (dün `AppointmentService` için ne yaptıysan aynısı). 8/8 yeşil.
- `@WithMockUser` hâlâ çalışıyor mu? (Bilet yok ama test yine geçiyor — neden olabilir? Bir cümle.)

**D3.** Yeni test sınıfı `AuthControllerTest` (spec ritüeli: önce chat'e **istek, beklenen status, mock'lar, verify**):
- `login_unknownUser_returns401` — `veli` / `x` ile giriş → `401`, `$.message` = `"Invalid username or password"`, `TokenService.createToken` **hiç** çağrılmadı.

Sözdizimi kartı (iskelet; içini sen doldur):
```java
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean AppUserRepository userRepo;
    @MockitoBean TokenService tokenService;

    @Test
    void login_unknownUser_returns401() throws Exception {
        when(userRepo.findByUsername(___)).thenReturn(Optional.empty());

        mvc.perform(post(___)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": ___, "password": ___}
                                """))
                .andExpect(status().___())
                .andExpect(jsonPath(___).value(___));

        verify(tokenService, never()).createToken(any());
    }
}
```
Import'lar: `java.util.Optional`, `static org.mockito.ArgumentMatchers.any`, geri kalanı `AppointmentControllerTest`'tekilerle aynı.

---

## Görev E — Boz/izle (curl'leri ben atarım, sen önce tahmin et)

**E1.** C8'deki `ali` biletinin payload'ında `ROLE_USER` → `ROLE_ADMIN` yapıp imzayı olduğu gibi bırakıyorum, `DELETE /appointments/1` atıyorum. Kaç döner?

**E2.** Bozuk bir bilet (`Authorization: Bearer abc`) ile `GET /barbers` atıyorum. GET'ler herkese açık. Kaç döner: 200 mü 401 mi?

**E3.** Dünkü gibi `-u admin:admin123` (HTTP Basic) ile `POST /barbers` atıyorum. Kaç döner, neden?

---

## Görev F — Algoritma + SQL

**F1.** LeetCode **1669 — Merge In Between Linked Lists** (Medium).
`list1 = 10 -> 1 -> 13 -> 6 -> 9 -> 5`, `a = 3`, `b = 4`, `list2 = 1000000 -> 1000001 -> 1000002`.
Önce chat'e: list1'de **hangi iki düğüm** önemli (değerleriyle)? Hangi iki `next` bağlantısını değiştiriyorsun, her biri **nereyi** gösterecek?

**F2.** LeetCode SQL **1587 — Bank Account Summary II** (Easy).
PostgreSQL seç. Önce chat'e: hangi iki tabloyu **neyle** birleştiriyorsun, neye göre **grupluyorsun**, "bakiye > 10000" koşulu `WHERE`'de mi `HAVING`'de mi, neden?

---

## Kağıda Yaz

```
JWT
Basic: şifre her istekte | JWT: bir kez login -> bilet -> her istekte "Authorization: Bearer <bilet>"
JWT = header.payload.signature | header+payload Base64 = HERKES OKUR -> payload'a şifre koyma
İmza = HMAC(header.payload, gizli anahtar) -> payload değişirse imza tutmaz -> 401
Gizli anahtar koda yazılmaz: env (JWT_SECRET), HS256 için en az 32 bayt
exp = son kullanma | stateless: sunucu bileti saklamaz, iptal zor -> kısa süre
Login: AuthenticationManager -> UserDetailsService (DB) -> BCrypt matches -> TokenService -> token
Yanlış şifre / olmayan kullanıcı -> AYNI 401 mesajı (kullanıcı adı sızdırma)
Bilet kontrolü: .oauth2ResourceServer(o -> o.jwt(...)) = hazır filtre (imza + exp + roles)
Entity AppUser (User = Spring'in sınıfı), tablo users (user = PostgreSQL ayrılmış kelime)
```

---

## Gün Sonu

- [ ] A1–A3, B1–B5, C1–C9, D1–D3, E1–E3 bitti, tüm testler yeşil
- [ ] F1, F2 Accepted
- [ ] Commit + push (`.env` / gizli anahtar **commit'lenmedi** — sadece `${JWT_SECRET}` satırı)
- [ ] ILERLEME.md Gün 60
