1. File docker-compose.yml hoàn chỉnh
YAML
services:
  gateway:
    image: nginx:alpine
    ports:
      - "80:80"
    volumes:
      - ./nginx.conf:/etc/nginx/conf.d/default.conf:ro
    networks:
      - app-network
    depends_on:
      - user-service
      - order-service

  user-service:
    image: my-user-api
    expose:
      - "8080"
    environment:
      - DB_HOST=db
      - DB_PORT=5432
    networks:
      - app-network
    depends_on:
      - db

  order-service:
    image: my-order-api
    expose:
      - "8081"
    environment:
      - DB_HOST=db
      - DB_PORT=5432
    networks:
      - app-network
    depends_on:
      - db

  db:
    image: postgres:15
    expose:
      - "5432"
    environment:
      - POSTGRES_DB=appdb
      - POSTGRES_USER=appuser
      - POSTGRES_PASSWORD=secret
    volumes:
      - pgdata:/var/lib/postgresql/data
    networks:
      - app-network

networks:
  app-network:
    driver: bridge

volumes:
  pgdata:
(Lưu ý: expose chỉ ghi nhận cổng tài liệu/mạng nội bộ giữa các container trong cùng network chứ không mở cổng ra host; chỉ ports ở gateway mới publish cổng 80 ra ngoài.)

2. Giải pháp mạng nội bộ cô lập dịch vụ trong Docker
Cô lập bề mặt tấn công: Khi tạo user-defined bridge network (app-network) và không khai báo ports: cho user-service, order-service, và db, Docker không tạo rule DNAT publish các cổng nội bộ (8080, 8081, 5432) ra card mạng ngoài của VPS.

Luồng truy cập hợp lệ: Mọi request từ Internet chỉ đi vào cổng 80 của gateway (nginx:alpine). Từ bên trong app-network, gateway mới chuyển tiếp request tới các microservice, và các microservice mới kết nối tới db.

Nâng cao bảo mật bổ sung (tùy chọn): Nếu muốn db không thể truy cập ra mạng ngoài (ví dụ chặn container DB gọi ra Internet), có thể đặt internal: true trên một network phụ riêng cho db và các service cần DB, trong khi gateway đứng ở app-network nối tới user-service và order-service.

3. Cách Nginx gọi tới user-service qua Docker DNS
Trên user-defined network (app-network), Docker chạy một embedded DNS server nội bộ (thường ở địa chỉ 127.0.0.11) cho các container trong cùng network.

Phân giải tên service: Khi Nginx nhận request và chạy chỉ thị proxy_pass http://user-service:8080;, Nginx truy vấn DNS nội bộ của Docker để phân giải hostname user-service (cũng như alias nếu có) thành địa chỉ IP ảo nội bộ hiện tại của container user-service trên app-network.

Lợi thế so với IP tĩnh/localhost: IP container trong Docker có thể đổi khi container tạo lại hoặc scale, nhưng tên service (user-service, order-service, db) luôn được Docker DNS cập nhật tự động. Bên trong container gateway, localhost trỏ tới chính container Nginx, nên Nginx phải gọi theo tên service user-service (không dùng localhost:8080 trừ khi chung network namespace).

Ví dụ đoạn cấu hình nginx.conf mount vào gateway:

Nginx
server {
    listen 80;

    location /api/users/ {
        proxy_pass http://user-service:8080/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }

    location /api/orders/ {
        proxy_pass http://order-service:8081/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
