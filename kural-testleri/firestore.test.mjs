import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { readFileSync } from 'node:fs';
import { doc, getDoc, getDocs, setDoc, updateDoc, deleteDoc, writeBatch, addDoc, collection, query, where, increment, deleteField, documentId, orderBy, getCountFromServer } from 'firebase/firestore';

const env = await initializeTestEnvironment({
  projectId: 'demo-tarim',
  firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8085 },
});
const ilan = (uid, extra = {}) => ({ kullaniciId: uid, urunAdi: 'Domates', urunCinsi: 'Salkım', kategori: 'Sebze',
  miktar: '100', birim: 'Kg', sehir: 'İzmir', fiyat: '25', aciklama: 'Taze', ilanTarihi: Date.now(), fotoBase64: '', ...extra });
let ok = 0, fail = 0;
async function t(name, p) { try { await p; ok++; console.log('✓', name); } catch (e) { fail++; console.log('✗', name, e.message); } }

await env.withSecurityRulesDisabled(async c => {
  const db = c.firestore();
  await setDoc(doc(db, 'kullanicilar/ali'), { adSoyad: 'Ali', telefon: '0555', email: 'a@x.com', adres: 'Ev adresi' });
  await setDoc(doc(db, 'ilanlar/i1'), ilan('ali'));
});
const ali = env.authenticatedContext('ali').firestore();
const veli = env.authenticatedContext('veli').firestore();
const anon = env.unauthenticatedContext().firestore();

await t('girişsiz ilan okunamaz', assertFails(getDoc(doc(anon, 'ilanlar/i1'))));
await t('giriş yapan ilan okur', assertSucceeds(getDoc(doc(veli, 'ilanlar/i1'))));
await t('başkasının kullanicilar belgesi (adres) okunamaz', assertFails(getDoc(doc(veli, 'kullanicilar/ali'))));
await t('kendi kullanicilar belgesini okur', assertSucceeds(getDoc(doc(ali, 'kullanicilar/ali'))));
// Kayıt akışı: batch ile kullanicilar + saticilar
await t('kayıt batch', (async () => { const b = writeBatch(veli);
  b.set(doc(veli, 'kullanicilar/veli'), { adSoyad: 'Veli', telefon: '+90 (555) 123 45 67', email: 'v@x.com', adres: 'Adres' });
  b.set(doc(veli, 'saticilar/veli'), { adSoyad: 'Veli', telefon: '+90 (555) 123 45 67' }); return assertSucceeds(b.commit()); })());
await t('saticilar belgesine adres eklenemez', assertFails(setDoc(doc(veli, 'saticilar/veli'), { adSoyad: 'V', telefon: '1', adres: 'x' })));
await t('başkasının satıcı profili yazılamaz', assertFails(setDoc(doc(veli, 'saticilar/ali'), { adSoyad: 'V', telefon: '1' })));
await t('satıcı profili okunur', assertSucceeds(getDoc(doc(veli, 'saticilar/veli'))));
// Profil düzenleme batch: update + set
await t('profil düzenle batch', (async () => { const b = writeBatch(veli);
  b.update(doc(veli, 'kullanicilar/veli'), { adSoyad: 'Veli K', telefon: '0555', adres: 'Yeni' });
  b.set(doc(veli, 'saticilar/veli'), { adSoyad: 'Veli K', telefon: '0555' }); return assertSucceeds(b.commit()); })());
