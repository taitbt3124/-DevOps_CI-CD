1. Tạo Dashboard mới trên Grafana
Ở thanh menu bên trái của Grafana, chọn Dashboards.

Nhấn New → chọn New dashboard.

Nhấn Add visualization để bắt đầu thêm biểu đồ đầu tiên, và chọn Data Source Prometheus đã cấu hình ở Bài 1.

2. Biểu đồ Time series: Phần trăm CPU máy chủ (node_cpu_seconds_total)
Loại biểu đồ (Visualization type): chọn Time series ở góc trên bên phải.

Câu truy vấn PromQL (Query):

Code snippet
100 - (avg by (instance) (rate(node_cpu_seconds_total{mode="idle"}[5m])) * 100)
Cách hoạt động:

node_cpu_seconds_total{mode="idle"} là bộ đếm thời gian CPU ở trạng thái rảnh (idle), tăng dần theo thời gian.

rate(...[5m]) tính tốc độ tăng trung bình mỗi giây trong cửa sổ 5m (với CPU, giá trị này nằm trong khoảng 0 đến 1 trên mỗi core).

avg by (instance)(...) lấy trung bình qua tất cả các CPU core của từng máy chủ (instance), đưa về tỷ lệ 0 – 1 của toàn máy.

Nhân 100 và lấy 100 - ... để ra % CPU đang sử dụng.

Cấu hình hiển thị bên phải (Panel options):

Standard options → Unit: chọn Misc → Percent (0-100) (hoặc Percent (0.0-1.0) nếu query không nhân 100).

Min / Max: đặt Min = 0, Max = 100 để trục tung cố định thang đo phần trăm.

3. Biểu đồ Stat: Lượng RAM còn trống (node_memory_MemFree_bytes)
Nhấn Add (hoặc Add visualization mới trên dashboard) và chọn Data Source Prometheus.

Loại biểu đồ: chọn Stat (hiển thị con số lớn nổi bật, phù hợp để nhìn nhanh dung lượng hiện tại).

Câu truy vấn PromQL:

Code snippet
node_memory_MemFree_bytes
(Nếu muốn lọc theo một server cụ thể khi có nhiều target, dùng node_memory_MemFree_bytes{instance="..."}.)

4. Giải đáp bẫy: Hiển thị MB / GB mà không chia tay trong PromQL
Bạn không cần viết / 1024 / 1024 hay / 1000 / 1000 trong câu truy vấn PromQL. Grafana hỗ trợ tự quy đổi đơn vị ngay tại giao diện cấu hình panel:

Ở thanh cấu hình bên phải màn hình chỉnh sửa biểu đồ Stat, cuộn tới mục Standard options.

Nhấn vào ô Unit.

Tìm và chọn đơn vị phù hợp:

Theo hệ nhị phân 1024 (IEC - chuẩn RAM/bộ nhớ): chọn Data (IEC) → Mebibytes (MiB) (hoặc Gibibytes (GiB)).

Theo hệ thập phân 1000 (SI): chọn Data (SI) → Megabytes (MB) (hoặc Gigabytes (GB)).

Grafana sẽ tự động nhận giá trị Bytes gốc từ Prometheus và hiển thị gọn gàng theo đơn vị bạn chọn (kèm hậu tố đơn vị).
