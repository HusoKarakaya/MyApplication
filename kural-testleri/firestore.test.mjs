import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { readFileSync } from 'node:fs';
import { doc, getDoc, getDocs, setDoc, updateDoc, deleteDoc, writeBatch, addDoc, collection, query, where } from 'firebase/firestore';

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
console.log(`\n${ok} geçti, ${fail} başarısız`);
await env.cleanup(); process.exit(fail ? 1 : 0);