// İlanlar
await t('kendi adına ilan ekler', assertSucceeds(addDoc(collection(veli, 'ilanlar'), ilan('veli'))));
await t('başkası adına ilan eklenemez', assertFails(addDoc(collection(veli, 'ilanlar'), ilan('ali'))));
await t('geçersiz kategori reddedilir', assertFails(addDoc(collection(veli, 'ilanlar'), ilan('veli', { kategori: 'X' }))));
await t('boş ürün adı reddedilir', assertFails(addDoc(collection(veli, 'ilanlar'), ilan('veli', { urunAdi: '' }))));
await t('bilinmeyen alan reddedilir', assertFails(addDoc(collection(veli, 'ilanlar'), ilan('veli', { admin: true }))));
await t('stok güncelleme (sahibi)', assertSucceeds(updateDoc(doc(ali, 'ilanlar/i1'), { miktar: '50', birim: 'Ton', fiyat: '30', aciklama: 'x', guncellemeTarihi: Date.now() })));
await t('başkası güncelleyemez', assertFails(updateDoc(doc(veli, 'ilanlar/i1'), { fiyat: '1' })));
await t('sahibi kullaniciId değiştiremez', assertFails(updateDoc(doc(ali, 'ilanlar/i1'), { kullaniciId: 'veli' })));
await t('sahibi ürün adını değiştiremez', assertFails(updateDoc(doc(ali, 'ilanlar/i1'), { urunAdi: 'Biber' })));
await t('başkası silemez', assertFails(deleteDoc(doc(veli, 'ilanlar/i1'))));
await t('sahibi siler', assertSucceeds(deleteDoc(doc(ali, 'ilanlar/i1'))));
// Çoklu fotoğraf: ilan + fotolar alt koleksiyonu tek batch'te
const fotoliIlan = ilan('veli', { fotoOnizleme: 'b'.repeat(50000), fotoSayisi: 2 });
delete fotoliIlan.fotoBase64;
await t('ilan + 2 fotoğraf tek batch', (async () => { const b = writeBatch(veli);
  b.set(doc(veli, 'ilanlar/f1'), fotoliIlan);
  b.set(doc(veli, 'ilanlar/f1/fotolar/0'), { veri: 'a'.repeat(600000), sira: 0 });
  b.set(doc(veli, 'ilanlar/f1/fotolar/1'), { veri: 'a'.repeat(600000), sira: 1 });
  return assertSucceeds(b.commit()); })());
await t('fotoğraflar okunur', assertSucceeds(getDoc(doc(ali, 'ilanlar/f1/fotolar/0'))));
await t('başkasının ilanına fotoğraf eklenemez', assertFails(setDoc(doc(ali, 'ilanlar/f1/fotolar/2'), { veri: 'x', sira: 2 })));
await t('6. fotoğraf eklenemez', assertFails(setDoc(doc(veli, 'ilanlar/f1/fotolar/5'), { veri: 'x', sira: 5 })));
await t('çok büyük fotoğraf reddedilir', assertFails(setDoc(doc(veli, 'ilanlar/f1/fotolar/3'), { veri: 'a'.repeat(1000001), sira: 3 })));
await t('fotoğraf değiştirilemez', assertFails(setDoc(doc(veli, 'ilanlar/f1/fotolar/0'), { veri: 'y', sira: 0 })));
await t('çok büyük önizleme reddedilir', assertFails(addDoc(collection(veli, 'ilanlar'), ilan('veli', { fotoOnizleme: 'a'.repeat(100001) }))));
await t('başkası fotoğraf silemez', assertFails(deleteDoc(doc(ali, 'ilanlar/f1/fotolar/0'))));
await t('sahibi ilanı fotoğraflarıyla siler', (async () => { const b = writeBatch(veli);
  b.delete(doc(veli, 'ilanlar/f1/fotolar/0')); b.delete(doc(veli, 'ilanlar/f1/fotolar/1')); b.delete(doc(veli, 'ilanlar/f1'));
  return assertSucceeds(b.commit()); })());
