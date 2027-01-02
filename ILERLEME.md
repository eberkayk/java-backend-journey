# İlerleme Takibi

## Seviye Testi (29 Eylül 2026)

| Soru                            | Sonuç                | Not                                                                           |
| ------------------------------- | -------------------- | ----------------------------------------------------------------------------- |
| D1 dizide max                   | ✅ Doğru             | Boş dizi durumu (`dizi.length == 0`) düşünülmemiş — Hafta 3'te exceptions ile |
| D2 palindrom                    | ❌                   | Hafta 1 Gün 5'te                                                              |
| D3 polymorphism                 | ❌                   | Hafta 2                                                                       |
| D4 ArrayList/LinkedList/HashMap | ❌                   | Hafta 3                                                                       |
| D5 SQL JOIN + AVG               | ❌                   | Hafta 5                                                                       |
| D6 tarayıcı → google.com        | 🟡 Temel fikir doğru | DNS, TCP, TLS, HTTP detayları Hafta 6'da                                      |

> Hafta 4 sonunda D1–D4'ü, Hafta 6 sonunda D5–D6'yı tekrar çözeceksin. Karşılaştıracağız.

---

## Günlük Log

Şablon (her gün sonunda kopyala-doldur):

```
### Gün 73 — 02.01.2027
- Süre: 2
- Ne öğrendim (3 madde): Hafta 12 sınavı 78: service metodunu (ORD-7) boş sayfadan kilit + `@Transactional` + `@CacheEvict` ile yazdım; "toplamda en az 2 ve hiç iptali yok" sorgusunu doğru kurdum; `@Transactional`, lost update ve TTL tahminleri oturmuş
- Ne takıldı: `equals` var `hashCode` yoksa `contains` false döner (tersini yazdım); log seviyesi `WARN` iken `INFO` yazılmaz, `ERROR` yazılır; normal okuma kilidi beklemez; Redis kapalıyken cache'li GET hata verir; C4'te `if`'i ilk döngünün içine koydum, pencere dolmadan saydı; adreste yine host'u yazmadım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 72 — 01.01.2027
- Süre: 2 saat
- Ne öğrendim (3 madde): Branch + pull request: yeni özellik kendi branch'inde yazılır, GitHub'da PR ile `master`'a alınır, sonra `git pull` gerekir (ORD-6 ürün silme böyle girdi: 204 / 404 / siparişi varsa 409); conflict: iki branch aynı satırı farklı değiştirince Git karar veremez, `git merge master` → doğru hâlini yaz, işaretleri sil → add, commit, push; merge geçmişi korur, rebase commit'leri yeniden yazar, ortak branch'te rebase yapılmaz + LC 35 + SQL 585 (iki sütunlu `IN`)
- Ne takıldı: `delete` metodunda `@Transactional` ve `@CacheEvict`'i unuttum; sipariş var mı diye bütün siparişleri Java'ya yükledim (`existsByProductId` yeterliydi); handler'da 409 yerine `NO_CONTENT` yazdım, 204 dönünce silindi sandım; LC 35'i kâğıtta yürütürken sınırları yanlış güncelledim
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 71 — 31.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): Redis = bellekte çalışan ayrı program, `@Cacheable("products")` ile ikinci okumada SQL çalışmıyor (nesnenin `Serializable` olması gerekti); stale data: veri değişince cache'teki kopya eski kalıyor, ürünü değiştiren dört metoda `@CacheEvict(key = "#productId")` + 10 dakika TTL; LC 704: binary search, her adımda yarısını elemek + SQL 1393: `SUM(CASE WHEN ...)`
- Ne takıldı: `@Transactional` olmadan kilitli okumanın hata verdiğini bilmiyordum (kilit yokmuş gibi çalışır sandım); LC 704'te döngü koşulunu `left < right` yazdım, tek eleman kalınca bakmadan bitti; SQL 1393'te önce `UPDATE` ile tabloyu değiştirmeye çalıştım
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 70 — 30.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): Lost update: aynı anda gelen siparişler aynı eski stoğu okuyup birbirinin yazdığını eziyor (20 siparişte stok 50 → 45), `@Transactional` tek başına çözmüyor; satırı kilitlemek: `@Lock(PESSIMISTIC_WRITE)` = `SELECT ... FOR UPDATE`, kilit transaction bitene kadar tutulur, aynı satırı değiştiren bütün metotlar (sipariş, stok, fiyat) kilitle okumalı; LC 121: en düşük fiyatı ve en yüksek kârı tek döngüde tutmak + SQL 180: tabloyu kendisiyle iki kez JOIN'lemek + SOAP ile REST farkı
- Ne takıldı: LC 121'de min karşılaştırmasının yönünü ters yazdım; SQL 180'de l3'ün şartını (id + 2) l2'ye yazdım, aynı sayı şartını unuttum
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 69 — 29.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Sipariş verme (ORD-3): ürünü bul → stok kontrolü (409) → toplam fiyat → stoğu düşür → siparişi kaydet; `@Transactional`: iki kaydın arasında hata çıkınca stok yanlış düşüyordu (14 → 12), ekleyince geri alındı (12 → 12), RuntimeException geri alır ama checked exception almaz; ArrayList dizi tutar (get O(1)), LinkedList düğüm tutar (get O(n)) + LC 1876 ipuçsuz Accepted
- Ne takıldı: addStock'ta save ve return'ü unuttum; create'in parametrelerine müşterinin göndermediği şeyleri yazmaya başladım; setStock(-quantity) yazdım (setter yerine yazar, çıkarmaz); controller'da @Valid'i unuttum, 400 yerine 500 döndü; GROUP BY'ın içine MIN yazdım; SQL 550'de JOIN'e player_id şartını koymadım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 68 — 28.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Değiştiren service metodu: bul → kontrol et → setter → save(nesne) → return; id dolu nesnede save UPDATE yapar, id değişmez (RND-13 çalışıyor); Proje 2 order-api kuruldu, ürünler (ORD-1) ilk denemede hatasız, para BigDecimal / NUMERIC(10,2) ile tutulur; sliding window (LC 643): gireni ekle, çıkanı (nums[i - k]) çıkar + SQL 1174: önce ilk siparişi bul, şartı WHERE'e değil CASE WHEN'in içine yaz
- Ne takıldı: RND-13'te önce randevuyu değiştirmek yerine yenisini kaydedip eskisini sildim; adresin başındaki / ve @PathVariable isim uyumu; log seviyesinin yönü (INFO açıkken DEBUG yazılmaz); JDBC adresinde host'u unuttum (localhost:5434); DISTINCT'in satırın tamamına baktığı ve AVG içinde CASE WHEN
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 67 — 26.12.2026
- Süre: 1 saat
- Ne öğrendim (3 madde): Hafta 11 sınavı 68.5: compose down / down -v / --build farkı ve Flyway sonuçları oturmuş; değiştirilmiş V5 CI'da yeşil olur (boş DB) ama canlıda açılmaz; kural yazılmamış PUT anyRequest().authenticated()'a düşer (ali 200); countLeaves'i sıfırdan doğru yazdım
- Ne takıldı: port yönü (dışarıdan localhost:6000, container'dan db:5432); RUN ile ENTRYPOINT'i ters yazdım; WARN seviyesinde INFO yazılır sandım; SQL'de toplam sayı istenirken yine WHERE ile satır eledim; service metodunda nesneyi bul → değiştir → save → return adımlarını kuramadım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 66 — 25.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Deploy: randevu-api Render'da (Docker), veritabanı Neon'da, aynı kod farklı ortam değişkenleriyle çalışıyor (DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET, PORT), boş veritabanını Flyway V1–V5 kurdu; canlıda bilinen admin şifresini V5'e dokunmadan UPDATE + pgcrypto ile değiştirdim (eski 401, yeni 200) ve deploy'u CI yeşil olma şartına bağladım; LC 112: her düğüm kendi değerini çıkarıp kalanı çocuklarına soruyor + SQL 1731: aynı tabloyu iki kez JOIN'lemek
- Ne takıldı: Neon'un connection string'inden DB_URL, kullanıcı ve şifreyi ayırmak; 500 ile "bağlanılamadı"yı karıştırdım (500'de cevap veren bir sunucu var); SQL 1731'de yönetici ile bağlı kişinin rollerini ters kurdum, ROUND'u AVG'nin içine yazdım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 65 — 24.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Swagger UI: springdoc controller'ları okuyup /v3/api-docs JSON'unu ve tıklanabilir sayfayı üretiyor, Authorize ile token girince korumalı endpoint'ler de denenebiliyor; bütün DB testleri Testcontainers'ta, sadece Docker gerekiyor; GitHub Actions: her push'ta testler temiz makinede çalışıyor, gevşetilen DELETE kuralını testler yakaladı (403 yerine 204)
- Ne takıldı: LC 101'de her yarıyı kendi içinde kontrol ettim, iki düğüm alan isMirror gerekiyordu; SQL 1789'da gruplamadan önce WHERE ile Y satırlarını eledim, COUNT yanlış çıktı
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 64 — 24.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Logging: Logger ile INFO/WARN/DEBUG satırı yazmak, {} yerine değer gelmesi, varsayılan seviye INFO olduğu için DEBUG yazılmaması ve logging.level.<paket>=DEBUG ile açılması (şifre ve token log'a yazılmaz); Testcontainers: test başlarken Docker'da boş Postgres açılıyor, Flyway V1–V5 tabloları ve 3 hizmeti kuruyor, @ServiceConnection rastgele portlu adresi Spring'e veriyor (BarberRepositoryTest artık bilgisayarımdaki veritabanına bağlı değil); LC 100: iki ağacı aynı anda gezmek + SQL 1070: (product_id, year) IN (alt sorgu)
- Ne takıldı: DEBUG satırını Git Bash'te aradım, log IntelliJ konsoluna yazılıyor; container boş açılınca testin geçmeyeceğini sandım (Flyway V4 hizmetleri ekliyor); container içindeki localhost'u yine bilgisayarım sandım ve --build'i hatırlayamadım; LC 100'de çocuklardan dönen cevabı kullanmadan return true yazdım; SQL 1070'te gereksiz HAVING yazdım ve ilk yıldaki ikinci satışı atladım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 63 — 22.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Dockerfile = paketin içine ne konacağı, image = paket, container = çalışan hali; randevu-api'nin image'ını kendim yaptım (iki bölümlü Dockerfile: jdk ile jar üretilir, jre ile çalıştırılır); container içinde localhost = container'ın kendisi, bu yüzden "Connection to localhost:5432 refused" aldım, veritabanı adresi servis adıyla yazılıyor (db:5432); compose.yaml ile uygulama + Postgres tek komutla açılıyor (docker compose up -d), down veriyi silmiyor (Flyway "up to date"), healthcheck + depends_on ile db healthy olmadan app başlamıyor + LC 226: her düğümde sol ile sağı değiştir, aynı işi çocuklar için çağır
- Ne takıldı: Dockerfile'ı bir kerede görünce image/container/build/run kavramları karıştı, tek satırdan başlayıp ekleyerek gidince oturdu; kütüphanelerin docker run'da indiğini sandım (build'de iniyor); down + up sonrası Flyway'in neden "up to date" dediğini bilemedim (volume silinmiyor); SQL 1045'te COUNT koşulunu yine WHERE'e yazdım (HAVING olmalıydı)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 62 — 21.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Docker kurdum; image = kalıp (class), container = çalışan kopya (nesne), container silinince image ve volume kalır, aynı volume ile kurulan yeni container'da veri geri gelir (Flyway "up to date", 0 migration); -p 5433:5432 = benim 5433'üm container'ın 5432'si, aynı dış port iki kez açılamaz ("port is already allocated"); randevu-api'yi ${DB_URL:...} ile container'daki Postgres'e bağladım, boş DB'de Flyway V1–V5'i kurdu; ilk ağaç problemi LC 104: çocuklara sor, büyüğünü al, 1 ekle, null'da 0
- Ne takıldı: DB kapalıyken 200 geleceğini sandım, 30 sn bekleyip 401 geldi (hata /error'a yönlendi, /error'a kural yoktu → anyRequest().authenticated()) → /error'u permitAll yaptım, artık 500; ${DB_URL:varsayılan}'ı DB çökünce devreye giren yedek sandım (sadece açılışta, değişken yoksa kullanılır); ağaçta derinlik ile yüksekliği karıştırdım, ilk denemede özyinelemeyi anlamadım, 20'nin örneğini adım adım izleyince oturdu; SQL 1141'de user_id yerine tarihi saydım, user_id'ye göre grupladım, tarih filtresini HAVING'e yazdım, 30 günü 31 aldım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 61 — 20.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): Hafta 10 sınavı 79.75 (B tahmin bölümü 34/35): status tahminleri, kural sırası, Flyway checksum / validate, N-N PK + FK hataları oturmuş; güvenlik kararını controller değil filtre veriyor, kural yazılmamış istek anyRequest().authenticated()'a düşer ve giriş yapan herkese açık olur; BCrypt geri çözülmez, gelen şifre aynı tuzla tekrar hash'lenip kıyaslanır; JWT'de DB'ye bakılmadığı için silinen kullanıcının token'ı süresi dolana kadar çalışır
- Ne takıldı: C4 service metodunu kuramadım (404 kontrolleri, ServiceItem'ı bulup eklemek, save); migration'da tablo adını appointment yazdım (appointments); token yokken 403 dedim (401); en hızlı testi D sandım (M)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 60 — 20.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Kullanıcıları koddan users tablosuna taşıdım (Flyway V5, BCrypt hash'li seed, AppUser entity + findByUsername, UserDetailsService'i lambda ile tablodan besledim; User = Spring'in sınıfı, user = PostgreSQL ayrılmış kelime); JWT = header.payload.signature, ilk iki parça Base64 ve herkes okuyabiliyor (payload'a şifre konmaz), imza gizli anahtarla (JWT_SECRET ortam değişkeni, en az 32 bayt) atılıyor, payload değişirse imza tutmuyor → 401; POST /auth/login: AuthenticationManager (DaoAuthenticationProvider + BCrypt) → TokenService (sub/iat/exp/roles) → token, yanlış şifre ve olmayan kullanıcı aynı 401 mesajını alıyor (BadCredentialsException controller içinde fırladığı için advice yakalıyor), bileti oauth2ResourceServer + JwtAuthenticationConverter (roles alanı) kontrol ediyor; @WebMvcTest repository yüklemediği için SecurityConfig'in ihtiyacı olan AppUserRepository'yi @MockitoBean ile verdim + LC 1669 önce iki düğümü bul sonra bağla, SQL JOIN + GROUP BY + HAVING SUM
- Ne takıldı: Sahte rollü bilette 403 bekledim (imza tutmayınca bilet yok sayılıyor → 401); bozuk biletle herkese açık GET'in 200 döneceğini sandım (filtre kurallardan önce reddediyor → 401); D2'de eksik bean için ne ekleyeceğimi ilk anda bulamadım, AuthControllerTest'i atladım (test konularından sıkıldım); LC 1669'da while (cur2 != null) ile null'a düştüm, cur3'ü bağlantıyı değiştirdikten sonra aradım ve bir düğüm geride kaldım
- Commit: evet
- Enerji/motivasyon (1-5): 2

### Gün 59 — 19.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Kimlik doğrulama (sen kimsin?) / yetkilendirme (iznin var mı?) farkı, 401 = tanımıyorum, 403 = tanıyorum ama izin yok, anonim istek önce hep 401 alıyor; Spring Security filtreleri controller'dan önce çalışıyor, reddedilen istek controller'a ve advice'a ulaşmıyor (gövde boş), HTTP Basic = her istekte Base64 (şifreleme değil); SecurityFilterChain'de kurallar yukarıdan aşağı, ilk eşleşen kazanır (sıra hatasında Spring uyarmıyor), csrf kapalı + STATELESS, şifreler BCrypt ile tuzlu hash (kontrolü matches yapıyor), testte @Import(SecurityConfig.class) + @WithMockUser + LC 2 dummy + cur ile liste kurma, SQL GROUP BY + ORDER BY DESC + LIMIT 1
- Ne takıldı: Yeni konuda ticket planı yapamadım (plan hazır verilmeliydi); UserDetailsService bean'i yokken "generated password" çıktığını bilmiyordum; BCrypt'te matches'ın aynı tuzla tekrar hash'lediğini bilmeden false dedim; anonim istekte 401 yerine 403 bekledim (C2, C5); LC 2'de yeni düğümü nasıl oluşturup listeye ekleyeceğimi (dummy + cur) bilmiyordum
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 58 — 19.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): @DataJpaTest ile sadece veri katmanını (entity + repository + DB + Flyway) açıp repository'yi gerçek PostgreSQL'de test ettim; H2 yerine @AutoConfigureTestDatabase(replace = NONE), ayrı randevu_test veritabanı ve @ActiveProfiles("test") + application-test.properties ile sadece URL'yi değiştirdim (eski veriler sayıları bozmasın); her test sonunda rollback olduğu için tablolar boş kalıyor, Flyway ise boş DB'yi V1'den V4'e sıfırdan kurdu (ikinci çalıştırmada "up to date"); exists / OrderBy sıralama / UNIQUE ihlali → DataIntegrityViolationException / seed sayısı / N-N'in barber_services'e yazıldığını test ettim; em.flush() + em.clear() olmadan findById veritabanına değil hafızaya bakıyor (clear'sız test yeşil ama SELECT yok); metot adını Desc yapınca sadece repository testi yakaladı + LC 24 dummy + prev/first/second ile 3 bağlantı (second.next en son), SQL NOT IN içinde alt sorgu
- Ne takıldı: B2'de liste boyutu kontrolünü unuttum (başka berberin randevusu karışsa yakalanmazdı); B5'te yeniden okumadan assert'leri eski nesneye (b) yazdım, clear'sız testin yeşil kalmasının sebebini tahmin edemedim; LC 24'te prev'i ilerletmedim ve döngü koşulunu hiç değişmeyen cur'a bağladım (time limit); SQL 607'de RED'in id'sini 1 diye sabit yazmaya ve Orders ile gruplamaya kalktım (hiç satışı olmayanlar kaybolurdu)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Ek oturum: N-N — 18.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): N-N'de iki taraf da "çok" olduğu için kolon hiçbir tabloya sığmaz → ara tablo barber_services (sadece 2 FK, PRIMARY KEY (barber_id, service_id) ile aynı eşleşme iki kez olmaz); V3 (services + barber_services) ve V4 (INSERT ile başlangıç verisi) migration'larını kendim yazdım, @ManyToMany + @JoinTable ile Barber'a Set<ServiceItem> bağladım (tek yönlü, Service adı @Service ile çakıştığı için ServiceItem); PUT /barbers/{id}/services/{sid} → 204 (idempotent, ikinci atama da 204), GET liste, berber/hizmet yoksa 404; GET /barbers'ta N+1'i gördüm (1 liste sorgusu + her berber için 1 sorgu, LAZY koleksiyon → 100 berberde 101 sorgu)
- Ne takıldı: barber_services kolonlarında tipi (integer) yazmayı unuttum, ikili için UNIQUE yazdım (satırın kimliği olduğu için PRIMARY KEY olmalı); INSERT'te kolon listesini yazmayınca değerin id'ye gideceğini bilmedim (INSERT INTO services (name) ...); psql'de "ı" harfi WIN1252 hatası verdi (PGCLIENTENCODING=UTF8); ServiceItem'da id'yi int yaptım (Integer tercih edilir); plan aşamasını geç saat yüzünden atladım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 57 — 18.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): @WebMvcTest ile sadece web katmanını (controller + advice + JSON + @Valid) açıp service'i @MockitoBean ile Spring'in içine sahte koydum (@Mock Spring'e koymaz); MockMvc ile sunucusuz istek: get/post/delete, contentType + content ile JSON gövde, status()/jsonPath("$.alan")/header() kontrolleri, thenThrow ile advice'ın 404/409'unu, verify(never()) + anyInt() ile 400'de service'in hiç çağrılmadığını test ettim; advice'ı ya da @Valid'i silince testlerin yakaladığını gördüm + LC 86 iki boş kutulu zincir (küçükler / diğerleri) birleştirme, SQL iç sorguyu FROM (...) t içinde kullanma
- Ne takıldı: @Autowired'ı AutoWired, adresi /appointment yazdım; başarılı cevapta (200/204) $.status aradım (sadece hata cevabında var); isFound()'u 200 sandım (302); advice yokken 500 bekledim, testte ServletException çıktı (MockMvc'de Tomcat yok); senaryosuz mock'un null döndürdüğünü ve testte id'nin null olduğunu kaçırdım; LC 86'da x'i düğüm sandım, small/big'i boş kutular yerine head'den başlattım (time limit); SQL'de GROUP BY + MAX her satırı ayrı verdi, iç sorguyu SELECT'e koydum
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Ek oturum: Flyway — 18.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): Flyway = şema için git: db/migration/V1__init.sql (V + numara + __ + ad), açılışta flyway_schema_history defterine bakıp çalışmamış V'leri sırayla çalıştırır; V1'de önce barbers sonra appointments (FK barbers(id)'yi istiyor); dolu veritabanına baseline-on-migrate=true ile geçiş, ddl-auto=validate ile Hibernate tablo yapmaz sadece kontrol eder; yeni kolon = entity alanı + yeni V dosyası birlikte (V2 phone), çalışmış dosya değişirse checksum hatası → değişiklik için yeni V3
- Ne takıldı: psql'de sorguyu tırnaksız argüman olarak verdim (psql -c "..." gerekiyordu); sadece entity'ye alan eklenince validate'in "missing column [phone]" ile uygulamayı açmadığını gördüm; kolon tipi değiştirmede TYPE kelimesini bilmedim (ALTER COLUMN phone TYPE VARCHAR(30))
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 56 — 17.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Mockito ile service'i DB'siz test ettim (@Mock sahte repo, @InjectMocks service, when/thenReturn senaryo, not yoksa Optional.empty/false/null); verify ile "çağrıldı mı / never() hiç çağrılmadı mı" (void delete ve "saat doluysa kaydetme" böyle test edilir); kodu bozup testlerin yakaladığını gördüm + LC 328 tek/çift zincir (evenHead), SQL UPPER/LOWER/LEFT/SUBSTRING/||
- Ne takıldı: when'in neyi test ettiğini ilk başta anlamadım (mock = service'e verilen girdi, test edilen service'in kararı); B2'de berber notunu unuttum (boş Optional → BarberNotFound) ve sınıfı exception nesnesiyle assertEquals yaptım; B1'de verify'ı yanlış repo'ya yazdım; kullanılmayan when'in UnnecessaryStubbingException verdiğini bilmiyordum
- Commit: evet
- Enerji/motivasyon (1-5): 2

### Gün 55 — 17.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Hafta 9 sınavı 86.75 (en iyi not): JPA ile iki tablolu API'yi (1-N, join fetch + sayfalama, 404/409/400) sıfırdan yazdım; save'den önce id null olur, o yüzden Integer; join fetch yazarı aynı sorguda yükleyip alanı doldurur, düz join doldurmaz + baştan k. / sondan k. düğüm, WHERE id % 2 = 1
- Ne takıldı: GlobalExceptionHandler'a @RestControllerAdvice'ı unuttum (6 kontrol 500/Spring 400 döndü, geçen hafta da tek annotation hatası); handler'ı olmayan hatalar 500 (sort=price, unique ihlali), psql'de olmayan yazar id'si FK yüzünden reddedilir; JPQL'i SQL'e çevirirken tablo yerine sınıf adı yazdım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün X — tarih
- Süre: _ saat
- Ne öğrendim (3 madde):
- Ne takıldı:
- Commit: evet/hayır
- Enerji/motivasyon (1-5):
```

