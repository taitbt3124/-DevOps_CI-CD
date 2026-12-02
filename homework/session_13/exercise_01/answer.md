1. Chữ localhost sẽ trỏ đi đâu khi Prometheus chạy trong Docker?
Khi Prometheus chạy bên trong Docker Container còn Backend chạy trực tiếp trên máy chủ thật (Host), từ khóa localhost (hoặc 127.0.0.1) bên trong cấu hình của Prometheus sẽ trỏ về chính container Prometheus đó, không phải máy chủ thật.

Prometheus cố gắng kết nối tới cổng 8080 ngay bên trong chính nó.

Do ứng dụng Backend đang chạy trên Host (hoặc không mở cổng 8080 bên trong container Prometheus), kết nối bị từ chối và sinh ra lỗi State: DOWN kèm Error: connection refused.

2. Bẫy metrics_path đối với Spring Boot
Endpoint mặc định của Prometheus là /metrics.

Đối với Spring Boot (khi đã tích hợp Spring Boot Actuator và micrometer-registry-prometheus), endpoint cung cấp metrics mặc định là /actuator/prometheus.

Có, bạn cần phải thêm chỉ thị metrics_path vào job cấu hình. Nếu giữ mặc định /metrics, Prometheus sẽ gọi sai đường dẫn (thường dẫn tới lỗi 404 Not Found thay vì lấy được metrics từ Actuator).

3. File prometheus.yml sau khi khắc phục
Dưới đây là cấu hình prometheus.yml đã sửa lại cho đúng cú pháp YAML (chú ý thụt lề chuẩn 2 dấu cách), trỏ tới Host qua host.docker.internal và cấu hình metrics_path:

YAML
scrape_configs:
  - job_name: 'backend'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['host.docker.internal:8080']
Lưu ý khi triển khai thực tế:

Trên Linux: Với một số phiên bản Docker Engine trên Linux, host.docker.internal có thể chưa được ánh xạ tự động. Khi chạy container Prometheus, bạn có thể thêm cờ --add-host=host.docker.internal:host-gateway, hoặc điền trực tiếp IP của Host / IP VPS (ví dụ 192.168.1.50:8080 hoặc IP bridge 172.17.0.1:8080) và đảm bảo firewall cho phép cổng 8080.

Kiểm tra nhanh: Trước khi reload Prometheus, có thể thử gọi trực tiếp http://localhost:8080/actuator/prometheus trên máy Host để chắc chắn endpoint đã bật và trả về dữ liệu metrics dạng text.