// Favoriler
await t('kendi favorisini ekler', assertSucceeds(setDoc(doc(veli, 'kullanicilar/veli/favoriler/x1'), { eklenmeTarihi: Date.now() })));
await t('kendi favorilerini okur', assertSucceeds(getDoc(doc(veli, 'kullanicilar/veli/favoriler/x1'))));
await t('başkasının favorileri okunamaz', assertFails(getDoc(doc(ali, 'kullanicilar/veli/favoriler/x1'))));
await t('başkasına favori eklenemez', assertFails(setDoc(doc(ali, 'kullanicilar/veli/favoriler/x2'), { eklenmeTarihi: 1 })));
await t('favoriden çıkarır', assertSucceeds(deleteDoc(doc(veli, 'kullanicilar/veli/favoriler/x1'))));
// Şikâyetler
await t('şikâyet oluşturur', assertSucceeds(addDoc(collection(veli, 'sikayetler'), { ilanId: 'i9', sikayetEden: 'veli', sebep: 'Dolandırıcılık şüphesi', tarih: Date.now() })));
await t('başkası adına şikâyet edilemez', assertFails(addDoc(collection(veli, 'sikayetler'), { ilanId: 'i9', sikayetEden: 'ali', sebep: 'Diğer', tarih: 1 })));
await t('listede olmayan sebep reddedilir', assertFails(addDoc(collection(veli, 'sikayetler'), { ilanId: 'i9', sikayetEden: 'veli', sebep: 'x', tarih: 1 })));
await t('şikâyetler okunamaz', assertFails(getDoc(doc(veli, 'sikayetler/herhangi'))));
// Değerlendirmeler
const deg = (satici, puanlayan, extra = {}) => ({ saticiId: satici, puanlayanId: puanlayan, puanlayanAdi: 'Veli', puan: 5, yorum: 'Çok iyi', tarih: Date.now(), ...extra });
await t('satıcıyı değerlendirir', assertSucceeds(setDoc(doc(veli, 'degerlendirmeler/ali_veli'), deg('ali', 'veli'))));
await t('değerlendirmeyi günceller', assertSucceeds(setDoc(doc(veli, 'degerlendirmeler/ali_veli'), deg('ali', 'veli', { puan: 3 }))));
await t('değerlendirmeler okunur', assertSucceeds(getDoc(doc(ali, 'degerlendirmeler/ali_veli'))));
await t('kendini değerlendiremez', assertFails(setDoc(doc(veli, 'degerlendirmeler/veli_veli'), deg('veli', 'veli'))));
await t('başkası adına değerlendiremez', assertFails(setDoc(doc(veli, 'degerlendirmeler/ali_x'), deg('ali', 'x'))));
await t('yanlış belge kimliği reddedilir', assertFails(setDoc(doc(veli, 'degerlendirmeler/ali_baska'), deg('ali', 'veli'))));
await t('6 puan reddedilir', assertFails(setDoc(doc(veli, 'degerlendirmeler/ali_veli'), deg('ali', 'veli', { puan: 6 }))));
await t('başkasının değerlendirmesi silinemez', assertFails(deleteDoc(doc(ali, 'degerlendirmeler/ali_veli'))));
// Mesajlaşma: ali'nin ilanına veli yazıyor, ayse dışarıda
await env.withSecurityRulesDisabled(async c => { await setDoc(doc(c.firestore(), 'ilanlar/m1'), ilan('ali')); });
const ayse = env.authenticatedContext('ayse').firestore();
const sohbet = (extra = {}) => ({ ilanId: 'm1', ilanAdi: 'Domates', saticiId: 'ali', aliciId: 'veli', saticiAdi: 'Ali', aliciAdi: 'Veli',
  katilimcilar: ['ali', 'veli'], sonMesaj: 'Merhaba', sonTarih: Date.now(), sonGonderen: 'veli', ...extra });
await t('olmayan sohbet sorgulanabilir', assertSucceeds(getDoc(doc(veli, 'sohbetler/m1_veli'))));
await t('alıcı ilk mesajla sohbet açar', (async () => { const b = writeBatch(veli);
  b.set(doc(veli, 'sohbetler/m1_veli'), sohbet());
  b.set(doc(veli, 'sohbetler/m1_veli/mesajlar/a1'), { gonderen: 'veli', metin: 'Merhaba', tarih: Date.now() });
  return assertSucceeds(b.commit()); })());
