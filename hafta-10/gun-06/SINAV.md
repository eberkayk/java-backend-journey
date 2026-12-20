# Hafta 10 Sınavı — Gün 61 (Flyway · N-N · Testler · Security · JWT)

Başlangıç saati:
Bitiş saati:

Kapalı kitap: not, eski kod, internet, AI yok. **Tek istisna: en alttaki Syntax Kartı.** Ona istediğin kadar bak.
Hiçbir soru annotation / sınıf / import adı ezberi istemiyor. Lazım olan her ad kartta var.
Puanlanan şey **anlamak**: hangi status, neden, hangi tablo, ne bozulur, ne değişir.
Sadece `Cevap:` satırlarını doldur.

---

## Bölüm A — Kavram (1–3 cümle) · 25 puan

**A1. (4p)** Flyway'den önce şema `ddl-auto=update` ile kuruluyordu: Hibernate entity'lere bakıp tabloyu kendisi değiştiriyordu.
(a) Bunun yerine `V1__...sql`, `V2__...sql` gibi dosyalar yazmanın **2** faydası?
(b) Veritabanında `flyway_schema_history` diye bir tablo var. Ne tutuyor? Uygulama açılırken Flyway bu tabloya bakıp **hangi** dosyaları çalıştırıyor?
Cevap: a) tabloları vb şeyleri sql olarak ayrı vermek. migration history tutmak b) migration history'yi tutuyor bu tabloya bakıp daha önce çalışmamışları çalıştırıyor.  

**A2. (3p)** Bir berber birden çok hizmet verir, bir hizmeti birden çok berber verir.
(a) `barbers` tablosuna tek bir `service_id` kolonu eklemek neden yetmez?
(b) Ara tablo `barber_services (barber_id, service_id, PRIMARY KEY (barber_id, service_id))`. Bu PRIMARY KEY neyi engelliyor?
Cevap: a) çünkü bir berber'in birden çok hizmeti olabilir tek satır bunu karşılayamaz. b) tekrar satır olmasını engelliyor

**A3. (4p)** Elimizde üç test türü var:
- **M** = Mockito testi: Spring açılmaz, repository'ler sahte (`@Mock`), sadece service sınıfı çalışır.
- **W** = `@WebMvcTest`: Spring'in sadece web yarısı açılır (controller + advice + güvenlik), service sahte (`@MockitoBean`), DB yok.
- **D** = `@DataJpaTest`: Spring'in sadece veri yarısı açılır (repository + gerçek test DB'si), controller/service yok.

Her amaç için M / W / D yaz:
```
(a) Randevu yoksa service AppointmentNotFoundException fırlatıyor mu?
(b) POST /appointments boş customerName ile gelince 400 dönüyor mu?
(c) existsByBarberIdAndStartTime gerçekten doğru satırı buluyor mu?
(d) USER rolüyle DELETE /appointments/3 → 403 mü?
```
(e) Bu üçünden hangisi gerçek bir PostgreSQL ister, hangisi en hızlı çalışır?
Cevap: a) M b) W c) D d) W e) gerçek postgresql isteyen D en hızlısı D

**A4. (3p)** 401 ile 403'ün farkı (her biri 1 cümle)? Bu kararı controller mı veriyor, controller'dan önce başka biri mi?
Cevap: 401 kimlik tanımama 403 yetki olmama. bu kararı controller veriyor

**A5. (3p)** `users` tablosunda ali'nin şifresi `$2a$10$Yr6c...` diye duruyor, `ali123` değil.
(a) Şifreyi neden düz yazmıyoruz?
(b) Login'de `ali123` gelince Spring karşılaştırmayı nasıl yapıyor: DB'deki değeri geri çözüp `ali123` ile mi kıyaslıyor, yoksa başka bir şey mi?
Cevap: a) çünkü db sızarsa kullanıcının şifresi sızmasın diye b) evet db'deki değeri gerçi çözüp ali123 ile kıyaslıyor