<!-- günlük kayıtlar buraya -->
### Gün 1 — 01.10.2026
- Süre: 5 saat
- Ne öğrendim (3 madde): java nasıl çalışır, değişkenler ve tipler, operatörler ve kullanıcıdan girdi almak
- Ne takıldı: double/int dönüşümleri ve hesaplamaları, 
- Commit: evet
- Enerji/motivasyon (1-5):2

### Gün 2 - 02.10.2026 - 04.10.2026
- Süre: 8 saat
- Ne öğrendim (3 madde): if/else, switch, loops
- Ne takıldı: döngü sınırları, kodun hangi bloğa ait olması gerektiği
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 3 — 05.10.2026
- Süre: 6 saat
- Ne öğrendim (3 madde): metotlar, pass-by-value
- Ne takıldı: pass-by-value, metoda giden nesneler
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 4 — 06.10.2026
- Süre: 5 saat
- Ne öğrendim (3 madde): arrays
- Ne takıldı: -
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 5 — 07.10.2026
- Süre: 7 saat
- Ne öğrendim (3 madde): Strings
- Ne takıldı: -
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 6 — 08.10.2026 - 13.10.2026
- Süre: 6 saat
- Ne öğrendim (3 madde): classes, objects and constructors
- Ne takıldı: -
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 7 — 14.10.2026
- Süre: 6 saat
- Ne öğrendim (3 madde): encapsulation, static and getter/setter
- Ne takıldı: if(metot())'un metodu çalıştırdığını ve while(true) kalıbını bilmiyordum.
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 8 — 15.10.2026 - 16.10.2026
- Süre: 6 saat
- Ne öğrendim (3 madde): inheritance
- Ne takıldı:  - transfer neden CheckingAccount'ın withdraw'ını çağırdı (dynamic dispatch)
    - A1'de içteki while döngülerinin sınırı yoktu
    - A2'de i bir turda iki kez arttı
    - Isınmada private'ın class seviyesinde olması ve local değişkenin varsayılan değeri
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 9 — tarih 16.10.2026
- Süre: 6 saat
- Ne öğrendim (3 madde): referans tipi/nesne tipi, downcast + ClassCastException, String.format
- Ne takıldı: -
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 10 — 17.10.2026
- Süre: 5 saat
- Ne öğrendim (3 madde): abstract class, interface
- Ne takıldı: algoritma kurarken boolean flag aklıma gelmedi
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 11 — 17.10.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): -
- Ne takıldı: char
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 12 — 19.10.2026
- Süre: 8 saat
- Ne öğrendim (3 madde): equals/hashCode
- Ne takıldı: HashSet, returnBook mantığı
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 13 — 20.10.2026
- Süre: 6 saat
- Ne öğrendim (3 madde): exceptions
- Ne takıldı: exceptions
- Commit: evet
- Enerji/motivasyon (1-5): 2

