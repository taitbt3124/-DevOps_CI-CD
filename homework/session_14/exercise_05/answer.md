### Bản đánh giá kiến trúc: Vì sao nên chọn Prometheus Alertmanager làm hệ thống cảnh báo cốt lõi thay vì Grafana Alerts?

Trong hệ thống giám sát chuẩn công nghiệp, **Grafana** được thiết kế tối ưu cho vai trò **trực quan hóa (Visualization)**, còn **Prometheus + Alertmanager** đảm nhiệm lõi **thu thập dữ liệu, đánh giá luật và định tuyến cảnh báo (Collection, Evaluation & Alert Routing)**. Việc đặt toàn bộ cảnh báo vận hành lên giao diện Grafana dễ tạo ra lỗ hổng lớn về độ tin cậy ở môi trường Production.

---

### 1. Rủi ro Single Point of Failure (SPOF) khi máy chủ Grafana gặp sự cố

* **Mất khả năng đánh giá và phát cảnh báo ("Mù" hệ thống):** Khi cấu hình alert trực tiếp trên Grafana, chính tiến trình Grafana chịu trách nhiệm định kỳ truy vấn Prometheus, kiểm tra ngưỡng và gửi thông báo sang Slack/Telegram/Email. Nếu container/server Grafana bị sập do hết RAM (OOMKilled), treo truy vấn nặng khi nhiều người mở dashboard cùng lúc, hoặc đứt kết nối mạng tới Prometheus, **toàn bộ luồng kiểm tra và bắn cảnh báo sẽ tê liệt hoàn toàn** — ngay cả khi bản thân Prometheus vẫn đang thu thập metrics bình thường.
* **Không tách biệt tải xử lý (Coupling):** Grafana vốn gánh tải hiển thị biểu đồ, render hình ảnh và truy vấn ad-hoc từ người dùng. Việc gộp cả engine cảnh báo vào chung một nút với lớp giao diện làm tăng nguy cơ sập dây chuyền đúng vào thời điểm hệ thống gặp sự cố (khi cả đội đổ xô vào mở Grafana xem biểu đồ).
* **Tách lớp với Alertmanager:** Khi dùng **Prometheus Alert Rules + Alertmanager**, luồng cảnh báo nằm sát tầng thu thập dữ liệu nhất và hoàn toàn độc lập với UI. Ngay cả khi Grafana sập hoàn toàn, Prometheus vẫn đánh giá rule và Alertmanager vẫn bắn cảnh báo cứu hộ kịp thời cho đội trực vận hành (On-call).

---

### 2. Lợi thế mô hình High Availability (HA) của Prometheus Alertmanager

| Tiêu chí | Prometheus Alertmanager (HA Cluster) | Grafana Alerts |
| --- | --- | --- |
| **Cơ chế đồng bộ trạng thái** | Các node Alertmanager giao tiếp trực tiếp qua **Gossip Protocol** (`--cluster.peer`) để đồng bộ trạng thái `silences` (tắt tiếng) và `notification log` (lịch sử đã gửi) theo thời gian thực. | Phụ thuộc vào cơ sở dữ liệu dùng chung (MySQL/PostgreSQL) và cơ chế lock/scheduler nội bộ của Grafana; triển khai HA phức tạp hơn nhiều so với chạy binary Alertmanager độc lập. |
| **Chống gửi trùng lặp (Deduplication)** | Thiết kế chuẩn để nhiều Prometheus server (chạy cặp HA) cùng đẩy một alert giống nhau vào cụm Alertmanager; Alertmanager tự động gộp nhóm (**Grouping**) và khử trùng lặp (**Deduplication**), đảm bảo đội trực chỉ nhận **1 thông báo duy nhất**. | Khi chạy nhiều instance hoặc kết hợp nhiều nguồn dữ liệu, việc chống trùng lặp và điều phối trạng thái cảnh báo phức tạp và kém gọn nhẹ hơn. |
| **Xử lý bão cảnh báo (Alert Storm)** | Hỗ trợ mạnh mẽ **Grouping** (gom theo `alertname`, `cluster`, `service`), **Inhibition** (ức chế cảnh báo con khi cảnh báo cha đã nổ — ví dụ cả node sập thì tắt các alert dịch vụ con trên node đó), và **Silencing** khi bảo trì. | Có hỗ trợ grouping/mute nhưng cấu hình phân tán trên UI khó kiểm soát toàn cục khi quy mô microservice tăng lên. |

---

### 3. Hạn chế của giao diện đồ họa Grafana trong quy trình IaC & CI/CD

* **Trôi cấu hình (Configuration Drift):** Khi cho phép sửa cảnh báo bằng cách bấm/kéo thả trực tiếp trên UI, trạng thái thực tế trong database của Grafana sẽ lệch khỏi mã nguồn hạ tầng. Không ai biết rõ ai đã đổi ngưỡng từ `80%` lên `95%` vào lúc nào và vì lý do gì.
* **Khó Code Review và kiểm soát chất lượng:** Các rule trên UI được lưu dưới dạng bản ghi trong DB hoặc JSON xuất ra rất dài, chứa nhiều metadata giao diện nên cực kỳ khó đọc diff trên Pull Request / Merge Request. Ngược lại, file `alert_rules.yml` và `alertmanager.yml` của Prometheus thuần cú pháp YAML rõ ràng, dễ review logic PromQL trước khi merge.
* **Khó Rollback và tự động hóa CI/CD:** Nếu một rule cảnh báo mới cấu hình sai gây spam hàng nghìn tin nhắn Slack, với Prometheus + GitOps bạn chỉ cần `git revert` và reload cấu hình trong vài giây (kèm bước kiểm tra cú pháp tự động bằng `promtool check rules` trong pipeline CI). Với cấu hình bấm tay trên UI, việc khôi phục lại trạng thái cũ rất chậm và dễ sai sót.
* **Khó nhân bản đa môi trường (Dev / Staging / Prod):** File YAML của Prometheus/Alertmanager dễ dàng đưa vào Helm Chart, Ansible hoặc Terraform để tái sử dụng cho nhiều cụm server khác nhau, trong khi thao tác tay trên UI buộc phải lặp lại thủ công.

---

### Hướng dung hòa thực tế cho đội Dev và Ops

Để vừa đảm bảo độ tin cậy chuẩn Production vừa giúp Dev dễ theo dõi, nhóm có thể áp dụng mô hình **GitOps kết hợp trực quan hóa**:

1. **Giữ Alertmanager làm lõi phát cảnh báo chính** cho toàn bộ các cảnh báo hạ tầng và dịch vụ quan trọng (Production critical alerts), quản lý 100% file `alert_rules.yml` và `alertmanager.yml` trên Git.
2. **Kết nối Grafana làm giao diện quan sát chung:** Grafana vẫn kết nối tới Prometheus/Alertmanager để hiển thị trạng thái alert lên Dashboard cho Dev dễ theo dõi trực quan, thay vì lưu logic cảnh báo cốt lõi bên trong Grafana.