**A6. (4p)** JWT üç parça: `header.payload.imza`. Payload'ı herkes base64'ten çevirip okuyabiliyor: `{"sub":"ali","roles":["ROLE_USER"],"exp":...}`
(a) Token'ın içine kullanıcının şifresini koymak doğru olur mu? Neden?
(b) İmza ne işe yarıyor? İmzayı üretmek için sunucu neyi kullanıyor, bu şey kimde var?
(c) Token gelince sunucu `users` tablosuna **bakmıyor**, sadece imzayı ve süreyi kontrol ediyor. Bunun 1 avantajı, 1 dezavantajı?
Cevap: a) olmaz çünkü başkaları da şifreyi görebilir okuyabilir b) imza jwt'nin doğruluğunu değiştirilmediğini kontrol ediyor c) gereksiz sorgu atılmasını engelliyor, dezavantajını bilmiyorum

**A7. (4p)** Aşağıdaki adımlar karışık. Login'den ilk korumalı isteğe kadar **doğru sıraya** diz (harfleri yaz):
```
P) TokenService sub + roles + exp ile imzalı token üretir +
Q) İstemci POST /auth/login {"username":"ali","password":"ali123"} atar +
R) Sunucu imzayı ve exp'i kontrol eder, roles'tan yetkiyi okur, kurala bakar
S) UserDetailsService users tablosundan ali'yi bulur (hash + rol) +
T) İstemci POST /appointments atar, header: Authorization: Bearer <token>
U) PasswordEncoder gelen ali123'ü DB'deki hash ile kıyaslar +
V) Sunucu {"token":"..."} döner +
```
Cevap: Q-S-U-P-V-T-R

---

## Bölüm B — Tahmin (ÇALIŞTIRMADAN) · 35 puan

Senin `randevu-api`'nin bugünkü hali. `SecurityConfig` kuralları:
```java
.requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
.requestMatchers(HttpMethod.GET, "/appointments/**").permitAll()
.requestMatchers(HttpMethod.GET, "/barbers/**").permitAll()
.requestMatchers(HttpMethod.POST, "/appointments").hasAnyRole("USER", "ADMIN")
.requestMatchers(HttpMethod.DELETE, "/appointments/*").hasRole("ADMIN")
.requestMatchers("/barbers/**").hasRole("ADMIN")
.anyRequest().authenticated()
```
- Kurallar **yukarıdan aşağı** okunur, isteğe uyan **ilk** satır kazanır. `*` = tek parça, `**` = istediğin kadar parça.
- HTTP Basic kapalı, sadece `Bearer` token kabul ediliyor. Token süresi **1 saat**.
- `ali` = USER, `admin` = ADMIN. "ali" / "admin" yazan yerde geçerli, süresi dolmamış token var demek.
- Randevu 3 var, randevu 99 yok. Geçerli body = `customerName`, `startTime`, `barberId` dolu ve doğru.
- Advice'ta: randevu/berber/hizmet yok → 404, çakışma → 409, validation → 400, yanlış login → 401 `"Invalid username or password"`.

**B1. (10p)** Status kodu?
```
 1) GET    /barbers                              token yok
 2) GET    /appointments/3                       token yok
 3) POST   /appointments  geçerli body           token yok
 4) POST   /appointments  geçerli body           ali
 5) POST   /appointments  customerName ""        token yok
 6) POST   /appointments  customerName ""        ali
 7) DELETE /appointments/3                       ali
 8) DELETE /appointments/99                      admin
 9) PUT    /barbers/1/services/2                 ali
10) GET    /barbers       header: "Authorization: Bearer abc.def.ghi"  (bozuk token)
```
Cevap:
1) 200
2) 200
3) 401
4) 201
5) 401
6) 400
7) 403
8) 404
9) 403
10) 401

