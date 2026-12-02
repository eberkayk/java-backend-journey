# Hafta 8 · Gün 3 (Gün 46) — Global hata yönetimi + Validation

**Hedef:** Controller'daki `try/catch` ve `if (isPresent) ... else notFound` kalabalığını kaldırmak.
Hatalar **tek bir yerde** yakalanacak, istemci boş 400/404 yerine **neden** hata aldığını JSON olarak görecek.
Gün sonunda controller metotları 1-2 satır olacak.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/todo-api`. Paket: `com.eberkayk.todo_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Ne yazdırır?
```java
static int parse(String s) { return Integer.parseInt(s); }

try {
    parse("abc");
    System.out.println("A");
} catch (NumberFormatException e) {
    System.out.println("B");
}
System.out.println("C");
```

**S2.** Bu kod derlenir mi? (Metodun yanında `throws` yok.)
```java
class TodoNotFoundException extends RuntimeException {
    TodoNotFoundException(String msg) { super(msg); }
}

Todo find(int id) {
    throw new TodoNotFoundException("yok: " + id);
}
```

**S3.** Ne olur? `"devam"` yazılır mı?
```java
Optional<String> a = Optional.empty();
String s = a.orElseThrow(() -> new IllegalStateException("bos"));
System.out.println("devam");
```

