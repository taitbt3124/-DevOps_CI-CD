1. Cấu hình docker-compose.yml mới
Chỉ định rõ địa chỉ IP 127.0.0.1 ở vế trái của cặp ánh xạ cổng để giới hạn cổng 8080 chỉ lắng nghe trên loopback interface nội bộ của máy chủ:

YAML
version: '3'
services:
  backend:
    image: my-spring-boot-app:latest
    ports:
      - "127.0.0.1:8080:8080"
Áp dụng lại cấu hình và kiểm tra cổng đang lắng nghe:

Bash
docker compose up -d
ss -tulpn | grep 8080
Khi cấu hình đúng, cột địa chỉ sẽ hiển thị 127.0.0.1:8080 thay vì 0.0.0.0:8080.

2. Giải thích cách port mapping ngăn chặn truy cập trái phép
Vì sao trước đó UFW bị "vượt qua"? Khi viết "8080:8080", Docker mặc định bind lên 0.0.0.0:8080 (mọi giao diện mạng) và tự động chèn các rule vào bảng nat / chuỗi DOCKER của iptables trước các rule của UFW. Vì vậy, gói tin từ internet đi tới cổng 8080 có thể được chuyển tiếp (DNAT) thẳng vào container trước khi bị rule UFW chặn ở INPUT.

Khi đổi thành "127.0.0.1:8080:8080": Docker chỉ mở cổng 8080 trên giao diện loopback (lo, IP 127.0.0.1). Các gói tin đến từ giao diện mạng ngoài (card mạng public/LAN) không thể kết nối trực tiếp tới 127.0.0.1:8080 từ bên ngoài, nên truy cập trái phép từ internet bị chặn ngay ở tầng mạng/binding.

Cách Nginx và các container khác vẫn giao tiếp được:

Nginx chạy trên cùng máy chủ (host): Kết nối nội bộ tới [http://127.0.0.1:8080](http://127.0.0.1:8080) (hoặc localhost:8080) vẫn hoạt động bình thường vì cùng nằm trên máy host.

Các container khác trong cùng mạng Docker: Có thể gọi trực tiếp qua tên service (http://backend:8080) trên mạng nội bộ Docker mà không cần đi qua port publish ra host.
