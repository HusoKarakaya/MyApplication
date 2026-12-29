# Güvenlik kuralı testleri

`firestore.rules` dosyasını Firebase emülatöründe, gerçek projeye dokunmadan test eder
(giriş yapmayan okuyamaz, başkasının adresi okunamaz, başkasının ilanı değiştirilemez vb.).

Gerekenler: Node.js 20+ ve Java 21.

```
cd kural-testleri
npm install
npm test
```
