# Hafta 8 · Gün 1 (Gün 44) — Spring Boot'a giriş: IoC/DI, ilk @RestController

**Hedef:** Gün 41'de elle yaptığın "nesneleri birbirine bağlama" işini **Spring'e devretmek**.
Gün sonunda: Spring Boot ile ayağa kalkan, `GET /todos`'a JSON dönen bir uygulama — ve **hiç `new TodoController(...)` yazmamış** olacaksın.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Bugünkü proje (`projects/todo-api`) **alıştırma**. Asıl proje (Randevu API) bu hafta içinde başlar.

---

## 0. Isınma — Gün 43 sınavında kaçanlar (cevapları chat'e yaz)

**S1.** todo-server'da 4 todo var (id 1–4). `DELETE /todos/4` → 204. Sonra `POST /todos` → yeni todo'nun `id`'si kaç?
`nextId` alanı silmede **geri sayılmıyor**.

**S2.** Ne yazdırır?
```java
int a = 7, b = 2;
double r = a / b;
System.out.println(r);
```

**S3.** `todos` bir `Map<Integer, Todo>`, içinde `99` anahtarı **yok**. Her satır ayrı ayrı çalışsa ne olur?
```java
Optional.ofNullable(todos.get(99));   // (a) ?
Optional.of(todos.get(99));           // (b) ?
```

**S4.** (SQL) `employees` 5 satır, `bonus` tablosunda sadece 2 çalışanın kaydı var. Kaç satır döner?
```sql
SELECT e.name, b.amount
FROM employees e
LEFT JOIN bonus b ON e.id = b.emp_id
WHERE b.amount > 100;
```
(Bonusu olan 2 kişiden ikisinin de `amount`'u 500.)

---

## 1. Ders — Neden Spring?

### 1.1 Gün 41'e geri dön: montajcı sensin

`todo-server`'daki `main`'e bak:
```java
TodoRepository repo = new InMemoryTodoRepository();   // 1) parçayı yap
server.createContext("/todos", new TodoHandler(repo)); // 2) parçayı diğerine tak
```
Gün 41'de öğrendin: `TodoHandler` repo'yu **kendisi `new`'lemiyor**, dışarıdan **alıyor** (constructor'dan).
Buna **Dependency Injection (DI)** = "bağımlılığı dışarıdan vermek" demiştik. Faydası: test'te sahte repo takabilirsin, repo değişince Handler'a dokunmazsın.

Ama birisi yine de `new` yapıp takmak zorunda. O "birisi" = **`main` = sen.**

Benzetme: **IKEA mobilyası.** Parçalar (sınıflar) iyi tasarlanmış, vidası deliği uyuyor (constructor'lar).
Ama kutudan çıkınca montajı **sen** yapıyorsun. 3 parça varken sorun yok.

### 1.2 Sorun: parça sayısı büyüyünce

Gerçek bir şirket projesinde 200 sınıf var. `OrderController` → `OrderService` → (`OrderRepository`, `PaymentService` → `BankClient`, `MailService` → ...).
`main` şöyle olur:
```java
BankClient bank = new BankClient(config);
PaymentService pay = new PaymentService(bank);
MailService mail = new MailService(config);
OrderRepository orderRepo = new JdbcOrderRepository(dataSource);
OrderService orders = new OrderService(orderRepo, pay, mail);
... 200 satır daha, SIRASI DOĞRU olmak zorunda
```
Birinin constructor'ına bir parametre eklendi → `main`'i düzelt. Sıra yanlış → `null`. Bu **amelelik**.

### 1.3 Çözüm: montajı fabrikaya ver → IoC

**Spring** = montaj fabrikası. Sen sadece parçaların üstüne **etiket** yapıştırırsın: "bu bir parça, sen yönet".
Spring açılınca:
1. Etiketli sınıfları **bulur** (paketini tarar).
2. Her birinden **bir tane nesne yapar** (`new`'i **o** çağırır).
3. Constructor'ı neyi istiyorsa (`TodoRepository repo`) elindeki nesnelerden **uygun tipte olanı bulup verir**.

Kontrolün yönü değişti: eskiden **sen** `new` diyordun, şimdi **Spring** diyor.
Adı: **IoC — Inversion of Control** ("kontrolün tersine dönmesi"). DI, IoC'nin yapılış şekli.

İki kelime daha, o kadar:
- **Bean** = Spring'in yaptığı ve elinde tuttuğu nesne. (`InMemoryTodoRepository`'den Spring'in yaptığı o tek nesne → bir bean.)
- **Container** (ApplicationContext) = bean'lerin durduğu dolap.

### 1.4 Etiketler (annotation)

`@Override`'ı biliyorsun — koda eklenen etiket. Spring'in etiketleri:

| Etiket | Anlamı | Nereye |
|---|---|---|
| `@Component` | "Bu bir parça, bean yap" (genel) | herhangi bir sınıf |
| `@Repository` | `@Component` + "veri erişim katmanı" | repo sınıfları |
| `@Service` | `@Component` + "iş mantığı katmanı" | servisler (yarın) |
| `@RestController` | `@Component` + "HTTP isteklerine cevap verir" | controller'lar |

Dördü de aynı işi yapar: **bean yap**. Fark sadece "bu sınıf hangi katmanda" bilgisi (okuyana + birkaç ek özellik).

**Önemli:** etiketi **interface'e değil, sınıfa** koyarsın (`InMemoryTodoRepository`'ye). Spring interface'ten nesne yapamaz — `new TodoRepository()` yapamadığın gibi.

### 1.5 Spring Boot ne ekliyor?

Spring tek başına "montaj fabrikası". **Spring Boot** = fabrika + hazır ayarlar + **içinde gömülü web sunucusu (Tomcat)**.
todo-server'da `HttpServer.create(...)`, `createContext`, elle yazılmış router (`if method.equals("GET") && path...`) vardı.
Spring Boot'ta bunların hepsi hazır. Sen sadece şunu dersin:
```java
@GetMapping("/todos")          // "GET /todos gelirse bu metodu çağır"
public List<Todo> all() { ... }  // ne döndürürsen → JSON'a çevrilip gönderilir
```
JSON'a çevirmeyi de (Gün 40'taki Jackson `ObjectMapper`) Spring kendisi yapar.

