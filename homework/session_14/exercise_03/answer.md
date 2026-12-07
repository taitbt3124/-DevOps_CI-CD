1. Import Dashboard ID 4701 (JVM Micrometer) vào Grafana

Template chuẩn trên Grafana Labs cho ứng dụng Java/Spring Boot dùng Micrometer là JVM (Micrometer) với Dashboard ID 4701.

Trên giao diện Grafana, mở menu bên trái → chọn Dashboards.

Nhấn New → chọn Import.

Ở ô Grafana.com dashboard URL or ID, nhập 4701 và nhấn Load.

Chọn Data source là Prometheus mà bạn đã cấu hình ở Bài 1, kiểm tra tên dashboard/folder nếu cần, rồi nhấn Import.

Dashboard này nhóm các biểu đồ theo từng cụm trực quan (như JVM Memory, JVM Garbage Collection, JVM Threads, và HTTP Server Requests), giúp bạn theo dõi nhanh tình trạng JVM mà không cần dựng thủ công từng panel.

2. Ba biểu đồ quan trọng nhất cho ứng dụng Java / Spring Boot

JVM Memory / Heap Memory (Eden, Survivor, Old/Tenured Gen):

Ý nghĩa: Theo dõi vùng nhớ Heap nơi lưu trữ đối tượng (object) do ứng dụng tạo ra. Dạng "răng cưa" tăng rồi hạ ở vùng Young/Eden là bình thường khi GC dọn rác; nếu đường đáy của Old/Tenured Gen leo dốc liên tục sau mỗi lần GC thì ứng dụng có nguy cơ Memory Leak hoặc thiếu heap (OutOfMemoryError: Java heap space).

JVM Garbage Collection / GC Pause Duration & Collection Rate:

Ý nghĩa: Cho biết tần suất chạy Garbage Collector và thời gian dừng (pause time) của JVM khi dọn bộ nhớ. GC pause kéo dài làm tăng độ trễ (latency) của request, giảm thông lượng (throughput) và dễ gây timeout ở các dịch vụ gọi chéo.

HTTP Server Requests (Duration / Latency & Rate):

Ý nghĩa: Phản ánh trực tiếp trải nghiệm người dùng và hiệu năng API của ứng dụng Spring Boot (tốc độ phản hồi/độ trễ và nhịp request). Khi kết hợp đối chiếu với Heap và GC, bạn sẽ biết ngay request chậm do code/DB hay do JVM đang bị GC pause hoặc thiếu tài nguyên.

3. Giải đáp bẫy: Khắc phục lỗi "No data" do biến application trống

Nguyên nhân

Dashboard 4701 lọc dữ liệu theo biến template application (thường gắn với label application trên metric của Micrometer). Nếu Spring Boot không gắn tag application vào metrics khi xuất ra /actuator/prometheus, biến application sẽ không có giá trị nào khớp và các panel sẽ báo No data.

Cấu hình cần bổ sung trong application.yml

Bạn cần khai báo tag application dưới management.metrics.tags (thường trỏ tới ${spring.application.name}):

spring:
  application:
    name: my-spring-boot-app

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
  metrics:
    tags:
      application: ${spring.application.name}


Kiểm tra nhanh sau khi cấu hình

Khởi động lại ứng dụng Spring Boot và mở http://<host>:<port>/actuator/prometheus để xác nhận các metric như jvm_memory_used_bytes có chứa label application="my-spring-boot-app".

Đợi 1–2 chu kỳ scrape_interval của Prometheus, sau đó tải lại Dashboard 4701 trên Grafana và chọn đúng tên ứng dụng ở dropdown application trên đầu trang.