await t('satıcı sohbeti görür', assertSucceeds(getDoc(doc(ali, 'sohbetler/m1_veli'))));
await t('satıcı mesajları okur', assertSucceeds(getDocs(collection(ali, 'sohbetler/m1_veli/mesajlar'))));
await t('satıcı cevap yazar', (async () => { const b = writeBatch(ali);
  b.update(doc(ali, 'sohbetler/m1_veli'), { sonMesaj: 'Buyrun', sonTarih: Date.now(), sonGonderen: 'ali' });
  b.set(doc(ali, 'sohbetler/m1_veli/mesajlar/a2'), { gonderen: 'ali', metin: 'Buyrun', tarih: Date.now() });
  return assertSucceeds(b.commit()); })());
await t('sohbet listesi sorgusu (array-contains)', assertSucceeds(getDocs(query(collection(veli, 'sohbetler'), where('katilimcilar', 'array-contains', 'veli')))));
await t('başkasının sohbeti okunamaz', assertFails(getDoc(doc(ayse, 'sohbetler/m1_veli'))));
await t('başkası mesajları okuyamaz', assertFails(getDocs(collection(ayse, 'sohbetler/m1_veli/mesajlar'))));
await t('başkası mesaj yazamaz', assertFails(setDoc(doc(ayse, 'sohbetler/m1_veli/mesajlar/x'), { gonderen: 'ayse', metin: 'x', tarih: 1 })));
await t('başkası adına mesaj yazılamaz', assertFails(setDoc(doc(veli, 'sohbetler/m1_veli/mesajlar/x'), { gonderen: 'ali', metin: 'x', tarih: 1 })));
await t('satıcıyı yanlış gösteren sohbet açılamaz', assertFails(setDoc(doc(ayse, 'sohbetler/m1_ayse'),
  sohbet({ aliciId: 'ayse', saticiId: 'veli', katilimcilar: ['veli', 'ayse'], sonGonderen: 'ayse' }))));
await t('kendi ilanına sohbet açılamaz', assertFails(setDoc(doc(ali, 'sohbetler/m1_ali'),
  sohbet({ aliciId: 'ali', katilimcilar: ['ali', 'ali'], sonGonderen: 'ali' }))));
await t('sohbetin tarafları değiştirilemez', assertFails(updateDoc(doc(veli, 'sohbetler/m1_veli'), { katilimcilar: ['veli', 'ayse'] })));
await t('mesaj silinemez', assertFails(deleteDoc(doc(veli, 'sohbetler/m1_veli/mesajlar/a1'))));
// ---------------- Profil fotoğrafları ----------------
await t('kendi profil fotoğrafını yükler', assertSucceeds(setDoc(doc(veli, 'profilFotolari/veli'), { veri: 'a'.repeat(50000), tarih: Date.now() })));
await t('başkası fotoğrafı görür', assertSucceeds(getDoc(doc(ali, 'profilFotolari/veli'))));
await t('girişsiz fotoğraf görülemez', assertFails(getDoc(doc(anon, 'profilFotolari/veli'))));
await t('başkasının fotoğrafı değiştirilemez', assertFails(setDoc(doc(ali, 'profilFotolari/veli'), { veri: 'x', tarih: 1 })));
await t('çok büyük fotoğraf reddedilir', assertFails(setDoc(doc(veli, 'profilFotolari/veli'), { veri: 'a'.repeat(100001), tarih: 1 })));
await t('fotoğraf belgesine başka alan eklenemez', assertFails(setDoc(doc(veli, 'profilFotolari/veli'), { veri: 'x', tarih: 1, adres: 'y' })));
await t('başkası fotoğrafı silemez', assertFails(deleteDoc(doc(ali, 'profilFotolari/veli'))));
await t('sahibi fotoğrafı kaldırır', assertSucceeds(deleteDoc(doc(veli, 'profilFotolari/veli'))));
// ---------------- Teklifler ----------------
await env.withSecurityRulesDisabled(async c => {
  await setDoc(doc(c.firestore(), 'ilanlar/t1'), ilan('ali'));
});
const teklif = (extra = {}) => ({ ilanId: 't1', ilanAdi: 'Domates', birim: 'Kg', saticiId: 'ali', aliciId: 'veli',
  aliciAdi: 'Veli', fiyat: 22.5, miktar: 100, aciklama: 'Hafta sonu alırım', durum: 'bekliyor', tarih: Date.now(), ...extra });
