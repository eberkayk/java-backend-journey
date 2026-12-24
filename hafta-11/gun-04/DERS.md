# Hafta 11 · Gün 4 (Gün 65) — Swagger + GitHub Actions

**Bugünün hedefi:**
1. API'nin bütün endpoint'lerini tarayıcıda bir sayfada görmek ve oradan istek atmak.
2. Her push'ta testleri GitHub'a çalıştırtmak.
3. Bir ağaç problemi, bir SQL.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Yeni test yazmak **yok**. Var olan iki testin veritabanını değiştireceğiz.
- Takılırsan "1 ipucu ver" de.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Ayarda `logging.level` satırı hiç yok, yani varsayılan seviye geçerli. Şu üç satırdan hangileri konsola yazılır?
```java
log.debug("Create appointment: barberId={}", barberId);
log.info("Appointment created: id={}", id);
log.warn("Slot is full: barberId={}", barberId);
```

**S2.** `AppointmentRepositoryTest` şu adrese bağlanıyor:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/randevu_test
```
Bu testi GitHub'ın bir makinesinde çalıştırırsak ne olur, neden?

**S3.** İki ağaç aynı mı diye bakan metodun sonu şöyle yazılmış:
```java
isSameTree(p.left, q.left);
isSameTree(p.right, q.right);
return true;
```
Sol çocuklar farklıysa bu kod ne döner? Neden?

---

## 1. Swagger

### 1.1 Hangi sorunu çözüyor?

Senin API'ni kullanacak bir frontend geliştirici şunları bilmek ister: hangi adresler var, hangi alanları göndermeliyim, cevap nasıl görünüyor? Bunu elle yazarsan kod değiştikçe eskir.

`springdoc` kütüphanesi controller'larını okur ve bu bilgiyi kendisi çıkarır.

| Kelime     | Ne demek                                                      | Adres                    |
| ---------- | ------------------------------------------------------------- | ------------------------ |
| OpenAPI    | API'yi anlatan JSON'un standart biçimi                        | `/v3/api-docs`           |
| Swagger UI | O JSON'u okuyup tıklanabilir sayfa olarak gösteren arayüz     | `/swagger-ui/index.html` |

### 1.2 `pom.xml`

Bu kütüphane Spring Boot'un kendi parçası değil, o yüzden **sürüm yazılıyor**.
```xml
<dependency>
	<groupId>org.springdoc</groupId>
	<artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
	<version>3.3.1</version>
</dependency>
```

### 1.3 Security kuralı

`SecurityConfig`'te `/error` satırının altına:
```java
.requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
```

### 1.4 Token girebilmek için: `OpenApiConfig`

```java
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Randevu API", version = "1.0"),
        security = @SecurityRequirement(name = "bearer"))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer")
public class OpenApiConfig {
}
```

| Parça                  | Ne yapar                                                          |
| ---------------------- | ----------------------------------------------------------------- |
| `@SecurityScheme`      | "Bu API Bearer token kullanıyor" der, sayfaya Authorize düğmesi gelir |
| `@SecurityRequirement` | Girilen token'ı sayfadan atılan isteklere ekler                   |

Bu sınıf sadece **sayfayı** değiştirir. Kimin neye izni olduğuna hâlâ `SecurityConfig` karar verir.

---

## 2. GitHub Actions

### 2.1 Hangi sorunu çözüyor?

Testleri çalıştırmayı unutup bozuk kod push'layabilirsin. Ya da test sadece senin bilgisayarında geçiyordur. GitHub Actions, her push'ta temiz bir Linux makinesi açar, kodunu indirir ve verdiğin komutları çalıştırır. Komut hata verirse commit'in yanında kırmızı çarpı çıkar.

Bunun genel adı **CI** (Continuous Integration): her değişikliğin otomatik denenmesi.

### 2.2 Önce: testler sadece Docker'a ihtiyaç duymalı

GitHub'ın makinesinde Docker var ama senin veritabanın yok. `AppointmentRepositoryTest` ve `RandevuApiApplicationTests` dünkü gibi Testcontainers'a geçecek:
```java
@Testcontainers          // sınıfın üstüne
```
```java
@Container
@ServiceConnection
static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");
```

### 2.3 Workflow dosyası

Yeri: **repo'nun kökünde** `.github/workflows/ci.yml` (`projects/randevu-api` içinde değil, GitHub sadece köke bakar).
```yaml
name: CI
on: push

jobs:
  test:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: projects/randevu-api
    env:
      JWT_SECRET: only-for-ci-tests-not-a-real-secret-123
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: 25
      - run: sh ./mvnw test
```

| Satır               | Ne yapar                                                        |
| ------------------- | --------------------------------------------------------------- |
| `on: push`          | Her push'ta çalış                                               |
| `runs-on`           | Hangi işletim sistemli makine                                   |
| `working-directory` | `run` komutları bu klasörde çalışsın                            |
| `env`               | Ortam değişkeni. Buradaki değer sahte, sadece testler için      |
| `uses`              | Başkasının yazdığı hazır adım (kodu indir, Java kur)            |
| `run`               | Terminale yazar gibi komut                                      |

Gerçek şifreler bu dosyaya **yazılmaz**, çünkü repo herkese açık. Onlar GitHub'da Settings → Secrets bölümüne konur.

---

## Görevler (chat'te sırayla)

- **A.** Swagger'ı ekle, sayfayı aç, Authorize ile token girip berber ekle.
- **B.** İki testi Testcontainers'a geçir.
- **C.** `ci.yml` yaz, push'la, yeşil tiki gör.
- **D.** Bir testi bilerek boz, push'la, kırmızıyı gör, düzelt.

---

## Görev E — Algoritma + SQL

**E1.** LeetCode **101 — Symmetric Tree** (Easy). Ağacın sol yarısı sağ yarısının aynadaki görüntüsüyse `true`.
```
      1
    /   \
   2     2
  / \   / \
 3   4 4   3      -> true
```
Önce chat'e: (a) soldaki 2'nin **sol** çocuğu (3), sağdaki 2'nin hangi çocuğuyla karşılaştırılmalı? (b) Soldaki 2'nin **sağ** çocuğu (4) hangisiyle?

**E2.** LeetCode SQL **1789 — Primary Department for Each Employee** (Easy, PostgreSQL). Çalışan birden fazla departmandaysa `primary_flag = 'Y'` olanı, tek departmandaysa o tek departmanı getir.
Önce chat'e: (a) tek departmanı olan çalışanları hangi sorgu bulur? (b) tek departmanlı çalışanın `primary_flag` değeri `'N'` ise sonuçta yine de olmalı mı?

---

## Kağıda Yaz

```
SWAGGER + GITHUB ACTIONS
OpenAPI = API'yi anlatan JSON (/v3/api-docs)
Swagger UI = o JSON'un tıklanabilir sayfası (/swagger-ui/index.html)
springdoc controller'ları okur, dokümanı kendisi üretir
Authorize = token'ı isteklere ekler, izin kararı yine SecurityConfig'te
CI = her push'ta testler temiz bir makinede otomatik çalışır
Dosya: repo kökü/.github/workflows/ci.yml
uses = hazır adım | run = terminal komutu | env = ortam değişkeni
Gerçek şifre ci.yml'e YAZILMAZ -> GitHub Secrets
```

---

## Gün Sonu

- [ ] S1–S3 ve A–D bitti
- [ ] E1, E2 Accepted
- [ ] Commit + push, son CI çalışması yeşil
- [ ] ILERLEME.md Gün 65
