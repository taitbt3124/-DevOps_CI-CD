Giải đáp bẫy: http://localhost:9090 hay http://prometheus:9090?
Đáp án đúng là http://prometheus:9090.

Giải thích theo kiến trúc mạng của Docker Compose:
Mỗi container có network namespace riêng: Bên trong container grafana, từ khóa localhost (127.0.0.1) trỏ tới chính container grafana, không trỏ tới máy host và cũng không trỏ tới container prometheus. Nếu cấu hình http://localhost:9090, Grafana sẽ gọi cổng 9090 của chính nó và báo lỗi kết nối (connection refused).

DNS nội bộ theo tên service: Khi khai báo nhiều service chung một mạng (như monitoring-net hoặc mạng mặc định do Docker Compose tự tạo cho file compose), Docker Engine chạy một DNS server nội bộ. Tên service (prometheus) được tự động phân giải thành địa chỉ IP nội bộ hiện tại của container Prometheus trên mạng đó (kể cả khi IP này đổi sau khi container restart).

Khi nào dùng localhost:9090? Chỉ khi bạn mở trình duyệt trên máy host (nơi đã publish port "9090:9090" từ container ra host) để xem giao diện web của Prometheus trực tiếp. Giao tiếp giữa container với container đi qua mạng nội bộ của Docker nên phải dùng tên service prometheus và cổng listen bên trong container (9090).