### Gün 14 — 22.10.2026
- Süre: 5 saat
- Ne öğrendim (3 madde): ArrayList
- Ne takıldı: Pascal üçgeni
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 15 — 23.10.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): HashMap, HashSet, TwoSum
- Ne takıldı: index ile değer karıştırıldı
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 16 — 25.10.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): generics, sorting
- Ne takıldı: compareTo'da başlık aynı çıkınca ISBN'e bakma kısmı ve getAllBooks(Comparator)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 17 — 25.10.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): for-each'in arkasındaki iterator, CME'nin sebebi, it.remove(), Iterable ile kendi class'ını for-each' açmak
- Ne takıldı: döngü başına bir next() 
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 18 — 26.10.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Comparator, compare, Iterator
- Ne takıldı: Comparator, compare
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 19 — 27.10.2026
- Süre: 6 saat
- Ne öğrendim (3 madde): lambda / functional interface, Predicate-Function-Consumer-Supplier, method reference
- Ne takıldı: condition.test sadece true/false döndürür; kopyadan silince asıl liste değişmez
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 20 — 28.10.2026
- Süre: 6 saat
- Ne öğrendim (3 madde): stream zinciri (filter/map/sorted/limit → toList/count/anyMatch), mapToInt/mapToDouble ile toplam, groupingBy + counting/summingDouble ve TreeMap ile sıralı map
- Ne takıldı: map() ile nesneyi bir alanına çevirince nesnenin kendisi kayboluyor (groupingBy ve top'ta); sayma dizisinde döngüyü değerler yerine index'e göre kurdum (0'a kadar indi, 500'den başlamadı)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 21 — 29.10.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Optional (findFirst/max döndürür; orElse, map, orElseThrow; boşsa null yerine boş kutu), alanlı enum + return switch ile next(), record (compact constructor ile doğrulama, equals/hashCode/toString hazır, getter adı = alan adı)
- Ne takıldı: compact constructor'a () yazdım ve metodu constructor'ın içine koydum; Optional'da orElseThrow'u equals'tan sonra yazdım (önce kutuyu açmak lazım); toString'de Category.valueOf(description) kullandım; A1'de sum'a sayıyı değil sayacı ekledim
- Commit: evet
- Enerji/motivasyon (1-5): 2

### Gün 22 — 30.10.2026
- Süre: 4 saat
- Ne öğrendim (3 madde):  LocalDate (of/parse, plusDays yeni tarih döndürür, ChronoUnit.DAYS.between, YearMonth ile aylık gruplama), Files.write/readAllLines/APPEND ve checked IOException, CSV ile nesne ↔ satır (toCsv / static fromCsv, loadFrom)
- Ne takıldı:  Optional'ı yazdırınca Optional[Bora] çıktığını yine unuttum; valueOf yanlış isimde IllegalArgumentException verir, NoSuchElement değil; DAYS.between'de başlangıç gününü de saydım (63 dedim, 62); Span'de min/max Optional döndürdüğü için orElseThrow gerekiyordu ve parantezi yanlış kapattım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 23 — 31.10.2026
- Süre: 5 saat
- Ne öğrendim (3 madde): Maven (pom.xml/GAV, standart klasör yapısı src/main/java, clean package → target'ta jar, mainClass ile java -jar, mvnw wrapper); main(String[] args) ile komut satırı uygulaması (String switch, tırnaklı argüman, YearMonth atDay/atEndOfMonth); GitHub için Markdown README (kod blokları, liste maddeleri)
- Ne takıldı: DERS'teki "FILE : Path" gösterimini olduğu gibi yazdım (önce tip, sonra isim); değişkeni if/else'in içinde tanımladım, switch göremedi; case'lere String için tırnak koymadım; add'de args indekslerini bir kaydırdım (Category.valueOf("Coffee")); switch içindeki return bütün metottan çıkıyor, switch'i değişkene atamak gerekti; substring'de dizinin length'ini kullandım; ısınmada Optional yazdırma (3. kez) ve valueOf → IAE yine karıştı
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 24 — 01.11.2026
- Süre: 5 saat
- Ne öğrendim (3 madde): Hafta 4 mini sınavı (record + enum + stream + Optional + dosya I/O ile Antrenman Günlüğü); Comparator zinciri comparing(...).reversed().thenComparing(Comparator.naturalOrder()) ve map::get yerine (String w) -> map.get(w) yazma sebebi; thread temelleri (start = yeni thread, run = aynı thread, join = bekle), count++ race condition, synchronized ve AtomicInteger
- Ne takıldı: Optional yazdırmayı 4. kez karıştırdım ([Optional]Ada yazdım, doğrusu Optional[Ada]; b.orElse("none") patlamaz, "none" verir); LocalDate'i 31.01.2026 diye yazdım (doğrusu 2026-01-31), record'un toString formatını ve ordinal'ı bilmiyordum; Consumer ile Function'ı karıştırdım; longest()'ta max'ın zaten Optional döndürdüğünü görmeyip orElseThrow ile açtım; activeDays'de tarih yerine Workout saydım; Exam3'te if koşulu ters, while 'to' gününü dışarıda bıraktı; ThreadDemo'da run() çağrısının main'de çalıştığını bilemedim
- Commit: evet
- Enerji/motivasyon (1-5): 2

### Gün 25 — 02.11.2026
- Süre: 5 saat
- Ne öğrendim (3 madde): Exception tekrarı (checked = extends Exception, throws ya da catch zorunlu; catch sırası; finally her zaman çalışır; yakalanmayan exception çağırana gider; catch'te yakalayıp kendi exception'ına çevirme); List dönüş değerleri ve add(i, x)'in araya sokup kaydırması; iki pointer: LC 905 (soldan tek, sağdan çift arayıp yer değiştirme) ve LC 88 (sondan doldurma, büyük olanı k'ya yazma)
- Ne takıldı: Optional yazdırmayı 5. kez karıştırdım (Optional[Ada]), LocalDate'i 2026.03.05 yazdım (doğrusu 2026-03-05), record toString'i bilemedim (Point[x=1, y=2]); add(i, x)'i boşluklu kutuya yazmak sandım; List.of'a add'in UnsupportedOperationException fırlattığını kaçırdım; removeIf'in boolean döndürdüğünü ve catch'ten fırlayan exception'ın programı durdurduğunu gözden kaçırdım; Playlist'te removeIf hepsini sildi, indexOf sonuncuyu buldu, yanlış exception'ı yakaladım; LC 88 iki pointer versiyonunda pointer'ları m-1 / n-1 yerine m / n'den başlattım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 26 — 03.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): Map dönüş değerleri ve yazdırma formatı ({k=v}), HashMap/LinkedHashMap/TreeMap sıra farkı, getOrDefault ile sayma; entrySet ile gezme (getKey/getValue), "key yoksa boş liste koy, sonra ekle" gruplama kalıbı ve map'i ters çevirme (sayı → isimler); iki seti contains ile karşılaştırarak kesişim/fark, elle equals + hashCode (Seat), LC 88 iki pointer'ı notsuz yeniden yazdım. 11.11'de algoritmalar: LC 219 (sayı → son görüldüğü index map'i) ve LC 290 (iki yönlü map: harf → kelime + kelime → harf)
- Ne takıldı: record toString'i yine (Item(pen, 4) yazdım, doğrusu Item[name=pen, qty=4]), Optional.map sonucunun yine Optional olduğunu kaçırdım, LocalDate'te günü 3 yazdım (03); Map'i [[k, v]] diye yazdım, TreeMap'in sırasının garanti olduğunu kaçırdım; visitsPerPerson'da yine groupingBy'dan önce map yaptım; onlyIn'i tek Visit koşuluyla çözmeye çalıştım; peopleByVisitCount'ta containsKey'e isim verdim (key sayıydı); Venue'da booked.add'i unuttum. LC 290'da put'u kontrolden önce yaptım (kontrol hep geçti), kelime sayısı yerine s.length() kullandım, iki if'i iç içe yazdım (ikisinin aynı anda tutması gerekti)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 27 — 12.11.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Generic class ve metot yazma (Pair<A, B>, static <A, B> Pair<B, A> swap, topN ile Comparator<T> parametresi); compareTo'da önce tarihe (due.compareTo), eşitse başlığa bakma kalıbı, reversed()'ın kendinden önceki zincirin tamamını çevirmesi, TreeSet'in compare == 0 olan elemanı eklememesi; gezerken Iterator + it.remove() ile silme (for-each içinde list.remove → CME), LC 1051 (sıralı kopya ile karşılaştırma) ve LC 1337 (Integer[] index dizisini comparator ile sıralama)
- Ne takıldı: TreeMap'in key'leri alfabetik sıraladığını ve keySet()'in köşeli parantezle yazıldığını kaçırdım; record toString'i P9'da yine normal parantezle yazdım (doğrusu Score[name=b, pts=9]); TreeSet'in içine String yerine uzunlukları yazdım; stream'de yine sorted'dan önce map yaptım; add'de contains ile bütün record'u karşılaştırdım (sadece başlığa bakmalıydım), TreeMap'e reverseOrder vermeyi unuttum, byPriority'de .toList() eksikti, metot adını yanlış yazdım (removeOverDue); LC 1337'de diziye index yerine 1 sayısını yazdım ve aynı satırı tekrar tekrar seçtim
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 28 — 12.11.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): Lambda döndüren metotlar yazmayı öğrendim (Filters.minTotal → o -> o.total() >= min, label() → Function); Function'ı bir eleman üzerinde çalıştırmak için apply(o) çağrılır, toString çağırırsam lambda'nın kendisi yazılır. Stream'de her adımdan sonra elimdeki tipi düşünmek: filter/sorted önce, map en sonda, distinct ve sorted da map'ten sonra isimler üzerinde; groupingBy + counting / summingInt'i TreeMap ile kullandım, mapToInt + sum ile toplam aldım ve aynı toplamı for-each ile de yazdım. String algoritmaları: LC 557 (split + StringBuilder.reverse + trim) ve LC 1859 (son karakteri parseInt ile sayıya çevirip TreeMap'e sırayla koyma)
- Ne takıldı:  List'i yine normal parantezle yazdım (doğrusu [City[...], ...], List.of(2) → [2], values() → [[1, 3], [2]]); stream'in kaynak listeyi değiştirdiğini sandım (P4); bitiş adımı olmadan filter'ın çalışacağını sandım (P6, sadece "end" çıkar); lambda döndüren metotları ilk başta nasıl yazacağımı bilemedim; label()'da apply yerine toString çağırdım; customersWhoBought'ta distinct'i map'ten önce yaptım (Order'lar üzerinde çalıştı) ve sorted'ı unuttum; LC 557'de charAt'e atama yapmaya çalıştım (String değişmez) ve sonda fazladan boşluk kaldı
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 29 — 13.11.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Tarih aralığına iki ucu dahil etmek için !start.isAfter(day) && !end.isBefore(day) kalıbı; isBefore ve isAfter aynı günde false döner. Enum'a field + constructor ekleyip (BikeType günlük fiyat), record'u CSV'ye çevirmek ve geri okumak (split(";"), valueOf, LocalDate.parse), Files.write / readAllLines ile kaydedip yükleme ve boş satırları isBlank() ile atlama. Algoritmalar: LC 1436 (başlangıç şehirlerini toplayıp listede olmayan bitişi bulma; HashSet ile O(1) contains) ve LC 1903 (sondan başlayıp ilk tek rakama kadar kesme).
- Ne takıldı: Bitiş adımı olmayan stream'in çalışacağını yine sandım (S2'de map satırlarını yazdım; dünkü P6 ile aynı hata); Optional.map(String::length) sonucunu Optional[3] yerine Optional[Ada] yazdım, a.get() + b.isPresent() sonucunda false'u unuttum (Adafalse); olmayan dosyayı okumanın NoSuchFileException fırlatacağını kaçırdım; boş iterator'da next()'in NoSuchElementException olduğunu bilmedim; toCsv'de type alanını unuttum, activeOn'da uç günleri dışarıda bıraktım (isBefore / isAfter), loadFrom'da boş satırları atlamadım.
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 30 — 14.11.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Notsuz Maven projesi kurdum (inventory-cli): enum'a field + metot (IN(1)/OUT(-1), signed), compact constructor ile record doğrulama, checked custom exception (InsufficientStockException) ve throws; stoğu ayrı tutmadan hareketlerden hesaplama (filter + mapToInt + sum), groupingBy + summingInt'i TreeMap ile kullanma, TreeMap'in entrySet'inde for-each dönüp en büyüğü bulma (sadece > ile güncelleyince eşitlikte alfabetik ilk kalıyor), iki ucu dahil tarih aralığı; Files.write'a satır listesi verip tek seferde üzerine yazma, Files.exists ile olmayan dosyayı boş envanter sayma
- Ne takıldı: Bitiş adımı olmayan stream'in exception fırlattığını sandım (hiç çalışmıyor); Optional.map sonucunu yine Optional'sız yazdım (doğrusu Optional[JAVA]); split dizisinde AIOOBE ve LocalDate.parse'ta DateTimeParseException'ı bilmedim; add'de stoğu stockOf ile hesaplayacağımı göremedim ve movements.add'i unuttum; topSeller'da map'ten en büyüğü seçmeyi ve map üzerinde for-each'i hatırlamadım; saveTo'da Files.write'a tek String verdim ve APPEND kullandım (her kayıtta
  satırlar çoğalırdı); loadFrom'u static yapmadım ve dosya var mı kontrolü koymadım; lowStock'ta
  yine distinct'i unuttum (Gün 28 ile aynı hata)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 31 — 15.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde):  Kapı sınavı 72.5/100 (algoritma 20/20, B6 stream/Optional tam); map'te olmayan key'e get → null, üstünde metot çağırınca NPE → yazacaksam putIfAbsent, sadece okuyacaksam getOrDefault; içerideki listeyi döndürmek yerine stream().sorted().toList() ile sıralı ve değiştirilemez kopya döndürmek, groupingBy'a TreeMap::new verip enum sırası almak, HashMap'te eşitlik için önce key'leri sıralayıp öyle dönmek
