# Hafta 11 · Gün 2 (Gün 63) — Dockerfile + docker compose: uygulamayı kutuya koymak

**Bugünün hedefi:**
1. `randevu-api` için kendi image'ını üretmek (Dockerfile).
2. İki container'ın birbirini nasıl bulduğunu anlamak.
3. Uygulama + veritabanını **tek komutla** açmak (docker compose).
4. Bir ağaç problemi daha.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Konu **yeni** → planı ve dosya içeriklerini ben veriyorum. Ezber yok, her satırın **ne işe yaradığını** bilmen yeterli.
- `docker` komutları **PowerShell**'de, `curl`'ler **Git Bash**'te.
- Takılırsan "1 ipucu ver" de.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Bir container şöyle açıldı:
```
docker run --name x -e POSTGRES_PASSWORD=a -p 6000:5432 -d postgres:18
```
Bilgisayarındaki uygulama hangi adrese bağlanmalı: `localhost:5432` mi, `localhost:6000` mi?

**S2.**
```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/randevu}
```
`DB_URL` = `...localhost:5433/randevu` olarak tanımlı. Uygulama çalışırken 5433'teki veritabanı çöküyor. Uygulama 5432'ye geçer mi?

**S3.**
```java
int maxDepth(TreeNode root) {
    if (root == null) return 0;
    return 1 + Math.max(maxDepth(root.left), maxDepth(root.right));
}
```
Tek düğümlü ağaçta (çocuk yok) kaç döner? Hangi üç sayıdan hesaplanır?

---

## 1. Ders

### 1.1 Dün yarısını yaptık

Dün veritabanı kutudaydı ama uygulama hâlâ IntelliJ'den çalışıyordu. Arkadaşın projeyi çalıştırmak için hâlâ JDK 25 kurmalı ve ortam değişkenlerini ayarlamalı. Bugün uygulamayı da kutuya koyuyoruz.

`postgres:18` image'ını başkası yapmıştı, biz indirdik. `randevu-api` image'ını **biz** yapacağız. Bunun tarifi **Dockerfile** adlı bir metin dosyası.

```
Dockerfile   --docker build-->   image   --docker run-->   container
(tarif)                          (kalıp)                   (çalışan kopya)
```

### 1.2 Jar: uygulamanın tek dosyalık hali

IntelliJ'de yeşil oka basınca derlenmiş sınıflar çalışır. Sunucuda IntelliJ yok. `mvnw package`, senin kodunu ve bütün kütüphaneleri (Tomcat dahil) **tek bir `.jar` dosyasına** koyar. Çalıştırmak için gereken tek şey Java:
```
java -jar app.jar
```

`mvnw` = projenin içindeki Maven. Bilgisayarda Maven kurulu olmasa da doğru sürümü kendisi indirir.

### 1.3 Dockerfile, satır satır

```dockerfile
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY . .
RUN ./mvnw package -DskipTests

FROM eclipse-temurin:25-jre
COPY --from=build /app/target/randevu-api-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

| Satır                              | Anlamı                                                                  |
| ---------------------------------- | ----------------------------------------------------------------------- |
| `FROM ...:25-jdk AS build`         | İçinde JDK 25 olan hazır image'dan başla. Bu aşamanın adı `build`        |
| `WORKDIR /app`                     | Kutunun içinde `/app` klasörüne geç (yoksa oluştur)                      |
| `COPY . .`                         | Projeyi kutunun içine kopyala                                           |
| `RUN ./mvnw package -DskipTests`   | Jar üret. Testler atlanıyor çünkü burada veritabanı yok                  |
| `FROM ...:25-jre`                  | **Yeni, boş bir kutu.** Sadece Java çalıştırıcı var                      |
| `COPY --from=build ...`            | İlk aşamadan sadece jar'ı al                                             |
| `ENTRYPOINT [...]`                 | Container başlayınca çalışacak komut                                     |

**`RUN` ile `ENTRYPOINT` farkı:** `RUN` image **yapılırken** bir kez çalışır. `ENTRYPOINT` container **her başladığında** çalışır.

### 1.4 Neden iki `FROM`?

Mobilyayı atölyede yaparsın, eve sadece mobilyayı götürürsün; testereyi ve talaşı değil. İlk aşama atölye: JDK, Maven, kaynak kod. İkinci aşama ev: JRE + jar. Son image'da kaynak kod ve derleyici bulunmaz, daha küçük olur.

### 1.7 En önemli tuzak: container içinde `localhost`

`localhost` = "**ben**". Kim söylüyorsa onun kendisi.

- Bilgisayarında `localhost` → senin bilgisayarın.
- Uygulama container'ının **içinde** `localhost` → o container'ın kendisi. Orada Postgres yok.

Apartman benzetmesi: her container ayrı bir daire. "Benim dairem" dediğinde komşunun dairesine gidemezsin, komşunun adını söylemen gerekir.

### 1.8 docker compose: uzun komutlar yerine tek dosya

İki container, uzun `docker run` komutları, doğru sıra, ortak ağ... Bunların hepsini `compose.yaml` dosyasına yazarız:

```yaml
services:
  db:
    image: postgres:18
    environment:
      POSTGRES_PASSWORD: ${DB_PASSWORD}
      POSTGRES_DB: randevu
    ports:
      - "5433:5432"
    volumes:
      - randevu-data:/var/lib/postgresql
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres -h localhost"]
      interval: 5s
      retries: 10

  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      DB_URL: jdbc:postgresql://db:5432/randevu
      DB_PASSWORD: ${DB_PASSWORD}
      JWT_SECRET: ${JWT_SECRET}
    depends_on:
      db:
        condition: service_healthy