const ayseT = env.authenticatedContext('ayse').firestore();
await t('olmayan teklif sorgulanabilir', assertSucceeds(getDoc(doc(veli, 'teklifler/t1_veli'))));
await t('alıcı teklif verir', assertSucceeds(setDoc(doc(veli, 'teklifler/t1_veli'), teklif())));
await t('miktarsız teklif verilebilir', assertSucceeds((async () => { const v = teklif({ aliciId: 'ayse', aliciAdi: 'Ayşe' }); delete v.miktar;
  return setDoc(doc(ayseT, 'teklifler/t1_ayse'), v); })()));
await t('başkası adına teklif verilemez', assertFails(setDoc(doc(ayseT, 'teklifler/t1_veli'), teklif())));
await t('yanlış kimlikle teklif verilemez', assertFails(setDoc(doc(veli, 'teklifler/baska_veli'), teklif())));
await t('kendi ilanına teklif verilemez', assertFails(setDoc(doc(ali, 'teklifler/t1_ali'), teklif({ aliciId: 'ali', aliciAdi: 'Ali' }))));
await t('satıcıyı yanlış gösteren teklif reddedilir', assertFails(setDoc(doc(ayseT, 'teklifler/t1_ayse2'), teklif({ aliciId: 'ayse', saticiId: 'veli' }))));
await t('sıfır fiyatlı teklif reddedilir', assertFails(setDoc(doc(env.authenticatedContext('can').firestore(), 'teklifler/t1_can'), teklif({ aliciId: 'can', fiyat: 0 }))));
await t('kabul edilmiş olarak teklif verilemez', assertFails(setDoc(doc(env.authenticatedContext('can').firestore(), 'teklifler/t1_can'), teklif({ aliciId: 'can', durum: 'kabul' }))));
await t('uzun not reddedilir', assertFails(setDoc(doc(env.authenticatedContext('can').firestore(), 'teklifler/t1_can'), teklif({ aliciId: 'can', aciklama: 'x'.repeat(301) }))));
await t('satıcı teklifi okur', assertSucceeds(getDoc(doc(ali, 'teklifler/t1_veli'))));
await t('üçüncü kişi teklifi okuyamaz', assertFails(getDoc(doc(ayseT, 'teklifler/t1_veli'))));
await t('satıcı gelen teklifleri listeler', assertSucceeds(getDocs(query(collection(ali, 'teklifler'), where('saticiId', '==', 'ali')))));
await t('alıcı verdiği teklifleri listeler', assertSucceeds(getDocs(query(collection(veli, 'teklifler'), where('aliciId', '==', 'veli')))));
await t('herkes tüm teklifleri listeleyemez', assertFails(getDocs(collection(veli, 'teklifler'))));
await t('alıcı teklifi günceller', assertSucceeds(updateDoc(doc(veli, 'teklifler/t1_veli'), { fiyat: 23, miktar: deleteField(), aciklama: '', durum: 'bekliyor', tarih: Date.now() })));
await t('alıcı kendi teklifini kabul edemez', assertFails(updateDoc(doc(veli, 'teklifler/t1_veli'), { durum: 'kabul', yanitTarihi: 1 })));
await t('alıcı satıcıyı değiştiremez', assertFails(updateDoc(doc(veli, 'teklifler/t1_veli'), { saticiId: 'ayse' })));
await t('satıcı fiyatı değiştiremez', assertFails(updateDoc(doc(ali, 'teklifler/t1_veli'), { fiyat: 50 })));
await t('üçüncü kişi yanıtlayamaz', assertFails(updateDoc(doc(ayseT, 'teklifler/t1_veli'), { durum: 'red', yanitTarihi: 1 })));
await t('satıcı teklifi kabul eder', assertSucceeds(updateDoc(doc(ali, 'teklifler/t1_veli'), { durum: 'kabul', yanitTarihi: Date.now() })));
await t('kabul edilen teklif tekrar yanıtlanamaz', assertFails(updateDoc(doc(ali, 'teklifler/t1_veli'), { durum: 'red', yanitTarihi: Date.now() })));
await t('kabul edilen teklifin fiyatı değişmez', assertFails(updateDoc(doc(veli, 'teklifler/t1_veli'), { fiyat: 10, durum: 'bekliyor', tarih: Date.now() })));
await t('kabul edilen teklif geri çekilemez', assertFails(updateDoc(doc(veli, 'teklifler/t1_veli'), { durum: 'geri_cekildi' })));
await t('alıcı bekleyen teklifi geri çeker', assertSucceeds(updateDoc(doc(ayseT, 'teklifler/t1_ayse'), { durum: 'geri_cekildi' })));
await t('geri çekilen teklif satıcıca kabul edilemez', assertFails(updateDoc(doc(ali, 'teklifler/t1_ayse'), { durum: 'kabul', yanitTarihi: 1 })));
await t('geri çekilen teklif yeniden verilebilir', assertSucceeds(updateDoc(doc(ayseT, 'teklifler/t1_ayse'), { fiyat: 21, aciklama: 'Yeni', durum: 'bekliyor', tarih: Date.now() })));
await t('satıcı teklifi reddeder', assertSucceeds(updateDoc(doc(ali, 'teklifler/t1_ayse'), { durum: 'red', yanitTarihi: Date.now() })));
await t('reddedilen teklife yeni fiyat verilebilir', assertSucceeds(updateDoc(doc(ayseT, 'teklifler/t1_ayse'), { fiyat: 24, aciklama: '', durum: 'bekliyor', tarih: Date.now() })));
await t('teklif silinemez', assertFails(deleteDoc(doc(veli, 'teklifler/t1_veli'))));
// ---------------- İlan istatistikleri ----------------
const goruntule = (db, gun = '20261229') => { const b = writeBatch(db);
  b.set(doc(db, 'ilanIstatistikleri/t1'), { saticiId: 'ali', goruntulenme: increment(1) }, { merge: true });
  b.set(doc(db, `ilanIstatistikleri/t1/gunler/${gun}`), { sayi: increment(1) }, { merge: true });
  return b.commit(); };