### Kağıda Yaz
```
IoC: new'i ben değil Spring çağırır
DI : bağımlılık constructor'dan gelir, Spring uygun tipte bean'i verir
Bean: Spring'in yaptığı + tuttuğu nesne (her sınıftan 1 tane)
@Component / @Repository / @Service / @RestController → hepsi "bean yap"
Etiket SINIFA, interface'e değil
@GetMapping("/x") → GET /x gelince bu metod; dönüş → JSON
```

---

## 2. Görev A — Proje oluştur ve çalıştır (chat'te, tek tek)

**A1.** Tarayıcıda **https://start.spring.io** → şu değerler:

| Alan | Değer |
|---|---|
| Project | Maven |
| Language | Java |
| Spring Boot | 4.2.0 |
| Group | `com.eberkayk` |
| Artifact / Name | `todo-api` |
| Package name | `com.eberkayk.todoapi` |
| Packaging | Jar |
| Java | 25 |
| Dependencies | **Spring Web** (ADD DEPENDENCIES → "web" yaz) |

GENERATE → zip'i aç → klasörü `C:\dev\roadmap backend\projects\todo-api` yap. IntelliJ'de **`todo-api` klasörünü** aç (pom.xml'i tanısın).

**A2.** `TodoApiApplication.java`'yı aç. İçinde 2 şey var: `@SpringBootApplication` ve `SpringApplication.run(...)`. Çalıştır (yeşil ▶).
Log'u oku → `A2: port ___ , "Started ... in ___ seconds"`

**A3.** Tarayıcıda `http://localhost:8080/` → ne geldi? Status kaç? Neden?
`A3: status ___ , çünkü ___`

---

## 3. Görev B — İlk endpoint

**B1.** `com.eberkayk.todoapi` paketinde `HelloController`:
- `@RestController` etiketli
- `GET /hello` → `"Merhaba Spring"` döndüren bir metod

Yeniden başlat → `http://localhost:8080/hello`. `B1: ekranda ___`

**B2.** (düşünme) Bu sınıftan **nesneyi kim yaptı**? Kodunda `new HelloController()` var mı?
`B2: ___`

---

## 4. Görev C — Todo'ları Spring'e taşı (DI)

**C1.** todo-server'dan **kopyala** (paket adını `com.eberkayk.todoapi` yap): `Todo`, `TodoRepository`, `InMemoryTodoRepository`.
Eskiden `main` 3 tane todo ekliyordu. Artık `main` senin değil → bu 3 todo'yu **`InMemoryTodoRepository`'nin constructor'ında** ekle.

**C2.** `InMemoryTodoRepository`'ye doğru etiketi koy (bölüm 1.4).

**C3.** `TodoController`:
- `@RestController`
- `private final TodoRepository repo;` → **constructor'dan** gelir (Gün 41'deki `TodoHandler` gibi)
- `GET /todos` → `repo.findAll()`'u döndür

Çalıştır → `http://localhost:8080/todos`. `C3: kaç todo geldi ___ , JSON'u kim üretti ___`

**C4. Deney — etiketi sil.** `InMemoryTodoRepository`'deki etiketi yorum satırı yap, çalıştır.
Uygulama **açılmaz**. Log'da `APPLICATION FAILED TO START` altındaki `Description:` satırını oku.
`C4: hata kısaca ___ , neden ___` → sonra etiketi geri koy.

**C5. Deney — sıra.** İki constructor'ın ilk satırına `System.out.println(">>> ... oluşturuldu");` koy, çalıştır.
`C5: önce ___ oluştu, sonra ___ , çünkü ___`

---

## 5. Görev D — LeetCode

**D1. LeetCode 876 — Middle of the Linked List** (Easy, Java) — **yeni yapı: Linked List.**
Chat'te `ListNode` nedir, önce onu konuşacağız (dizi gibi değil: her kutu bir sonrakinin **adresini** tutar).
Çift uzunlukta **ikinci** ortayı döndür. İpucu kelimesi: slow / fast (LC 26'dan tanıdık).

**D2. LeetCode 1158 — Market Analysis I** (Medium, SQL)
Her kullanıcı + **2019'da** kaç sipariş verdi. Siparişi olmayan kullanıcı da **0** ile listede olacak.
Bu tam olarak S4'ün tuzağı: 2019 şartını **nereye** yazarsan kullanıcı kaybolmaz?

---

## ✅ Gün Sonu
- `projects/todo-api` + bu klasör → commit + push (`feat: day 44 - spring boot intro, ioc/di, lc 876, sql 1158`)
- ILERLEME.md Gün 44 (taslağı ben çıkarırım)
