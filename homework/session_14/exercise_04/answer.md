### 1. Tạo biến `instance` loại `Query` trong Dashboard settings

1. Mở Dashboard trong Grafana, nhấn biểu tượng bánh răng **Dashboard settings** ở góc trên bên phải.
2. Chọn mục **Variables** ở thanh bên trái → nhấn **Add variable**.
3. Thiết lập các thông số cơ bản:
* **Type:** chọn **Query** (lấy danh sách giá trị động từ Data source).
* **Name:** nhập `instance` (để tham chiếu trong PromQL bằng `$instance` hoặc `${instance}`).
* **Label** (tùy chọn): nhập `Server` hoặc `Instance` để hiển thị tên đẹp trên thanh dropdown.
* **Data source:** chọn **Prometheus**.


4. Cuộn xuống xem phần **Preview of values** để xác nhận danh sách server trả về đúng, sau đó nhấn **Apply** và **Save dashboard** ở góc trên bên phải.

---

### 2. Câu truy vấn PromQL lấy danh sách máy chủ Node Exporter

Trong ô **Query** của biến `instance`, dùng hàm `label_values()` gắn với một metric luôn tồn tại của Node Exporter, ví dụ:

```promql
label_values(node_uname_info, instance)

```

* **Vì sao dùng `node_uname_info`?** Đây là metric thông tin hệ thống (tên host, kernel, kiến trúc) do Node Exporter xuất ra cho mọi máy chủ Linux chạy exporter, nên liệt kê khá ổn định các `instance` đang có mặt.
* **Gợi ý nâng cao:** Nếu có nhiều loại exporter hoặc nhiều job, bạn có thể lọc theo job Node Exporter: `label_values(node_uname_info{job="node-exporter"}, instance)` (điều chỉnh tên `job` cho khớp `prometheus.yml`).

---

### 3. Cập nhật biểu đồ RAM để dùng biến `$instance`

1. Quay lại Dashboard, mở chế độ **Edit** trên biểu đồ RAM (Stat hoặc Time series).
2. Ở phần **Query**, đổi selector cứng thành biến `$instance`.
3. Lưu panel và lưu Dashboard; lúc này ở thanh đầu Dashboard xuất hiện dropdown `instance` (hoặc `Server`), chọn máy chủ nào thì biểu đồ tự cập nhật theo máy đó.

---

### 4. Giải đáp bẫy: Viết lại selector viết cứng thành biến

Câu truy vấn viết cứng ban đầu:

```promql
node_memory_MemFree_bytes{instance="192.168.1.10:9100"}

```

Viết lại dùng biến `$instance`:

```promql
node_memory_MemFree_bytes{instance="$instance"}

```

* **Lưu ý cú pháp:** Trong PromQL của Grafana, `$instance` đặt **bên trong dấu ngoặc kép** `"$instance"` vì giá trị label là chuỗi (ví dụ `"app-server-1:9100"` hoặc `"192.168.1.10:9100"`).
* **Nếu bật "Multi-value" hoặc "Include All option" cho biến:** Khi người dùng chọn nhiều server hoặc chọn **All**, toán tử `=` có thể gây lỗi nếu giá trị nối chuỗi dạng `a|b`. Khi đó nên dùng toán tử khớp regex `=~`:

```promql
node_memory_MemFree_bytes{instance=~"$instance"}

```