await t('ziyaretçi ilk görüntülenmeyi yazar', assertSucceeds(goruntule(veli)));
await t('ikinci ziyaretçi görüntülenme ekler', assertSucceeds(goruntule(ayseT)));
await t('ilan sahibi kendi görüntülenmesini yazamaz', assertFails(goruntule(ali)));
await t('sayaç birden fazla artırılamaz', assertFails(setDoc(doc(veli, 'ilanIstatistikleri/t1'), { goruntulenme: increment(5) }, { merge: true })));
await t('sayaç azaltılamaz', assertFails(setDoc(doc(veli, 'ilanIstatistikleri/t1'), { goruntulenme: increment(-1) }, { merge: true })));
await t('satıcı değiştirilemez', assertFails(setDoc(doc(veli, 'ilanIstatistikleri/t1'), { saticiId: 'veli' }, { merge: true })));
await t('günlük sayaç fazla artırılamaz', assertFails(setDoc(doc(veli, 'ilanIstatistikleri/t1/gunler/20261229'), { sayi: increment(3) }, { merge: true })));
await t('geçersiz gün anahtarı reddedilir', assertFails(goruntule(veli, 'dun')));
await t('favori +1', assertSucceeds(setDoc(doc(veli, 'ilanIstatistikleri/t1'), { saticiId: 'ali', favori: increment(1) }, { merge: true })));
await t('favori -1', assertSucceeds(setDoc(doc(veli, 'ilanIstatistikleri/t1'), { saticiId: 'ali', favori: increment(-1) }, { merge: true })));
await t('başkasının ilanına sahte satıcıyla istatistik açılamaz', assertFails(setDoc(doc(veli, 'ilanIstatistikleri/i_yok'), { saticiId: 'veli', goruntulenme: 1 })));
await t('satıcı kendi istatistiklerini listeler', assertSucceeds(getDocs(query(collection(ali, 'ilanIstatistikleri'), where('saticiId', '==', 'ali')))));
await t('satıcı günlük sayıları okur', assertSucceeds(getDocs(query(collection(ali, 'ilanIstatistikleri/t1/gunler'), where(documentId(), '>=', '20261216')))));
await t('başkası istatistik okuyamaz', assertFails(getDoc(doc(veli, 'ilanIstatistikleri/t1'))));
await t('başkası günlük sayıları okuyamaz', assertFails(getDocs(collection(veli, 'ilanIstatistikleri/t1/gunler'))));
await t('olmayan istatistik sorgulanabilir', assertSucceeds(getDoc(doc(ali, 'ilanIstatistikleri/yok'))));
await t('başkası istatistik silemez', assertFails(deleteDoc(doc(veli, 'ilanIstatistikleri/t1'))));
await t('satıcı istatistiği siler', (async () => { const b = writeBatch(ali);
  b.delete(doc(ali, 'ilanIstatistikleri/t1/gunler/20261229')); b.delete(doc(ali, 'ilanIstatistikleri/t1'));
  return assertSucceeds(b.commit()); })());