- Ne takıldı: School'da map'lere başlangıç değeri koymadım (her ilk kayıt NPE); spec'teki "alfabetik / boş liste / değiştirilemez" şartlarını atladım; checked exception'ı RuntimeException'dan türettim; Optional.of(null) NPE (doğrusu ofNullable); lambda'da dış değişkene atamanın sebebini yine List.of sandım (effectively final); metoda gelen dizi referansını yeniden atamanın dışarıyı etkilemediğini kaçırdım; println(metot()) dönüş değerini yazmayı unuttum
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 32 — 16.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): PostgreSQL 18 kurulumu (psql, PATH, pgpass, port değiştirme) ve ilk tabloyu yazmak: IDENTITY primary key, NOT NULL, DEFAULT, NUMERIC para tipi; INSERT'te yazılmayan kolona DEFAULT ya da NULL gelmesi; WHERE ile IN / BETWEEN (iki uç dahil) / ILIKE, NULL'un üç değerli mantığı (= NULL asla true değil, <> NULL satırları da eler → OR IS NULL), COALESCE ile NULL yerine varsayılan değer; ORDER BY birden çok kolon, LIMIT + OFFSET ile sayfalama, DISTINCT; çalışma sırası FROM → WHERE → SELECT → ORDER BY (alias WHERE'de yok, ORDER BY'da var)
- Ne takıldı: Metinlere çift tırnak yazdım (çift tırnak kolon adı demek) ve tarihleri tırnaksız yazdım (2026-11-01 çıkarma işlemi olarak okunuyor); COALESCE'i ve OFFSET ile sayfalamayı kendim kuramadım; Q13'te ucuzdan pahalıya yerine DESC kullandım; LeetCode 595'te "or" ve "at least" yerine AND ve > yazdım; ısınmada lambda içinde dış değişkeni değiştirmenin hatasını yine açıklayamadım (effectively final), checked exception'ın throw ile fırlatılamayacağını sandım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 33 — 17.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): 1. COUNT(*) bütün satırları sayar, COUNT(kolon) ve AVG NULL'ları atlar (puanlar 5 ve NULL ise ortalama 5.0 çıkar)
    2. GROUP BY ile gruplara göre özet çıkarmayı ve HAVING ile grupları filtrelemeyi öğrendim; sıra: WHERE → GROUP BY → HAVING → SELECT → ORDER BY
    3. UPDATE ... SET a = ..., b = ... WHERE ... ve DELETE; WHERE'siz yazılırsa bütün tabloyu etkiler