**B2. (6p)** JWT senaryoları. Status? (e ve f için mesaj da yaz.)
```
a) ali 10:00'da login oldu. Aynı token'la 11:30'da POST /appointments (geçerli body).
b) ali token'ın payload'ında "ROLE_USER"ı "ROLE_ADMIN" yaptı, imzaya dokunmadı. DELETE /appointments/3.
c) ali 10:05'te token aldı. 10:10'da admin psql'den ali'yi users tablosundan sildi.
   10:20'de ali o token'la POST /appointments (geçerli body).
d) JWT_SECRET değiştirildi, uygulama yeniden başlatıldı. ali ESKİ token'la GET /barbers.
e) POST /auth/login {"username":"ali","password":"yanlis"}
f) POST /auth/login {"username":"veli","password":"x"}      (veli diye kullanıcı yok)
```
(g) e ve f'nin mesajının **aynı** olması neden iyi bir şey? (1 cümle, puanı f'nin içinde)
Cevap:
a) 401 (jwt geçerli değilse status ne oluyor bilmiyorum 401 diye hatırladığım için onu dedim)
b) 401 (jwt geçerli değilse status ne oluyor bilmiyorum 401 diye hatırladığım için onu dedim)
c) 201
d) 401 (jwt geçerli değilse status ne oluyor bilmiyorum 401 diye hatırladığım için onu dedim)
e) 401 Invalid username or password
f) 401 Invalid username or password
g) eğer kullanıcı adı yanlış denilseydi o parola ile hangi kullanıcı var diye tekrar tekrar deneyerek bir hesaba izinsiz giriş yapılabilirdi

**B3. (5p)** Kural sırası. Her şık **ayrı** senaryo, diğer satırlar yukarıdaki gibi.
```
a) .requestMatchers("/barbers/**").hasRole("ADMIN") satırını, GET /barbers/** permitAll satırının ÜSTÜNE taşıdın.
   GET /barbers token yok → ?        GET /barbers ali → ?
b) .anyRequest().authenticated() satırını EN ÜSTE taşıdın. Uygulama açılır mı?
c) DELETE /appointments/* satırını tamamen SİLDİN. DELETE /appointments/3 ali → ?
```
Cevap:
a) 403 403
b) açılmaz
c) 204

**B4. (8p)** Flyway. DB'de V1–V5 çalışmış, `ddl-auto=validate`. Her şık önceki şıkkın **devamı**.
```
a) V3__barber_services.sql'i açıp içine bir kolon ekledin, kaydettin, uygulamayı başlattın. Açılır mı? Neden?
   (Sonra değişikliği geri aldın, V3 eski haline döndü.)
b) Yeni dosya: V6__add_service_price.sql →  ALTER TABLE services ADD COLUMN price INTEGER;
   Başlattın. Ne olur? flyway_schema_history'de ne değişir?
c) ServiceItem'a  private Integer duration;  ekledin, migration YAZMADIN. Başlattın. Açılır mı? Neden?
   (Sonra duration'ı sildin.)
d) Takım arkadaşın repoyu çekti, BOŞ bir randevu2 veritabanıyla uygulamayı ilk kez açtı.
   Hangi dosyalar, hangi sırayla çalışır?
```
Cevap:
a) açılmaz çünkü checksum hatası olur v3 daha önce çalışmış fakat daha sonra değiştirilmiş tekrar çalışmaz ve değişiklikler uygulanmaz
b) service tablosune price column'u eklenir. flyway_schema_history'ye V6 eklenir
c) açılmaz çünkü migrationlarda öyle bir kolon yok
d) v1 v2 v3 v4 v5 v6 sırayla çalışır

**B5. (6p)** N-N. Başlangıç verisi (her şık **ayrı** senaryo, hep bu veriden başla):
```
barbers        services             barber_services
id | name      id | name            barber_id | service_id
---+------     ---+------------     ----------+-----------
 1 | Can        1 | Saç kesimi              1 | 1
 2 | Ece        2 | Sakal                   1 | 2
                3 | Yıkama                  2 | 1
```
Olur mu? Olmazsa neden (kısa)?
```
a) INSERT INTO barber_services VALUES (2, 3);
b) INSERT INTO barber_services VALUES (1, 2);
c) INSERT INTO barber_services VALUES (1, 9);
d) DELETE FROM services WHERE id = 1;
e) DELETE FROM services WHERE id = 3;
f) GET /barbers/1/services → JSON'da hangi hizmet adları var?
```
Cevap:
a) olur
b) olmaz çünkü 1, 2 var zaten ve iki kolon birlikte pk oluyor yani tekrar edemez
c) olmaz çünkü service_id bir fk yani services tablosunda olmayan bir id barber_services tablosunda olamaz
d) olmaz çünkü 1 id'li service barber_services tablosunda kullanılıyor
e) olur
f) saç kesimi, sakal