// Yönetici
await env.withSecurityRulesDisabled(async c => {
  const db = c.firestore();
  await setDoc(doc(db, 'yoneticiler/yonetici1'), {});
  await setDoc(doc(db, 'ilanlar/s1'), ilan('ali', { fotoSayisi: 1 }));
  await setDoc(doc(db, 'ilanlar/s1/fotolar/0'), { veri: 'abc', sira: 0 });
  await setDoc(doc(db, 'sikayetler/k1'), { ilanId: 's1', sikayetEden: 'veli', sebep: 'Diğer', tarih: 1 });
});
const yon = env.authenticatedContext('yonetici1').firestore();
await t('yönetici kendi kaydını görür', assertSucceeds(getDoc(doc(yon, 'yoneticiler/yonetici1'))));
await t('kimse kendini yönetici yapamaz', assertFails(setDoc(doc(veli, 'yoneticiler/veli'), {})));
await t('normal kullanıcı şikâyetleri okuyamaz', assertFails(getDocs(collection(veli, 'sikayetler'))));
await t('yönetici şikâyetleri listeler', assertSucceeds(getDocs(collection(yon, 'sikayetler'))));
await t('yönetici şikâyeti kapatır', assertSucceeds(updateDoc(doc(yon, 'sikayetler/k1'), { durum: 'incelendi', inceleyen: 'yonetici1', incelemeTarihi: Date.now() })));
await t('normal kullanıcı şikâyeti kapatamaz', assertFails(updateDoc(doc(veli, 'sikayetler/k1'), { durum: 'incelendi', inceleyen: 'veli', incelemeTarihi: 1 })));
await t('yönetici şikâyetin sebebini değiştiremez', assertFails(updateDoc(doc(yon, 'sikayetler/k1'), { sebep: 'x' })));
await t('yönetici ilanı fotoğraflarıyla kaldırır', (async () => { const b = writeBatch(yon);
  b.delete(doc(yon, 'ilanlar/s1/fotolar/0')); b.delete(doc(yon, 'ilanlar/s1'));
  return assertSucceeds(b.commit()); })());