- Ne takıldı: Q10'da SUM'ı WHERE'e yazdım, HAVING olmalıydı. Effectively final kuralını anladım ama düzeltmeyi (değeri ikinci bir değişkene kopyalamak) bilemedim. LC 1890'da TIMESTAMP kolonunda > '2019-12-31' 31 Aralık'ın saatli kayıtlarını da aldı, doğrusu >= '2020-01-01'
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 34 — 18.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): 1. Kısıtlar: PRIMARY KEY, NOT NULL, UNIQUE, CHECK, DEFAULT ve FOREIGN KEY (REFERENCES); FK olmayan id'yi yazdırmaz, başka satırın gösterdiği satırı sildirmez. CHECK, NULL'u geçirir
  2. JOIN eşi olan satırları, LEFT JOIN soldaki tüm satırları getirir; "hiç olmayanlar" için LEFT JOIN + IS NULL, "sıfırlar dahil sayı" için COUNT(sağ.id), sağ tablonun koşulu ON'a yazılır
  3. ER: 1-N ilişkide FK "çok" tarafına konur, N-N ilişki için ara tablo gerekir (loans, order_items)
- Ne takıldı: schema.sql'de CREATE TABLE'ların sonuna ; koymadım, ilk denemede tabloları ters sırayla oluşturdum (önce gösterilen tablo oluşturulmalı). K7'de kitabı olmayan yazarın da silinemeyeceğini sandım. J11'de her satırın kendi değerini SUM ile toplamaya çalıştım. İkinci sıralamayı A→Z yerine DESC yazdım. Her yerde LEFT JOIN kullandım, düz JOIN yeterdi
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 35 — 19.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde):  1. Subquery: scalar subquery (>, = ile), IN ile liste, NOT EXISTS ile "hiç olmayan"; NOT IN listesinde NULL varsa hiç satır gelmez. Correlated subquery dıştaki satırı kullanır, her satır için tekrar çalışır (kendi yazarının ortalaması/en yenisi). WITH ile ara sonuca isim verilir
  2. Normalizasyon: bir bilgi tek yerde tutulur, tekrar güncelleme/ekleme/silme anomalisine yol açar; başka bir şeye ait kolon kendi tablosuna taşınıp id ile bağlanır (1NF/2NF/3NF). Index: Seq Scan → Index Scan, her kolon için ayrı index gerekir, PK/UNIQUE otomatik açılır, FK açılmaz
  3. Transaction: BEGIN ... COMMIT/ROLLBACK, içeride bir hata olursa hepsi geri alınır; BEGIN yoksa her komut ayrı çalışır ve veri tutarsız kalabilir. ACID