volumes:
  randevu-data:
```

`db` bölümü dünkü komutun aynısı:

| Dünkü komut      | compose.yaml   |
| ---------------- | -------------- |
| `--name`         | servis adı     |
| `-e`             | `environment:` |
| `-p`             | `ports:`       |
| `-v`             | `volumes:`     |
| `postgres:18`    | `image:`       |

Yeni olanlar:
- **`build: .`** → hazır image indirme, bu klasördeki Dockerfile'dan üret.
- **`db:5432`** → compose iki container'ı aynı ağa koyar. Birbirlerini **servis adıyla** bulurlar. Port **iç** port (5432): komşular dış kapıdan dolaşmaz.
- **`healthcheck`** → 5 saniyede bir "Postgres hazır mı?" diye sorar.
- **`depends_on` + `service_healthy`** → `db` hazır olmadan `app`'i başlatma. Yoksa Flyway bağlanamaz ve uygulama kapanır.
- **`${DB_PASSWORD}`** → senin ortam değişkeninden gelir. Dosyada şifre yok, commit edilebilir.

**Dikkat:** YAML'da girinti anlam taşır. Tab değil **boşluk** kullan, hizayı bozma.

### 1.9 compose komutları

| Komut                          | Ne yapar                                                 |
| ------------------------------ | -------------------------------------------------------- |
| `docker compose up -d`         | hepsini başlat (image yoksa önce üretir)                 |
| `docker compose up -d --build` | image'ı **yeniden üret**, sonra başlat                   |
| `docker compose ps`            | bu projenin container'ları                               |
| `docker compose logs app`      | uygulamanın konsolu                                      |
| `docker compose down`          | container'ları sil, volume **kalır**                     |
| `docker compose down -v`       | volume'u da sil → **veri gider**                         |

---

## Görev A–D — chat'te adım adım yapıldı

1. Tek satırlık Dockerfile → paketin içinde Java var mı?
2. Jar'ı pakete koymak → `Connection to localhost:5432 refused` (container'ın `localhost`'u kendisi)
3. compose: önce `db`, sonra `app` → `GET /barbers` 200, liste boş (yeni volume)
4. `down` + `up -d` → Flyway "up to date" (volume silinmedi)
5. İki bölümlü Dockerfile → jar'ı da Docker üretiyor
6. healthcheck + depends_on → `db` "healthy" olmadan `app` başlamıyor

---

## Görev E — Algoritma + SQL

**E1.** LeetCode **226 — Invert Binary Tree** (Easy). Ağacın aynadaki görüntüsü: her düğümün solu ile sağı yer değiştirir.
```
      4                 4
     / \               / \
    2   7      →      7   2
   / \                   / \
  1   3                 3   1
```
Önce chat'e: (a) `null` gelirse ne dönersin? (b) `2` düğümünde hangi iki şey yer değiştirir? (c) `4`'te sadece 2 ile 7'yi değiştirip bıraksaydın sonuç neden yanlış olurdu?

**E2.** LeetCode SQL **1045 — Customers Who Bought All Products** (Medium, PostgreSQL).
Önce chat'e: (a) toplam ürün sayısını hangi sorgu verir? (b) bir müşteri aynı ürünü iki kez aldıysa nasıl sayarsın? (c) "sayısı toplam ürün sayısına eşit olan müşteri" koşulu `WHERE`'e mi `HAVING`'e mi yazılır?

---

## Kağıda Yaz

```
DOCKERFILE + COMPOSE
Dockerfile = paketin içine ne konacağı | image = paket | container = çalışan hali
docker build = image yap | docker run = image'ı çalıştır
jar = kodum + kütüphaneler tek dosyada -> java -jar app.jar
Dockerfile 2 bölüm: üst bölüm jar'ı üretir (jdk), alt bölüm çalıştırır (jre)
Container içinde localhost = container'ın KENDİSİ -> DB adresi db:5432 (servis adı)
compose.yaml = birden çok container'ın ayarları tek dosyada
up -d = aç | up -d --build = kod değişti, image'ı yeniden yap | logs app = konsol
down = container'ları sil, veri kalır | down -v = veriyi de sil
healthcheck + depends_on = DB hazır olmadan program başlamaz
```

---

## Gün Sonu

- [x] S1–S3 ve A–D bitti
- [x] E1, E2 Accepted
- [x] Commit + push (`Dockerfile`, `compose.yaml`; içlerinde şifre yok)
- [x] ILERLEME.md Gün 63