**S4.** (SQL — tahmin sorusu, bilmemen normal. İpucu: `COUNT` NULL'ları saymıyordu, peki `SUM` hiç sayı bulamazsa?)
`users`: Ali, Veli. `rides`: Veli'nin 10 ve 5 km'lik iki yolculuğu var, Ali'nin hiç yok. Ali'nin `total`'ı ne olur?
```sql
SELECT u.name, SUM(r.distance) AS total
FROM users u
LEFT JOIN rides r ON r.user_id = u.id
GROUP BY u.name;
```

---

## 1. Ders

### 1.1 Problem: her masada yangın söndüren garson

Dünkü controller'ına bak:
```java
try {
    Todo todo = service.create(...);
    return ResponseEntity.created(...).body(todo);
} catch (IllegalArgumentException e) {
    return ResponseEntity.badRequest().build();
}
```
ve
```java
if (todo.isPresent()) return ResponseEntity.ok(todo.get());
else                  return ResponseEntity.notFound().build();
```
Şimdi 4 endpoint var. Proje 1'de 20 tane olacak. Her birine aynı `try/catch`'i kopyalarsın.
Yarın "400 dönünce mesaj da ekleyelim" dendiğinde 20 yeri değiştirirsin.

Benzetme: restoranda her garson, müşteri şikayet edince **kendisi** çözmeye çalışıyor.
Daha iyisi: bir **şikayet masası** kur. Garson sorunla karşılaşınca sadece "şikayet masasına gidin" der.
Masa her şikayet türü için ne yapılacağını bilir: "yemek soğuk → yenisi", "yanlış sipariş → iade".

Spring'deki şikayet masası: **`@RestControllerAdvice`**.

### 1.2 Hata nasıl şikayet masasına ulaşır?

Java'da bir exception fırlatılınca, onu yakalayan bir `catch` bulana kadar **yukarı tırmanır** (S1'de gördüğün şey):
```
Service  →  throw new IllegalArgumentException("Title is blank")
   ↑ yakalayan yok
Controller  →  try/catch yok, o da bırakır
   ↑
Spring  →  "Bu exception'ı kim karşılıyor?" diye @RestControllerAdvice sınıfına bakar
           @ExceptionHandler(IllegalArgumentException.class) olan metodu bulur, çalıştırır
           Metodun döndürdüğü ResponseEntity = istemciye giden cevap
```
Hiçbir handler yoksa Spring **500 Internal Server Error** döner (Görev A'da göreceksin).

### 1.3 Boş 400 yetmez: hata gövdesi

`ResponseEntity.badRequest().build()` → body boş. İstemci "400 aldım ama **neden**?" diye kalır.
Çözüm: hata için de küçük bir record, Spring onu JSON'a çevirir:
```json
{ "status": 400, "message": "Title is blank" }
```

### 1.4 Kendi exception'ın: `TodoNotFoundException`

Bugüne kadar "bulunamadı" bilgisi `Optional.empty()` olarak controller'a kadar geliyordu, controller da `if/else` ile 404'e çeviriyordu.
Yeni yol: service bulamazsa **kendisi fırlatır** (S3'teki `orElseThrow`). Controller sadece mutlu yolu yazar.
Şikayet masası `TodoNotFoundException` görünce 404 döner.

`RuntimeException`'dan türettiğimiz için (S2) metotlara `throws` yazmak gerekmez.

### 1.5 Validation: kapıdaki güvenlik

Service'te `if (title == null || title.isBlank())` diye elle kontrol yazıyorsun.
Her request record'u için bunu tekrar tekrar yazmak yerine kuralı **alanın üstüne etiket** olarak koyarsın:
```java
public record CreateTodoRequest(@NotBlank String title, @Positive int userId) { }
```
Controller'da `@Valid` dersen Spring, body'yi record'a çevirdikten **hemen sonra** ve senin metodun çalışmadan **önce** etiketleri kontrol eder.
Kural bozuksa metodun hiç çalışmaz; Spring `MethodArgumentNotValidException` fırlatır → şikayet masasına gider.

Benzetme: kulüp kapısındaki güvenlik. Kimliği olmayan (boş title) içeri (service'e) hiç giremez.

| Etiket      | Anlamı                                      |
| ----------- | ------------------------------------------- |
| `@NotBlank` | null değil, boş değil, sadece boşluk değil  |
| `@Positive` | 0'dan büyük                                 |
| `@Valid`    | "bu parametreyi kontrol et" (controller'da) |

Bu etiketler Spring'in içinde gelmez, ayrı bir bağımlılık lazım: `spring-boot-starter-validation`.

### Kağıda Yaz

```
Exception yakalanmazsa yukarı tırmanır → Spring → @RestControllerAdvice
@ExceptionHandler(X.class) metodu → döndürdüğü ResponseEntity = cevap
Handler yoksa → 500
Hata body'si: record ErrorResponse(status, message)
Bulunamadı → service fırlatır (orElseThrow), handler 404 yapar
@NotBlank/@Positive record alanına, @Valid controller parametresine
Kural bozuksa metot hiç çalışmaz → MethodArgumentNotValidException
```

---

## 2. Görev A — Problemi gör

`postTodo` içindeki `try/catch`'i **kaldır**, sadece `try` içindeki iki satır kalsın.
Uygulamayı yeniden başlat, Postman'den gönder:
```json
POST /todos   { "title": "   ", "userId": 1 }
```
- **A1:** status kodu ___ , neden? ___

---

## 3. Görev B — Şikayet masası (`IllegalArgumentException` → 400)

### Record: `ErrorResponse` (yeni dosya)
- Alanlar: `int status`, `String message`

### Sınıf: `GlobalExceptionHandler` (yeni dosya)
- Etiket: `@RestControllerAdvice`
- Metot: `ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException e)`
  - Etiket: `@ExceptionHandler(IllegalArgumentException.class)`
  - Döner: 400, body = `new ErrorResponse(400, e.getMessage())`

Test (Postman):
- **B1:** `{ "title": "   ", "userId": 1 }` → status ___ , body ___
- **B2:** `{ "title": "a", "userId": 0 }` → status ___ , body ___

---

## 4. Görev C — `TodoNotFoundException` (→ 404)

### Sınıf: `TodoNotFoundException` (yeni dosya)
- `extends RuntimeException`
- Constructor: `TodoNotFoundException(int id)` → `super("Todo not found: " + id)`

### `TodoService` değişiklikleri
- `findById`: dönüş tipi `Optional<Todo>` → **`Todo`**. Bulamazsa `TodoNotFoundException` fırlatır.
- `delete`: dönüş tipi `boolean` → **`void`**. Silinecek yoksa `TodoNotFoundException` fırlatır.

### `GlobalExceptionHandler`'a ekle
- `handleNotFound(TodoNotFoundException e)` → 404, body = `ErrorResponse(404, mesaj)`
- 404 için hazır kısayol body almaz; şunu kullan: `ResponseEntity.status(HttpStatus.NOT_FOUND).body(...)`

### `TodoController` değişiklikleri
- `GET /todos/{id}`: dönüş tipi **`Todo`**, tek satır. `if/else` yok.
- `DELETE /todos/{id}`: service'i çağır, `204` dön. `if/else` yok.

Test:
- **C1:** `GET /todos/2` → ___ , `GET /todos/99` → status ___ , body ___
- **C2:** `DELETE /todos/99` → status ___ , body ___
- **C3:** `GET /todos/2` metodunda artık `ResponseEntity` yok. Status 200'ü kim koyuyor? ___

---

## 5. Görev D — Validation

### `pom.xml`
Mevcut `spring-boot-starter-webmvc` bağımlılığının **altına** ekle, sonra Maven'i yenile (IntelliJ'de sağ üstteki "M" ikonu / Load Maven Changes):
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

### `CreateTodoRequest`
- `title` → `@NotBlank`
- `userId` → `@Positive`
- import'lar: `jakarta.validation.constraints.*`

### `TodoController`
- `postTodo` parametresi: `@Valid @RequestBody CreateTodoRequest req` (`jakarta.validation.Valid`)

Test (handler eklemeden önce):
- **D1:** `{ "title": "   ", "userId": 1 }` → status ___ , body'de mesaj var mı? ___

### `GlobalExceptionHandler`'a ekle
- `handleValidation(MethodArgumentNotValidException e)` → 400
- İlk hatalı alanı almak için:
  - `e.getBindingResult().getFieldErrors().get(0)` → bir `FieldError`
  - onun `getField()` → `"title"`, `getDefaultMessage()` → `"must not be blank"`
- message = alan adı + boşluk + mesaj

Test:
- **D2:** `{ "title": "   ", "userId": 1 }` → body ___
- **D3:** `{ "title": "a", "userId": 0 }` → body ___
- **D4:** `{ "userId": 1 }` (title hiç yok) → body ___
- **D5:** D2'de service'teki `"Title is blank"` mesajını görmedin. Neden? ___

---

## 6. Görev E — LeetCode

- **E1:** LeetCode 21 — Merge Two Sorted Lists (linked list, Gün 44-45'in devamı)
- **E2:** LeetCode SQL 1407 — Top Travellers (LEFT JOIN + SUM + S4'teki NULL)

---

## ✅ Gün Sonu

- [ ] Controller'da hiç `try/catch` ve `isPresent` kalmadı
- [ ] 400/404 cevaplarında `{status, message}` body'si var
- [ ] `@Valid` + `@NotBlank` / `@Positive` çalışıyor
- [ ] LC 21 + SQL 1407 accepted
- [ ] Commit + push, ILERLEME.md