- Ne takıldı: INNER JOIN'in NULL departmanlı satırı da getirdiğini sandım. HashMap'te olmayan key'i int'e atamanın NPE verdiğini bilmiyordum. Q5'te id'yi title ile karşılaştırdım, Q7'de CTE içine ; koydum, Q8'de correlated koşulu id üzerinden kurdum (author_id olmalıydı), Q10'da books köprüsünü kuramadım. BEGIN olmadan INSERT'in de duracağını sandım. Normalizasyonda öğrenci ve not tablolarını ilk seferde unuttum. 176'da boş sonuç yerine NULL için MAX gerektiğini, 570'te GROUP BY'ın subquery içine gitmesi gerektiğini yardımla buldum
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 36 — 20.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): 1. JDBC: driver Maven ile eklenir (fat jar için shade), DriverManager.getConnection ile bağlantı try-with-resources içinde açılır, şifre koda değil ortam değişkenine (System.getenv) yazılır
  2. PreparedStatement: değerler ? ile ayrı gönderilir, + ile string birleştirmek SQL injection'a açar (x' OR '1'='1 bütün satırları getirir). SELECT → executeQuery + while (rs.next()), INSERT/UPDATE → executeUpdate (int döner). DATE için setObject / getObject(c, LocalDate.class), enum için name() / valueOf
  3. Java'dan transaction: setAutoCommit(false) → işler → commit, catch'te rollback + throw e. Autocommit açıkken patlayan işlemden önceki satırlar kalır. Repository pattern: SQL tek sınıfta, CLI sadece save/findAll çağırır. Çok kolonlu UNIQUE ile çift kayıt engellenir
- Ne takıldı: DATE ve NUMERIC kolonlarına setString ile yazdım. getObject sonucunu (LocalDate) ve (Category) ile cast ettim; cast'in tip çevirmediğini, getObject'e tip vermek ve valueOf kullanmak gerektiğini öğrendim. findByMonth'ta ORDER BY'ı, saveAll'da return'ü unuttum. URL'yi jdbc:: yazdım, list sonucu yazdırmıyordu, kodu değiştirip yeniden derlemeden eski jar'ı çalıştırdım. NOT IN + NULL düzeltmesini hâlâ hatırlamadım. 1661'de self join'in ON kısmını kuramadım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 37 — 21.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): 1. LEFT JOIN'de sağ tabloya koşul ON'a yazılır (ON ... AND o.status = 'PAID'); WHERE'e yazılırsa sıfırlı satırlar düşer ve sorgu INNER JOIN gibi davranır. JOIN sadece kendine birleştirme değil, iki tabloyu eşleşen satırlarla birleştirir; self join bunun özel hali
  2. "Hiç satılmamış da 0 ile görünsün": önce CTE'de sadece istenen satışları topla, sonra ana tabloyu bu CTE'ye LEFT JOIN'le ve COALESCE(x, 0) kullan. DESC sıralamada NULL en üste çıkar, ORDER BY'da COALESCE'li takma adı kullanmak gerekir. Ortalama ile karşılaştırma WHERE'de AVG ile olmaz, (SELECT AVG(total) FROM cte) ile yapılır
  3. JDBC: DELETE/UPDATE için executeUpdate kullanılır ve etkilenen satır sayısını döner; enum setString(e.name()) ile gönderilir. PostgreSQL'de INTEGER / INTEGER tam sayı bölmesidir, ::numeric gerekir; payda 0 olabilecekse NULLIF(payda, 0)
