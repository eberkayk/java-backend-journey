# Hafta 12 · Gün 5 (Gün 72) — Git: branch, pull request, conflict

**Bugünün hedefi:**
1. Yeni bir özelliği `master`'da değil, ayrı bir branch'te yazmak.
2. GitHub'da pull request açıp birleştirmek.
3. Bilerek bir conflict çıkarıp çözmek.
4. LeetCode + SQL + mülakat soruları.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de. (ORD-6'nın service metodu hariç: o ipuçsuz.)

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Service metodu satırı kilitleyerek okuyor ama üstünde `@Transactional` yok:
```java
public Product changePrice(int productId, BigDecimal price) {
    Optional<Product> product = repo.findWithLockById(productId);   // @Lock(PESSIMISTIC_WRITE)
    ...
}
```
İstek gelince ne olur?

**S2.** `GET /products/1` cevabı Redis'te duruyor. Fiyatı değiştiren metotta `@CacheEvict` yok. Fiyat 100'den 150'ye çıktı.
Hemen ardından `GET /products/1` hangi fiyatı döner? Veritabanında hangi fiyat var?

**S3.** Sıralı dizide 7'yi arıyoruz:
```java
int[] nums = {7};
int left = 0;
int right = nums.length - 1;
while (left < right) {
    int mid = (left + right) / 2;
    if (nums[mid] == 7) return mid;
    if (nums[mid] < 7) left = mid + 1;
    else right = mid - 1;
}
return -1;
```
Ne döner? Hangi satır nasıl değişmeli?

---

## Görev A — Branch'te ilk özellik

**Branch:** Projenin ayrı ilerleyen kopyası gibi davranan bir commit çizgisi. Branch'te yaptığın commit `master`'ı değiştirmez.

**Neden:** Takımda herkes doğrudan `master`'a yazarsa yarım kalan kod herkesi bozar. İş branch'te biter, kontrol edilir, sonra `master`'a alınır.

**A1.** Bekleyen commit'i gönder: `git push`

**A2.** Yeni branch aç ve ona geç:
```
git switch -c ord-6-delete-product
git branch
```
`-c`: create, yani oluştur. `git branch` çıktısında yıldız, bulunduğun branch'i gösterir.

**A3.** Ticket ORD-6: Ürün silme
```
DELETE /products/{id}
    → 204
    → ürün yok                      404
    → ürünün siparişi var           409
```
- Service metodu, boş sayfadan ve ipuçsuz: `public void delete(int productId)`
- Silinen ürün, ardından gelen `GET /products/{id}` isteğinde 404 dönmeli.

**A4.** Commit: `feat: add product deletion`

**A5.** `git switch master` yap, `ProductService`'e bak. Sonra `git switch ord-6-delete-product` ile geri dön.

---

## Görev B — Pull request

**Pull request (PR):** "Branch'imdeki değişiklikleri `master`'a al" isteği. GitHub'da açılır. Takım kodu orada okur, yorum yazar, testler orada çalışır.

**B1.** Branch'i GitHub'a gönder:
```
git push -u origin ord-6-delete-product
```
`-u`: bu branch'i GitHub'dakine bağlar. Sonraki seferlerde sadece `git push` yeter.

**B2.** GitHub'da PR aç, açıklama yaz, **Files changed** sekmesinde kendi kodunu oku.
**B3.** CI'nin bitmesini bekle, **Merge pull request**.
**B4.** Bilgisayarındaki `master`'ı güncelle:
```
git switch master
git pull
```

---

## Görev C — Conflict

**Conflict:** İki branch aynı satırı farklı değiştirmiş. Git hangisinin doğru olduğunu bilemez, sana sorar.

Senaryo: cache süresi şu an 10 dakika. Bir kişi 5, başka biri 30 yapıyor. İkisini de sen oynayacaksın.

**C1.** `master`'dan `cache-ttl-5m` branch'i: `10m` → `5m`, commit, push.
**C2.** Tekrar `master`'a dön, oradan `cache-ttl-30m` branch'i: `10m` → `30m`, commit, push.
**C3.** İkisi için de PR aç. Önce 5m olanı birleştir. Diğer PR'da ne yazıyor?
**C4.** Çözüm, `cache-ttl-30m` branch'inde:
```
git switch master
git pull
git switch cache-ttl-30m
git merge master
```
Dosyada şunu göreceksin:
```
<<<<<<< HEAD
spring.cache.redis.time-to-live=30m      ← bulunduğun branch
=======
spring.cache.redis.time-to-live=5m       ← master'dan gelen
>>>>>>> master
```
**C5.** Takımın kararı: **15 dakika**. Üç işaret satırını da sil, geriye tek doğru satır kalsın. Sonra:
```
git add projects/order-api/src/main/resources/application.properties
git commit --no-edit
git push
```
`--no-edit`: hazır merge mesajını kullan, editör açma. Vazgeçmek istersen commit'ten önce: `git merge --abort`

**C6.** PR'ı birleştir, `master`'ı güncelle, işi biten branch'leri sil: `git branch -d <branch>`

---

## Görev D — Algoritma + SQL

**D1.** LeetCode **35 — Search Insert Position** (Easy).
**D2.** LeetCode SQL **585 — Investments in 2016** (Medium, PostgreSQL).

---

## Görev E — Mülakat provası

Mülakatta sorulmuş gibi, 3-4 cümleyle cevapla.

**M1.** Takımda sana yeni bir özellik verildi. Kod `master`'a girene kadar Git'te hangi adımları izlersin? Conflict çıkarsa ne yaparsın?
**M2.** `merge` ile `rebase` arasındaki fark nedir? (Derste işlemedik, bilmemen normal. Bilmiyorsan söyle, anlatacağım.)

---

## Kağıda Yaz

```
GIT: BRANCH, PR, CONFLICT
git switch -c isim      -> yeni branch aç ve geç
git switch master       -> var olan branch'e geç
git push -u origin isim -> branch'i GitHub'a ilk kez gönder
PR: branch'i master'a alma isteği; kod okunur, CI çalışır, sonra merge
Merge'den sonra: git switch master + git pull
Conflict: iki branch aynı satırı farklı değiştirmiş
  <<<<<<< HEAD  benim branch'im  =======  gelen  >>>>>>> master
Çözüm: git merge master -> doğru hâlini yaz, işaretleri sil -> add -> commit -> push
git merge --abort       -> merge'den vazgeç (commit'ten önce)
```

---

## Gün Sonu

- [x] S1–S3
- [x] A: ORD-6 kendi branch'inde çalışıyor
- [x] B: PR açıldı ve birleşti
- [x] C: conflict çözüldü, `master`'da 15m yazıyor
- [x] D1, D2 Accepted
- [x] E: M1, M2
- [x] Commit + push
- [ ] 2-3 iş başvurusu
- [x] ILERLEME.md Gün 72
