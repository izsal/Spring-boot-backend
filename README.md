# TransactionManagement

Latihan REST API Spring Boot untuk mencatat transaksi per user. Mulai dengan [api.http](api.http) di IntelliJ IDEA. File ini berisi 14 request berurutan dari register sampai pengujian token setelah logout.

## Menjalankan aplikasi

1. Gunakan JDK 25 atau lebih baru. Proyek ini diuji dengan JDK 27 dan PostgreSQL 16. Jalankan perintah dari folder yang berisi `pom.xml`.
2. Siapkan database PostgreSQL bernama `transactions`. Jika belum ada, jalankan `CREATE DATABASE transactions;` lewat koneksi ke database `postgres`. Migrasi pertama memakai ekstensi `uuid-ossp`.
3. Secara default, aplikasi terhubung ke `localhost:5432` sebagai `postgres`. Simpan pengaturan lokal di `application-local.properties` di sebelah `pom.xml`. File ini diabaikan Git. Jika file sudah ada, gunakan pengaturan yang sesuai dengan database lokalmu.

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/transactions
spring.datasource.username=postgres
spring.datasource.password=GANTI_DENGAN_PASSWORD_LOKAL
```

Alternatifnya, isi variabel lingkungan `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, dan `SPRING_DATASOURCE_PASSWORD`.

```bash
# Khusus macOS dengan OpenJDK dari Homebrew jika terminal masih memakai Java 17
export JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home
./mvnw -v
./mvnw spring-boot:run
```

Di IntelliJ, pilih JDK yang sesuai untuk Project SDK dan Maven Runner, lakukan reload Maven, lalu jalankan `TransactionManagementApplication` dengan working directory di root proyek. Aplikasi mendengarkan di `http://127.0.0.1:8080`.

Flyway menjalankan migrasi saat aplikasi dimulai. V1 membuat tabel awal. V2 mengubah `amount` dari `BIGINT` ke `NUMERIC(21,2)` dan menambahkan relasi ke user. V3 menambahkan data autentikasi. Jika database lama berisi data penting, buat cadangan lebih dulu. Untuk skema lama tanpa riwayat Flyway, periksa kesesuaiannya dengan V1 sebelum melakukan baseline.

## Menggunakan token di Swagger UI