- Ne takıldı: Hafta 6 sınavından 60 aldım. "Satış = PAID" şartını Q5, Q7, Q8, Q9 ve Q10'da uygulamadım. LEFT JOIN + WHERE'in hata verdiğini sandım. COUNT(*)'ın LEFT JOIN'deki boş satırı da saydığını (Can = 1) ve boş tabloda SUM'ın NULL döndüğünü kaçırdım. Transaction'da hatadan sonraki komutların reddedildiğini, COMMIT'in ROLLBACK'e döndüğünü ve BEGIN dışındaki UPDATE'in kalıcı olduğunu kaçırdım. catch'te throw e olmayınca metodun hata fırlatmadan yanlış sayı döndüğünü bilmiyordum. D'de enum'u setObject ile gönderdim, kolon adını date yazdım (spent_on olmalıydı), DELETE için executeQuery kullandım, replaceMonth'ta DELETE'i hiç çalıştırmadım. 1251'de tam sayı bölmesine ve gizli testteki units = 0 durumuna takıldım. NOT IN + NULL sorusunu bu sefer doğru yaptım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 38 — 23.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): 1. HTTP: istemci istek gönderir (metod + adres + header + body), sunucu cevap verir (durum kodu + header + body). GET oku, POST ekle, DELETE sil; 200 tamam, 201 eklendi, 404 yok, 401 kimlik yok, 403 izin yok. DELETE idempotent, POST değil. Content-Type yanlışsa sunucu veriyi bozuk okur
  2. Java'dan istek: HttpRequest ile hazırla, http.send ile gönder, statusCode'a bakıp karar ver (send 404'te exception atmaz). Jackson ile JSON → nesne (readValue, liste için TypeReference) ve nesne → JSON (writeValueAsString)
  3. Stack (ArrayDeque: push/pop/peek): en son giren ilk çıkar, parantez kontrolü buna dayanır. CROSS JOIN ile bütün kombinasyonlar, sonra LEFT JOIN + COUNT(kolon) ile 0'lar da görünür
- Ne takıldı: Dersin ilk anlatımı soyut geldi, adım adım konuşarak ilerleyince oturdu. create metodunu ilk yazışta anlamadan yazdım, satır satır gerçek değerlerle yürütünce anladım. LC 20'de kapatan parantezi kendisiyle karşılaştırdım, eşiyle karşılaştırmam gerekiyordu. Isınmada catch'te yutulan hatanın 0 döndürdüğünü ve COUNT(*)'ın grup başına saydığını yine kaçırdım
- Commit: evet
- Enerji/motivasyon (1-5): 4

### Gün 39 — 24.11.2026
- Süre: 4 saat
- Ne öğrendim (3 madde): 1. REST: URL kaynağın adresi (çoğul isim, fiil yok), metod ne yaptığımı, status nasıl gittiğini söyler. PUT tamamını, PATCH sadece gönderilen alanları değiştirir. 400 istemci hatası, 404 kayıt yok, 405 metod yok, 500 sunucu hatası; POST → 201 + Location, DELETE → 204, boş filtre sonucu 200 [].
    2. JDK HttpServer ile sunucu yazdım: port = bilgisayardaki programın kapı numarası, router isteği metod + yola göre yönlendirir, bir isteğe tek cevap gider (hata gönderince return). Repository veriyi tutar, handler HTTP ile uğraşır. Hatayı yutup sahte değer döndürmek yerine fırlatmak gerekir.
    3. ArrayDeque'de push/peek/pop baş uçta, add son uçta çalışır; boş stack'te peek null döner. SQL'de payda için sabit sayı yerine (SELECT COUNT(*) FROM ...) alt sorgusu.
- Ne takıldı: Port kavramını ilk anlatımda anlamadım. findByUser'da map anahtarını (todo id) userId ile karşılaştırdım. parsePositiveInt'te harfleri contains ile yakalamaya çalıştım, try/catch gerekiyordu. Location'a yeni todo'nun id'si yerine userId yazdım. LC 1047'de add ile push'u karıştırdım. Boş filtre sonucuna 400 dedim, 200 [] olmalı.
- Commit: evet
- Enerji/motivasyon (1-5): 2

### Gün 40 — 25.11.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): - JUnit 5: src/test/java, @Test, hazırla → çalıştır → kontrol et, assertEquals(BEKLENEN, GERÇEK), assertTrue/False/Throws, @BeforeEach ile her test temiz başlar
- Kodu kasten bozup testin kırmızıya döndüğünü görmek; Map.put aynı anahtarda eski değeri ezer
- Hatayı sebebiyle iletmek: throw new IllegalStateException("...", e) — "+ e" değil ", e"
- Ne takıldı: LC 682: komutu operations[i] yerine stack.peek()'ten okudum; D ve + için pop yerine peek gerekiyordu; pop'larken size() küçüldüğü için döngü erken bitti
- SQL: PostgreSQL'de tam sayı bölmesi (2/3*100 = 0) — ::numeric / 100.0; COUNT içine alt sorgu yazılmıyor, grup içinde koşullu sayma için SUM(CASE WHEN ...)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 41 — 26.11.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): - SOLID: S = bir sınıfın değişmek için tek sebebi olmalı; D = somut sınıfa değil interface'e bağlan, nesneyi constructor ile dışarıdan ver (dependency injection, Spring'in kalbi); O/L/I birer cümle
- todo-server'ı interface'e çevirdim: TodoRepository (interface) + InMemoryTodoRepository implements, @Override; handler artık sadece interface'i biliyor, DB'ye geçince sadece main'deki new değişir
- 4 pattern: Strategy (Comparator), Builder (HttpRequest.newBuilder), Factory (List.of, Optional.of), Singleton (main'deki tek repo)
- Ne takıldı:  Interface tipindeki değişkenin arkasında InMemory nesnesinin nasıl durduğunu anlamadım → tip = etiket (ne çağırabilirim), nesne = gerçek kod (ne çalışır)
- LC 844: boş yığında pop (önce isEmpty kontrolü), t döngüsünde s.charAt kopyala-yapıştır hatası, if yerine while yazınca # her şeyi sildi
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 42 — 27.11.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): Ne öğrendim (3 madde):
  1. Postman: method/URL/Params/Body(raw JSON) ile istek, status+header okuma (201 + Location, 400, 204 → 404), collection + {{baseUrl}} değişkeni
  2. Coverage (JaCoCo): testin kodun ne kadarını çalıştırdığını gösterir, %100 ≠ bug yok; double için assertEquals(beklenen, gerçek, delta); @TempDir ile geçici dosya testi
  3. Queue (FIFO: offer/peek/poll) ile kayan pencere (LC 933); SQL'de TO_CHAR(tarih, 'YYYY-MM') + iki farklı SUM(CASE WHEN)
- Ne takıldı: rethrow'da sebebi yine e.getMessage() ile ekledim, doğrusu new XxxException("mesaj", e); boş deque'de peek'in exception attığını sandım (null döner); assertEquals'ta beklenen/gerçek sırası ters; dosya testinde sadece size karşılaştırdım (listeyi karşılaştırmak lazım); LC 933'ün ne istediğini ilk okumada anlamadım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 43 — 28.11.2026
- Süre: 3 saat
- Ne öğrendim (3 madde):
  1. Hafta 7 sınavı 85/100 (A 23, B 17.75, C 44): kapalı kitapta sıfırdan Note uygulaması (record, interface, InMemory repo, service + DI, kendi exception sınıfım, 2 JUnit testi) yazdım; cause'u ilk kez doğru verdim (new IAE("...", e))
  2. Optional.of(null) → NPE patlar, Optional.ofNullable(null) → boş Optional; field'a new yazmazsam null kalır; e.getCause() sarılan eski exception'ı verir
  3. LC 232: iki stack ile kuyruk (in'e push, out boşsa in→out aktar, pop/peek out'tan); SQL 1327: JOIN + ay filtresi + HAVING SUM
- Ne takıldı: Map field'ına new yazmayı unuttum (iki test NPE ile kırmızı); findById'de Optional.of kullandım; B'de: silinen id tekrar kullanılmaz (5), PUT → 405, double x = 7/2 → 3.0 yazılır, boş deque'de peek null döner, pop NoSuchElementException atar; LC 232'de pop tek eleman yerine hepsini siliyordu
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 44 — 30.11.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): a. Spring IoC/DI: new'i artık Spring çağırıyor; @Repository/@RestController etiketli sınıflardan bean yapıyor, constructor parametresini uygun tipte bean ile dolduruyor; önce bağımlılığı (repo), sonra controller'ı oluşturuyor
  b. Spring Boot projesi (start.spring.io, 4.2.0): @SpringBootApplication paketi tarıyor, @GetMapping("/todos") → dönen List'i Jackson otomatik JSON yapıyor; etiket eksikse "required a bean of type ... that could not be found" hatası
  c. Linked list (ListNode, cur = cur.next): LC 876 iki yolla (sayıp n/2 adım; slow/fast tek tur); SQL 1158: LEFT JOIN'de şart ON'a yazılır, COUNT(sütun) NULL'u saymaz
- Ne takıldı: slow/fast while şartında || yazdım, fast null olunca NPE olurdu, && olmalı (önce null kontrolü); SQL 1158'de 2019 şartını WHERE'e koydum (siparişsiz kullanıcı siliniyor) ve COUNT(*) kullandım (siparişsize 1 veriyor)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 45 — 01.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): a. Service katmanı (garson/aşçı/kiler): Controller sadece HTTP, kurallar (boş başlık, userId <= 0) Service'te, veri Repository'de; basit metodlarda service sadece repo'yu çağırır ama düzen hep Controller → Service → Repository
  b. @PathVariable (/todos/5), @RequestParam(required = false) Integer (/todos?userId=2), @RequestBody (JSON → record); ResponseEntity ile status seçmek: ok 200, created 201 + Location, noContent 204, notFound 404, badRequest 400. "abc" id, bozuk JSON ve PUT (405 + Allow) için 400/405'i Spring kendisi veriyor
  c. LC 206: prev/cur/next ile okları ters çevirmek (önce next'i not al, sonra cur.next = prev); SQL 1084: "sadece" aralıkta satılanlar = GROUP BY + HAVING MIN >= başlangıç AND MAX <= bitiş
- Ne takıldı:  LC 206'da prev/cur ilerletmeyi soyut anlayamadım, sıra/parmak örneğiyle oturdu; ilk denemede cur.next = prev satırı yoktu, while şartını cur.next != null yazdım (son düğüm işlenmiyor, head null'da NPE), cur döndürdüm (prev olmalı). Isınmada orElse'in Optional değil içindeki değeri döndürdüğünü ve null head'de cur.next'in NPE verdiğini kaçırdım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 46 — 02.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde):  a. @RestControllerAdvice (şikayet masası): yakalanmayan exception controller'dan yukarı tırmanır, Spring @ExceptionHandler(X.class) olan metodu çalıştırır, onun döndürdüğü ResponseEntity cevap olur; handler yoksa 500. Hata body'si ErrorResponse(status, message)
  b. Kendi exception'ım TodoNotFoundException (RuntimeException → throws gerekmez): service bulamazsa fırlatır, handler 404 yapar, controller sadece mutlu yolu yazar (düz Todo dönünce 200'ü Spring koyar). Validation: starter-validation + record alanında @NotBlank/@Positive + controller'da @Valid; kural bozuksa metot hiç çalışmaz, MethodArgumentNotValidException → getFieldErrors().get(0) ile "title must not be blank"
  c. LC 21: dummy düğüm + tail ile iki sıralı listeyi birleştirmek, her turda alınan listeyi ve tail'i ilerletmek, kalanı tek hamlede bağlamak. ListNode next = sıradaki düğümün ADRESİ (içinde düğüm yok). SQL 1407: LEFT JOIN + COALESCE(SUM(...), 0), aynı isimler için GROUP BY u.id
- Ne takıldı: Handler parametresine IllegalArgumentException yerine IllegalAccessException yazdım (otomatik tamamlama), 500 almaya devam ettim. ListNode'un kendi tipinde alanı olmasını anlamadım, Person/bestFriend + adres kâğıdı örneğiyle oturdu. LC 21'de ilk denemede list1/list2/tail'i ilerletmedim (TLE), while şartını .next != null yazdım (NPE). Isınmada RuntimeException'ın throws olmadan derlendiğini ve exception'dan sonraki satırın çalışmadığını kaçırdım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 47 — 03.12.2026
- Süre: 1 saat
- Ne öğrendim (3 madde):  a. PUT /todos/{id} = "bu id'dekini komple değiştir": id URL'den, yeni hal body'den, userId eskisinden kalır. Record değişmediği için güncelleme = yeni Todo oluşturup map.put ile aynı anahtarın üstüne yazmak (repo.save). Her işlemin kendi request record'u var (CreateTodoRequest ≠ UpdateTodoRequest)
  b. DTO = sadece veri taşıyan kutu (request/response/error). GET /todos/stats → TodoStats(total, completed, open), entity'nin şekline bağlı değil. count() long döner, Math.toIntExact ile int'e çevirdim. Service'teki findById'ı tekrar kullanınca PUT'ta 404 ve 400 hiç ek kod yazmadan geldi. Spring /todos/stats ile /todos/{id} arasında daha spesifik olanı seçer
  c. LC 83: sıralı listede tekrar hep bir sonraki node'dadır. Aynıysa cur.next = cur.next.next (cur yerinde kalır), değilse cur = cur.next, sonunda return head. SQL 627: UPDATE ... SET sex = CASE WHEN ... THEN ... ELSE ... END
