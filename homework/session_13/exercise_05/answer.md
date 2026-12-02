### 1. Bảng so sánh Pull-based (Prometheus) vs. Push-based (Datadog Agent, Telegraf, AWS CloudWatch)

| Tiêu chí | Mô hình Pull (Prometheus) | Mô hình Push (Datadog, Telegraf, CloudWatch) |
| --- | --- | --- |
| **Chủ thể điều phối thu thập** | Prometheus chủ động gọi HTTP GET tới endpoint `/metrics` theo chu kỳ `scrape_interval`. | Agent hoặc ứng dụng chủ động gửi dữ liệu ra ngoài tới collector / backend tập trung. |
| **Áp lực lên hệ thống thu thập khi có sự cố** | **Tự điều tiết (backpressure tự nhiên):** Nếu Prometheus quá tải hoặc target không phản hồi, Prometheus tạm dừng/chậm scrape hoặc ghi nhận target `DOWN` mà không làm sập luồng xử lý của App. | **Dễ dồn ứ / nghẽn cổ chai:** Khi hàng trăm/hàng nghìn instance cùng push đồng loạt (thundering herd hoặc lúc hệ thống gặp sự cố), collector/pipeline nhận dữ liệu có thể quá tải, drop metric hoặc tăng độ trễ. |
| **Ứng dụng làm ít việc hơn ở phía runtime** | App chỉ cần expose metric tại bộ nhớ (thường qua Micrometer/client library) ở trạng thái sẵn sàng cho lần scrape kế tiếp; không phải giữ kết nối hoặc retry gửi ra mạng ngoài. | App/agent phải tự quản lý buffer, batching, retry khi mất mạng và kết nối tới endpoint thu thập bên ngoài. |
| **Nhận diện target sống/chết (`up`)** | Rất trực quan: Prometheus gọi `/metrics` không được thì đánh dấu `up = 0` ngay và biết rõ lỗi kết nối/timeout. | Phải suy luận qua cơ chế heartbeat / thiếu dữ liệu trong cửa sổ thời gian (absence of data), dễ nhầm giữa "service chết" và "mạng/agent gửi lỗi". |
| **Quản lý target động / Auto-scaling** | Dựa vào **Service Discovery** (Kubernetes SD, Consul, Eureka, EC2/GCP SD...) để tự cập nhật danh sách IP/port của các pod/instance mới bật hoặc vừa tắt. | Instance tự đăng ký/gửi metric khi khởi chạy, nhưng nếu tắt đột ngột (spot/preemptible/OOM) có thể để lại dữ liệu rời rạc hoặc thiếu điểm cuối. |
| **Tác vụ ngắn hạn (Cronjob / Batch job)** | **Kém phù hợp trực tiếp:** Job chạy vài giây rồi tắt có thể kết thúc trước khi Prometheus kịp scrape một lần. | **Phù hợp:** Job có thể đẩy metric trước khi thoát (hoặc dùng trung gian như Prometheus Pushgateway). |

---

### 2. Phản biện các luận điểm chính trong cuộc họp kiến trúc

#### A. Vì sao mô hình Pull giúp Backend nhẹ nhàng và tránh tắc nghẽn trung tâm?

* **Tách biệt luồng nghiệp vụ với luồng giám sát:** Trong mô hình Pull, ứng dụng chỉ duy trì biến đếm/gauge trong bộ nhớ và trả về snapshot khi được scrape. Nếu hệ thống nhận dữ liệu giám sát gặp sự cố hoặc bị chậm, Backend không bị kẹt thread vì chờ gửi request ra ngoài hay phải xử lý hàng loạt retry.
* **Kiểm soát nhịp thu thập tập trung:** Server giám sát quyết định tần suất lấy mẫu (`10s`, `15s`, `30s`) dựa trên năng lực thực tế của chính nó. Ngược lại, ở mô hình Push, khi hệ thống có biến động lớn (spike traffic, autoscaling burst), hàng loạt node đồng loạt đẩy dữ liệu có thể tạo sóng dồn về hệ thống thu thập trung tâm.
* **Chẩn đoán sự cố rõ ràng hơn:** Khi một service bị treo deadlock hoặc kẹt thread xử lý HTTP, endpoint `/metrics` cũng bị ảnh hưởng hoặc timeout—giúp phát hiện sớm tình trạng ứng dụng không còn phản hồi khỏe mạnh.