---

## Bölüm C — Ticket RND-12 · 40 puan

> B4'teki senaryoları unut: DB'de **V1–V5** çalışmış, proje bugünkü halinde.

**RND-12 — Randevuya hizmet eklenebilsin**
Bir randevuda birden çok hizmet olabilir (saç + sakal), bir hizmet birçok randevuda kullanılır.
```
PUT /appointments/{id}/services/{serviceId}
    → 204, gövde yok. Aynı ikili tekrar gelirse yine 204 (ikinci satır oluşmaz).
    → randevu yok 404, hizmet yok 404
    → sadece ADMIN: ali 403, token yok 401
GET /appointments/{id}/services
    → 200 + o randevunun hizmetleri. Token gerekmez.
    → randevu yok 404
```
Var olanlar: `AppointmentNotFoundException(int id)`, `ServiceNotFoundException(int id)`, ikisi de advice'ta 404.
`ServiceItemRepository` var. `AppointmentService` şu an sadece `repo` ve `barberRepo` alıyor.

**C1. (8p)** Migration: dosya adı + SQL'in tamamı.
Cevap: V6__add_services_to_appointment.sql
CREATE TABLE appointment_services ( appointment_id integer not null references appointment(id), service_id integer not null references services(id), PRIMARY KEY(appointment_id, service_id));

**C2. (6p)** `Appointment` entity'sine eklenecek alan + getter. (Kartta `Barber`'daki eşleme örnek olarak var.)
Cevap:
@ManyToMany
@JoinTable(
name = "appointment_services",
joinColumns = @JoinColumn(name = "appointment_id"),
inverseJoinColumns = @JoinColumn(name = "service_id")
)
private Set<ServiceItem> services = new HashSet<>();

public Set<ServiceItem> getServices() { return services; }

**C3. (8p)** Güvenlik.
(a) PUT için kural yazmasaydın ne olurdu? Ali PUT atınca kaç döner, neden?
(b) Eklediğin satır(lar) ve **hangi satırın üstüne** koyduğun.
(c) GET /appointments/{id}/services için yeni satır gerekiyor mu? Neden?
Cevap: a) put için kural yazmasaydım herkes randevulara service ekleyebilirdi. ali put atınca 403 döner çünkü sadece adminlere izin var 
b) .requestMatchers(HttpMethod.PUT,  "/appointments/*/services/*").hasRole("ADMIN") , delete'in üzerine
c) gerekmiyor çünkü get appointments'da /** var 

**C4. (8p)** `AppointmentService`: constructor'da değişen ne + iki metodun gövdesi:
`void addService(int appointmentId, int serviceId)` ve `Set<ServiceItem> getServices(int appointmentId)`
Cevap: ServiceItemRepository alırdı ctor. appointment.getServices().add(serviceId)
appointment.getServices()

**C5. (4p)** `AppointmentController`'a iki metot (mapping + dönüş).
Cevap: @PutMapping("/appointments/{appointmentId}/services/{serviceId}") appointmentService.addService(appointmentId, serviceId)
@GetMapping("/appointments/{appointmentId}/services") appointmentService.getServices(appointmentId)

**C6. (6p)** Test **planı** — kod YAZMA. RND-12 için 3 test yaz. Her biri için:
`tür (M / W / D) · senaryo (ne verilir, ne istek atılır) · beklenen (status ve/veya verify)`
En az biri güvenlik, en az biri "kayıt hiç yapılmamalı" kontrolü olsun.
Cevap:
1) M service'in addService'i kontrol edilir. hiç ekleme yapıp yapmadığı kontrol edilir 
2) W controller'ın putmapping appointments/appointmnetId/services/serviceId'si kontrol edilir yetkisi olmayan bir token ile istek atılır ve 403 beklenir
3) D addService'in db'e yazıp yazmadığı kontrol edilir