- Ne takıldı: update'te service'teki findById yerine repo.findById(id).get() yazdım (99 için 500 dönecekti). LC 83'te node'ları .val yerine == ile karşılaştırdım, iç while'da null kontrolü yoktu, boş listeyi (head == null) düşünmedim. Isınmada catch bloğunun exception mesajını kendiliğinden yazdırdığını sandım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 48 — 04.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde):  a. Tarih-saat JSON'da metin olarak gider ("2026-12-20T14:00:00", ISO-8601); alan LocalDateTime olunca Spring kendisi çevirir. Metin olmayan alana @NotBlank değil @NotNull, geçmiş tarihi engellemek için @Future
  b. Validation (400) sadece isteğe bakar; "o saat dolu mu" gibi mevcut veriye bakan iş kuralı service'te kontrol edilir → kendi exception'ım (AppointmentConflictException) + handler → 409 Conflict. Randevu API (Proje 1) iskeleti kuruldu
  c. LC 141: yavaş/hızlı işaretçi (Floyd) — halka varsa fast slow'u yakalar (slow == fast, aynı node), yoksa fast null'a ulaşır. SQL 1729: GROUP BY + COUNT + ORDER BY
- Ne takıldı: Handler'ı olmayan exception'ın 404 değil 500 döneceğini karıştırdım (handler sadece kendi tipini yakalar). LC 141'de döngü koşuluna fast.next != null'ı da eklemem gerektiğini atladım
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 49 — 05.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): @RestController ile @Controller farkı (body mi, sayfa adı mı); bean = Spring'in kurduğu nesne; dummy düğümle baştan silme; iki kolonla GROUP BY
- Ne takıldı: Annotation'sız controller'da uygulamanın açılıp 404 vermesi, eksik primitive alanda Spring'in kendi 400'ü, orElseThrow → NoSuchElementException
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 50 — 07.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): JPA = standart, Hibernate = onu uygulayan ve SQL'i yazan tercüman; entity record olamaz (boş constructor + final alanlar), id'yi IDENTITY ile PostgreSQL verir; JpaRepository'yi extend edince implementasyonu Spring üretir, existsByX gibi metodlar adından sorguya çevrilir
- Ne takıldı: RND-1 planında implementasyon sınıfı yazılacağını sandım, record→class değişince service/controller'ın da etkileneceğini atladım; LC 234'te "ortadan böl + ikinci yarıyı ters çevir" fikrini kendim bulamadım; reverse sonrası eski head'in next'i null (S3)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 51 — 08.12.2026
- Süre: 3 saat
- Ne öğrendim (3 madde): DTO validation sadece API'den geleni durdurur, @Column(nullable = false / unique = true) ile kural veritabanına konunca psql'den gelen bile reddedilir; ddl-auto=update var olan sütunu değiştirmez (tabloyu silip yeniden oluşturmak gerekti → Flyway); RND-2'yi kendim planlayıp DELETE → 204 / 404 yazdım (ResponseEntity<Void>, noContent().build())
- Ne takıldı: Controller'daki DELETE metodunda service.delete(id) çağırmayı unuttum, istek silmeden 204 döndü (D4/D5'te fark edildi)
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 52 — 14.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): Berberi ayrı tabloya alıp randevuda sadece barber_id tutmak (1-N), foreign key olmayan berberi psql'den bile reddediyor; Java'da id değil nesne: @ManyToOne @JoinColumn(name="barber_id") Barber barber, berberi service barberRepo.findById(barberId) ile buluyor; aynı berber + aynı saat yasak → @Table(uniqueConstraints = ...) + existsByBarberIdAndStartTime
- Ne takıldı: Planda CreateAppointmentRequest'e Barber nesnesi koydum (barberId sayı olmalıydı), berberi entity'nin bulacağını sandım (service buluyor); Barber'a @Entity yazmayı unuttum → uygulama açılmadı; ddl-auto=update dolu tabloya not null barber_id ekleyemedi, tabloyu silmek gerekti
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 53 — 14.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): N+1: liste 1 SQL + her farklı berber için 1 SQL daha (Hibernate aynı berberi bir istekte ikinci kez getirmiyor, N = farklı berber sayısı); EAGER/LAZY: @ManyToOne varsayılanı EAGER, LAZY N+1'i çözmüyor sadece erteliyor (JSON'a "hibernateLazyInitializer" alanı da çıktı); çözüm @Query JPQL "join fetch" → tek SQL, JPQL'de tablo/sütun değil sınıf/alan adı + derived query OrderByStartTime
- Ne takıldı: Planda findAll'ın kendisini değiştirmek gerektiğini sandım (JpaRepository'den hazır geliyor, yeni @Query metodu eklenir); RND-6'yı berberi döndüren endpoint diye okudum (istenen berberin randevularıydı, repository'ye findByBarberIdOrderByStartTime gerekiyordu); LC 19'da baş düğüm silinince dummy'yi kullanmadığım için yanlış düğüm silindi / NPE
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün 54 — 15.12.2026
- Süre: 2 saat
- Ne öğrendim (3 madde): Pagination: SQL'de LIMIT/OFFSET (OFFSET = page × size, sayfa 0'dan başlıyor), eşit değerlerde sıra garanti olmadığı için ikinci sıralama (start_time, id); Spring'de Pageable (page/size/sort, URL'den doluyor, @PageableDefault ile varsayılan) ve Page<T> (content + totalElements/totalPages), sayfalı istek = join'li sayfa SQL + count (ilk sayfa dolmazsa count atlanıyor); properties: serialization-mode=via-dto (sade JSON, WARN yok) ve max-page-size=50 + SQL'de CASE WHEN
- Ne takıldı: Planı yazarken hangi parçanın hangi katmana gittiğini hatırlamadım; service'te metodu çağırırken parametreye tipini de yazdım (findAllWithBarber(Pageable pageable)); controller'da varsayılan 5 ile üst sınır 50'yi karıştırdım, sort'a alan adı yerine sütun adı yazdım (start_time, tırnaksız), @PageableDefault'u parametrenin önü yerine metodun üstüne koydum
- Commit: evet
- Enerji/motivasyon (1-5): 3

### Gün X — tarih
- Süre: _ saat
- Ne öğrendim (3 madde):
- Ne takıldı:
- Commit: evet/hayır
- Enerji/motivasyon (1-5):

### Gün X — tarih
- Süre: _ saat
- Ne öğrendim (3 madde):
- Ne takıldı:
- Commit: evet/hayır
- Enerji/motivasyon (1-5):
---

## Haftalık Kontrol

| Hafta | Tarih          | Hedef tamam mı? | Mini sınav | Not                                  |
| ----- | -------------- | --------------- | ---------- | ------------------------------------ |
| 1     | 30 Eyl – 6 Eki | Tamam           | 58         | Algoritmayı sıfırdan kurmada zayıfım |
| 2     | 7 – 13 Eki     | Tamam           | 78.5       | daha iyiye gidiyorum genel olarak    |
| 3     | 14 – 20 Eki    | Tamam           | 64.5       | bu haftanın konuları tam oturmadı    |
| 4     | 21 – 27 Eki    | Tamam           | 62         | bu haftanın konuları da tam oturmadı |
| 5     | 2 – 15 Kas     | Tamam           | 72.5       | kapı sınavı, 5b yerine SQL'e geçiş   |
| 6     | 16 – 22 Kas    | Tamam           | 60         | SQL'de okuma ve filtreler, JDBC detay|
| 7     | 23 – 28 Kas    | Tamam           | 85         | en iyi sınav, sıfırdan kod yazabildim|
| 8     | 30 Kas – 5 Ara | Tamam           | 83         | Spring API sıfırdan, 2 küçük hata    |
| 9     | 7 – 17 Ara     | Tamam           | 86.75      | JPA API sıfırdan, yine 1 annotation  |
| 10    | 17 – 20 Ara    | Tamam           | 79.75      | tahmin çok iyi, service metodu eksik |
| 11    | 21 – 26 Ara    | Tamam           | 68.5       | port yönü ve service metodu zayıf    |
| 12    | 28 Ara – 2 Oca | Tamam           | 78         | service metodu oldu, log/hash zayıf  |