#### B. Bài toán 1000 Microservices & Auto-scaling: Prometheus tìm target bằng cách nào?

Prometheus **không** bắt kỹ sư phải gõ tay từng IP trong file `prometheus.yml` khi hệ thống scale. Thay vào đó, Prometheus tích hợp sẵn **Service Discovery (SD)** để tự động khám phá danh sách target theo thời gian thực:

* **Kubernetes Service Discovery (`kubernetes_sd_configs`):** Prometheus làm việc trực tiếp với Kubernetes API (qua pod, service, endpointslice, node) và dùng `relabel_configs` để lọc chỉ scrape các pod có annotation như `prometheus.io/scrape: "true"`. Khi Horizontal Pod Autoscaler (HPA) bật thêm 200 pod mới hay thu hẹp xuống, danh sách target tự động cập nhật.
* **Consul / Eureka / Service Registry:** Với kiến trúc microservice truyền thống hoặc hybrid, Prometheus có thể đọc danh sách dịch vụ đang đăng ký (`consul_sd_configs`, hoặc tích hợp/đồng bộ từ registry) để biết instance nào đang `UP` và mở port nào.
* **Cloud Provider SD (`ec2_sd_configs`, `gce_sd_configs`, `azure_sd_configs`):** Tự động liệt kê máy chủ theo tag/region/label trên hạ tầng đám mây.

Nhờ vậy, dù cụm có 10 hay 1.000+ microservice bật tắt liên tục, Prometheus vẫn biết chính xác địa chỉ mới mà không cần chỉnh sửa cấu hình thủ công hay restart liên tục.

#### C. Khi nào bắt buộc phải dùng Push (hoặc Pushgateway)?

Dù Pull là mô hình mặc định và mạnh mẽ của Prometheus cho các tiến trình chạy dài (long-running services), vẫn có những tình huống **không thể hoặc không tối ưu nếu chỉ dùng Pull thuần túy**:

1. **Cronjob / Batch job / Serverless ngắn hạn:** Một script backup, job tổng hợp dữ liệu hoặc hàm chạy 3–5 giây rồi thoát sẽ tắt trước khi chu kỳ scrape của Prometheus diễn ra. Khi đó cần đẩy metric ra **Pushgateway** (hoặc hệ thống push) để Prometheus cào lại trước khi dữ liệu bị xóa/hết hạn.
2. **Mạng bị chặn chiều đi vào (NAT / Firewall / Edge / IoT):** Khi target nằm sau tường lửa hoặc mạng riêng chỉ cho phép kết nối chiều đi ra (outbound) tới trung tâm thu thập, Prometheus từ bên ngoài không thể gọi ngược vào port của target.
3. **Môi trường không có cơ chế Service Discovery ổn định:** Ví dụ các worker/job ngắn hạn sinh ra rải rác ở nơi Prometheus không thể theo dõi vòng đời của chúng.

> **Lưu ý kiến trúc quan trọng với Pushgateway:** Pushgateway là bộ đệm trung gian cho tác vụ ngắn hạn/batch, **không** phải nơi để mọi microservice chạy liên tục đẩy metric vào thay cho Pull—vì Pushgateway không biết service gốc có sống hay chết (`up` vẫn báo `UP` dù app đã sập) và dễ giữ lại metric cũ nếu không quản lý vòng đời cẩn thận.

---

### 3. Kết luận bảo vệ kiến trúc Prometheus

Chọn **Prometheus (Pull + Service Discovery)** không phải vì bỏ qua bài toán auto-scaling hay tác vụ ngắn hạn, mà vì tối ưu cho **tính ổn định của hệ thống giám sát, khả năng phát hiện trạng thái sống/chết chính xác, và giảm tải cho ứng dụng**. Với 1.000 microservices auto-scaling, **Service Discovery** (như Kubernetes API, Consul, Eureka) giải quyết triệt để việc tự động cập nhật target; còn với các **Cronjob/batch ngắn hạn** hoặc vùng mạng đặc thù, ta kết hợp thêm **Pushgateway** đúng chỗ thay vì đánh đổi toàn bộ kiến trúc Pull.