await t('yönetici başkasının ilanını değiştiremez', assertFails(updateDoc(doc(yon, 'ilanlar/m1'), { fiyat: '1' })));
// Yönetici istatistikleri: teklifleri sayar ama değiştiremez
await t('yönetici teklifleri sayar', assertSucceeds(getCountFromServer(collection(yon, 'teklifler'))));
await t('yönetici bir teklifi okur', assertSucceeds(getDoc(doc(yon, 'teklifler/t1_veli'))));
await t('normal kullanıcı tüm teklifleri listeleyemez', assertFails(getDocs(collection(ayseT, 'teklifler'))));
await t('yönetici teklifi değiştiremez', assertFails(updateDoc(doc(yon, 'teklifler/t1_veli'), { durum: 'kabul', yanitTarihi: Date.now() })));
await t('yönetici ilanları sayar', assertSucceeds(getCountFromServer(collection(yon, 'ilanlar'))));
await t('yönetici şikâyetleri sayar', assertSucceeds(getCountFromServer(query(collection(yon, 'sikayetler'), where('durum', '==', 'incelendi')))));
// İlan yenileme (30 gün)
await env.withSecurityRulesDisabled(async c => {
  await setDoc(doc(c.firestore(), 'ilanlar/y1'), ilan('ali', { ilanTarihi: Date.now() - 40 * 86400000 }));
});
await t('sahibi ilanını yeniler', assertSucceeds(updateDoc(doc(ali, 'ilanlar/y1'), { yenilenmeTarihi: Date.now(), guncellemeTarihi: Date.now() })));
await t('ileri tarihli yenileme reddedilir', assertFails(updateDoc(doc(ali, 'ilanlar/y1'), { yenilenmeTarihi: Date.now() + 90 * 86400000 })));
await t('yazı olarak yenileme reddedilir', assertFails(updateDoc(doc(ali, 'ilanlar/y1'), { yenilenmeTarihi: 'bugün' })));
await t('başkası ilanı yenileyemez', assertFails(updateDoc(doc(veli, 'ilanlar/y1'), { yenilenmeTarihi: Date.now() })));
await t('yenileme tarihiyle ilan eklenir', assertSucceeds(addDoc(collection(veli, 'ilanlar'), ilan('veli', { yenilenmeTarihi: Date.now() }))));
await t('yeni ilanlar tarihe göre sorgulanır', assertSucceeds(getDocs(query(collection(veli, 'ilanlar'), where('ilanTarihi', '>', Date.now() - 86400000)))));
// Kayıtlı aramalar
const arama = (extra = {}) => ({ aranan: 'domates', kategori: 'Sebze', sehir: 'İzmir', olusturma: Date.now(), sonBakis: Date.now(), ...extra });
await t('aramasını kaydeder', assertSucceeds(setDoc(doc(veli, 'kullanicilar/veli/kayitliAramalar/a1'), arama())));
await t('boş kelimeyle arama kaydedilir', assertSucceeds(setDoc(doc(veli, 'kullanicilar/veli/kayitliAramalar/a2'), arama({ aranan: '' }))));
await t('kendi aramalarını listeler', assertSucceeds(getDocs(collection(veli, 'kullanicilar/veli/kayitliAramalar'))));
await t('başkasının aramaları okunamaz', assertFails(getDocs(collection(ali, 'kullanicilar/veli/kayitliAramalar'))));
await t('başkasına arama kaydedilemez', assertFails(setDoc(doc(ali, 'kullanicilar/veli/kayitliAramalar/a3'), arama())));
await t('bilinmeyen alanlı arama reddedilir', assertFails(setDoc(doc(veli, 'kullanicilar/veli/kayitliAramalar/a4'), arama({ bildirim: true }))));
await t('çok uzun arama reddedilir', assertFails(setDoc(doc(veli, 'kullanicilar/veli/kayitliAramalar/a5'), arama({ aranan: 'x'.repeat(201) }))));
await t('eksik alanlı arama reddedilir', assertFails(setDoc(doc(veli, 'kullanicilar/veli/kayitliAramalar/a6'), { aranan: 'x', kategori: 'Sebze', sehir: 'İzmir' })));
await t('son bakış güncellenir', assertSucceeds(updateDoc(doc(veli, 'kullanicilar/veli/kayitliAramalar/a1'), { sonBakis: Date.now() })));
await t('arama ölçütü sonradan değiştirilemez', assertFails(updateDoc(doc(veli, 'kullanicilar/veli/kayitliAramalar/a1'), { aranan: 'biber' })));
await t('başkası aramayı silemez', assertFails(deleteDoc(doc(ali, 'kullanicilar/veli/kayitliAramalar/a1'))));
await t('aramasını siler', assertSucceeds(deleteDoc(doc(veli, 'kullanicilar/veli/kayitliAramalar/a1'))));
console.log(`\n${ok} geçti, ${fail} başarısız`);
await env.cleanup(); process.exit(fail ? 1 : 0);