---

## Syntax Kartı (serbest)

**Flyway**
```
Yer:  src/main/resources/db/migration/
Ad:   V<numara>__<açıklama>.sql      (V büyük, İKİ alt çizgi)   örn. V2__add_barber_phone.sql
```

**SQL — ara tablo**
```sql
CREATE TABLE tablo_adi (
    a_id integer not null references a_tablosu(id),
    b_id integer not null references b_tablosu(id),
    PRIMARY KEY (a_id, b_id)
);
```

**JPA — Barber'daki N-N eşleme (örnek)**
```java
@ManyToMany
@JoinTable(
        name = "barber_services",
        joinColumns = @JoinColumn(name = "barber_id"),
        inverseJoinColumns = @JoinColumn(name = "service_id")
)
private Set<ServiceItem> services = new HashSet<>();

public Set<ServiceItem> getServices() { return services; }
```

**Security kuralı**
```java
.requestMatchers(HttpMethod.GET,  "/yol/**").permitAll()
.requestMatchers(HttpMethod.PUT,  "/yol/*/alt/*").hasRole("ADMIN")
.requestMatchers(HttpMethod.POST, "/yol").hasAnyRole("USER", "ADMIN")
.anyRequest().authenticated()           // her zaman EN SONDA
```

**Service / Controller parçaları**
```java
Optional<X> x = repo.findById(id);   x.isEmpty()   x.get()   repo.save(nesne)

@PutMapping("/yol/{a}/alt/{b}")
ResponseEntity<Void> m(@PathVariable int a, @PathVariable int b) { ...; return ResponseEntity.noContent().build(); }

@GetMapping("/yol/{a}/alt")
Set<X> m(@PathVariable int a) { return ...; }
```

**Test adları (C6'da işine yararsa)**
```
M: @ExtendWith(MockitoExtension.class)  @Mock  @InjectMocks  when(...).thenReturn(...)  verify(repo, never()).save(any())
W: @WebMvcTest(X.class) @Import(SecurityConfig.class)  @MockitoBean  @WithMockUser(roles = "ADMIN")
   mvc.perform(put("/...")).andExpect(status().isForbidden())      isNoContent()  isNotFound()  isUnauthorized()
D: @DataJpaTest  @AutoConfigureTestDatabase(replace = NONE)  @ActiveProfiles("test")  em.flush()  em.clear()
```

---

## Değerlendirme

| Bölüm | Puan |
| ----- | ---- |
| A | 20 / 25 |
| B | 34 / 35 |
| C | 25.75 / 40 |
| **Toplam** | **79.75 / 100** |

- A: A1 3.5 · A2 3 · A3 3.5 (en hızlısı M, D değil) · A4 2 (karar controller'dan önce, güvenlik filtresinde veriliyor) · A5 1.5 (BCrypt geri çözülemez: gelen şifre aynı tuzla tekrar hash'lenip kıyaslanır) · A6 2.5 (imza JWT_SECRET ile, o sadece sunucuda var; dezavantaj: silinen/rolü değişen kullanıcının token'ı süresi dolana kadar çalışır) · A7 4
- B: B1 10 · B2 6 · B3 4 (a: token yok → 401, ali → 403) · B4 8 · B5 6
- C: C1 6 (`references appointment(id)` → tablo `appointments`, V6 hata verir) · C2 6 · C3 5 (a: kural yoksa anyRequest().authenticated() → ali 204) · C4 2.5 (404 kontrolleri yok, ServiceItem bulunmuyor, int eklenmeye çalışılıyor, save yok) · C5 2.5 (@PathVariable + 204 dönüşü eksik) · C6 3.75 (1: senaryo yok; 3: D'de service çalışmaz)