1. Buka [Swagger UI](http://localhost:8080/docs). Jika belum punya akun, jalankan `POST /api/auth/register`.
2. Pada `POST /api/auth/login`, pilih **Try it out**, isi username dan password, lalu klik **Execute**.
3. Salin nilai `accessToken` tanpa tanda kutip. Klik **Authorize** di bagian atas halaman, tempel token tanpa awalan `Bearer `, lalu pilih **Authorize** dan **Close**.
4. Jalankan `GET /api/auth/me` untuk memeriksa identitas akun. Swagger UI otomatis mengirim header `Authorization` pada endpoint yang dilindungi.
5. Untuk mengakhiri sesi, jalankan `POST /api/auth/logout` lalu pilih **Authorize → Logout** untuk menghapus token yang tersimpan di browser.

## Percobaan pertama

Buka [api.http](api.http) dan klik tombol Run di samping request 1, 2, lalu 3. Request login menyimpan token dan ID user sehingga request berikutnya langsung bisa dijalankan. Contoh akun di sana khusus untuk latihan lokal.

Jika memakai Postman, kirim JSON berikut ke `POST /api/auth/register` kemudian ke `POST /api/auth/login` dengan `Content-Type: application/json`.

```json
{
  "username": "belajar_andi",
  "password": "LatihanLokal123"
}
```

Salin nilai `accessToken` dari hasil login ke tab Authorization → Bearer Token. Coba kirim `POST /api/transactions` dengan isi berikut.

```json
{
  "reference": "INV-001",
  "amount": 12500.25
}
```

Respons `201 Created` memuat `id` berupa UUID, `userId` dari akun yang login, dan status awal `PENDING`. Untuk membaca hasilnya, gunakan `GET /api/transactions/INV-001`. Untuk mengubahnya, gunakan `PUT /api/transactions/{id}` dengan UUID dari respons tadi.

```json
{
  "amount": 15000,
  "status": "SUCCESS"
}
```

## Endpoint dan izin

Semua path berikut memakai awalan `/api`. Hanya register dan login yang terbuka tanpa token.

| Metode | Path | Fungsi dan izin |
| --- | --- | --- |
| POST | `/auth/register` | Daftar sebagai user biasa |
| POST | `/auth/login` | Tukar username dan password dengan Bearer token |
| GET | `/auth/me` | Baca profil akun aktif |
| POST | `/auth/logout` | Cabut token aktif |
| GET | `/users` | Daftar user, khusus admin |
| POST | `/users` | Admin membuat user biasa dengan format register |
| GET | `/users/{id}` | Baca profil sendiri atau profil lain sebagai admin |
| PUT | `/users/{id}` | Ubah profil sendiri atau sebagai admin. Kirim username dan opsional password baru |
| DELETE | `/users/{id}` | Hapus akun sendiri atau sebagai admin jika tidak memiliki transaksi |
| GET | `/transactions` | Daftar transaksi sendiri. Admin bisa melihat seluruh transaksi |
| POST | `/transactions` | Buat transaksi. Admin dapat mengisi `userId` milik akun lain |
| GET | `/transactions/{reference}` | Baca transaksi berdasarkan referensi |
| PUT | `/transactions/{id}` | Ubah amount dan status berdasarkan UUID |
| DELETE | `/transactions/{id}` | Hapus transaksi berdasarkan UUID |

- Daftar user dan transaksi memakai `page` mulai 0 dan `size` antara 1–100, default 20. Data terbaru tampil lebih dulu. Respons berisi `content`, `page`, `size`, `totalElements`, dan `totalPages`.
- Contoh filter transaksi adalah `GET /api/transactions?page=0&size=10&status=SUCCESS`. Admin dapat menambahkan `&userId={uuid}`. Transaksi lama tanpa pemilik hanya bisa diakses admin.
- `reference` unik di seluruh sistem dan terdiri dari 1–50 huruf, angka, garis bawah, atau tanda hubung. Pemilik dan referensi tetap setelah dibuat. Nominal harus positif dengan maksimal dua angka desimal. Status yang diterima adalah `PENDING`, `SUCCESS`, `FAILED`, dan `CANCELLED`.
- Username unik dan peka huruf besar-kecil, panjang 3–50 karakter. Password sepanjang 8–128 karakter disimpan sebagai hash PBKDF2. Akun lama dengan format password berbeda perlu diatur ulang oleh admin melalui PUT.
- Satu akun memiliki satu token aktif selama satu jam. Database menyimpan hash token. Login ulang, perubahan password, atau logout membatalkan token sebelumnya. Gunakan header `Authorization: Bearer <accessToken>`.
- Respons `400` menandakan input salah, `401` kredensial atau token ditolak, `403` akses ditolak, `404` data tidak ditemukan atau transaksi bukan milikmu, dan `409` konflik data. Penghapusan yang berhasil menghasilkan `204` tanpa body.

### Mencoba peran admin di database latihan

Daftarkan akunmu sendiri. Periksa UUID lewat `GET /api/auth/me`, lalu jalankan SQL berikut di database latihan dengan UUID akun yang sudah kamu verifikasi. Login kembali setelahnya.

```sql
UPDATE users
SET admin = TRUE, token_hash = NULL, token_expires_at = NULL, version = version + 1
WHERE id = 'GANTI_DENGAN_UUID_AKUNMU';
```

## Menelusuri kode di debugger

Buka folder `src/main/java/com/example/transactionmanagement` dan pasang breakpoint di urutan berikut.

1. `AuthController.login` menerima JSON. `AuthService.login` meminta Spring Security memeriksa password lewat `DaoAuthenticationProvider` di `SecurityConfig`, lalu membuat token acak.
2. Jalankan request nomor 6 di `api.http`. Di `BearerTokenFilter.doFilterInternal`, lihat cara token diperiksa dan identitas `CurrentUser` dimasukkan ke `SecurityContext`.
3. `TransactionController.createTransaction` menerima identitas lewat `@AuthenticationPrincipal` dan memvalidasi DTO lewat `@Valid`. Coba ganti amount menjadi nol dan lihat mengapa service tidak terpanggil.
4. `TransactionServiceImpl.createTransaction` memeriksa izin, referensi unik, dan pemilik. `@Transactional` mengelompokkan operasi database. `TransactionRepository` menyediakan operasi JPA melalui `JpaRepository`.
5. `TransactionResponse.from` memilih field yang dikirim sebagai JSON. `ApiExceptionHandler` membentuk respons kesalahan. Contoh lain ada di [tes integrasi](src/test/java/com/example/transactionmanagement/TransactionManagementApplicationTests.java).

## Pengujian

Jalankan `./mvnw test` untuk memakai H2 di memori. Hibernate membuat skema tes dan Flyway dinonaktifkan untuk H2. Untuk menguji migrasi PostgreSQL juga, gunakan database **kosong dan terpisah** bernama `transactions_test`. Tes menulis akun dan transaksi, jadi gunakan database baru setiap kali menjalankannya.

```bash
export TEST_POSTGRES_PORT=5433
export TEST_POSTGRES_PASSWORD='GANTI_DENGAN_PASSWORD_DATABASE_TEST'
./mvnw -Dtest.database=postgres test
```

Aplikasi ini untuk belajar lokal. Sebelum dibuka ke internet, siapkan HTTPS dan pembatasan percobaan login. Alur transaksi di sini hanya mencatat data dan status, tanpa pemrosesan pembayaran.
