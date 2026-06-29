# Build & Run Guide

Hướng dẫn build và chạy **Mini Payment Gateway**.

---

## 1. Yêu cầu môi trường

| Công cụ        | Phiên bản  | Ghi chú                                            |
|----------------|------------|----------------------------------------------------|
| JDK            | 21         | Bắt buộc (project dùng Java 21)                    |
| Maven          | 3.9+       | Có thể dùng Maven Wrapper `mvnw` nếu không cài sẵn |
| Docker Desktop | mới nhất   | Để chạy PostgreSQL + Redis (và toàn bộ stack)      |

Kiểm tra nhanh:

```bash
java -version
mvn -version
docker --version
```

> Nếu `docker` báo *not recognized*, bạn chưa cài hoặc chưa khởi động Docker Desktop.
> Hãy mở Docker Desktop, đợi nó chạy hẳn, rồi mở lại terminal mới để PATH được cập nhật.

---

## 2. Build

### Build bằng Maven (tạo file JAR)

```bash
# Build + chạy test
mvn clean package

# Build nhưng bỏ qua test (nhanh hơn)
mvn clean package -DskipTests
```

File JAR sau khi build nằm ở:

```
target/mini-payment-gateway-0.0.1-SNAPSHOT.jar
```

### Build Docker image

```bash
docker build -t mini-payment-gateway .
```

Dockerfile dùng multi-stage build (Maven build → JRE runtime) nên không cần cài Java/Maven trên máy.

---

## 3. Run

### Cách A — Chạy toàn bộ stack bằng Docker Compose (khuyên dùng)

Khởi động app + PostgreSQL + Redis cùng lúc:

```bash
docker compose up --build
```

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

Dừng và xoá container:

```bash
docker compose down
```

Xoá luôn dữ liệu DB (volume):

```bash
docker compose down -v
```

### Cách B — Chạy app ở local, DB/Redis bằng Docker

Đây là cách phù hợp khi đang phát triển (chạy app trong IDE/terminal, chỉ cần hạ tầng trong Docker).

**Bước 1 — Khởi động PostgreSQL + Redis:**

```bash
docker compose up -d postgres redis
```

Kiểm tra đã chạy chưa:

```bash
docker ps
```

**Bước 2 — Chạy ứng dụng:**

```bash
mvn spring-boot:run
```

Hoặc chạy file JAR đã build:

```bash
java -jar target/mini-payment-gateway-0.0.1-SNAPSHOT.jar
```

> App mặc định kết nối tới `localhost:5432` (Postgres) và `localhost:6379` (Redis).
> Vì `docker compose` đã map cổng ra ngoài nên app local kết nối được bình thường.

### Cách C — Dùng PostgreSQL/Redis cài sẵn trên máy

Nếu không dùng Docker, tự cài Postgres và tạo database/user khớp cấu hình mặc định:

```sql
CREATE DATABASE payment_db;
CREATE USER payment WITH PASSWORD 'payment';
GRANT ALL PRIVILEGES ON DATABASE payment_db TO payment;
```

Sau đó chạy `mvn spring-boot:run`.

---

## 4. Biến môi trường

Giá trị mặc định nằm trong `src/main/resources/application.yml`. Có thể override khi chạy:

| Biến                       | Mặc định                                        |
|----------------------------|-------------------------------------------------|
| `SPRING_DATASOURCE_URL`    | `jdbc:postgresql://localhost:5432/payment_db`   |
| `SPRING_DATASOURCE_USERNAME` | `payment`                                     |
| `SPRING_DATASOURCE_PASSWORD` | `payment`                                     |
| `SPRING_DATA_REDIS_HOST`   | `localhost`                                     |
| `SPRING_DATA_REDIS_PORT`   | `6379`                                          |
| `APP_JWT_SECRET`           | (chuỗi tối thiểu 32 ký tự)                      |

Ví dụ override khi chạy JAR:

```bash
java -jar target/mini-payment-gateway-0.0.1-SNAPSHOT.jar \
  --spring.datasource.url=jdbc:postgresql://localhost:5432/payment_db \
  --spring.datasource.username=payment \
  --spring.datasource.password=payment
```

---

## 5. Test

```bash
# Chạy toàn bộ test
mvn test
```

> Integration test dùng **Testcontainers**, nên cần **Docker đang chạy** để tự spin up PostgreSQL tạm thời.

---

## 6. Xử lý lỗi thường gặp

**`Connection to localhost:5432 refused`**
PostgreSQL chưa chạy. Khởi động DB trước khi chạy app:

```bash
docker compose up -d postgres redis
```

**`docker: command not found` / `not recognized`**
Docker Desktop chưa cài hoặc chưa khởi động. Mở Docker Desktop, đợi chạy hẳn, rồi mở terminal mới.

**Lỗi kết nối Redis**
Đảm bảo Redis đang chạy (`docker compose up -d redis`) hoặc đúng host/port trong biến môi trường.

**Sai phiên bản Java**
Project yêu cầu Java 21. Kiểm tra `java -version`; nếu máy có nhiều JDK, set `JAVA_HOME` trỏ tới JDK 21.
