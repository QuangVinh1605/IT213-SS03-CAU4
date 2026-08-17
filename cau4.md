1. Sơ đồ ASCII luồng dữ liệu ETL
   Plaintext
   [Văn bản thô (CV)]
   │
   ▼
   (E - Extract) --- Gửi văn bản cho ChatModel (LLM)
   │
   ▼
   [Kết quả JSON từ LLM]
   │
   ▼
   (T - Transform) - Chuyển JSON thành Record (CandidateExtraction)
   │          bằng BeanOutputConverter
   ▼
   (L - Load) ------ 1. Validate (Tên khác rỗng, Email hợp lệ, Kinh nghiệm >= 0)
   2. Chuyển Record thành @Entity Candidate
   3. Lưu vào Database qua Repository
   │
   ▼
   [Cơ sở dữ liệu SQL]
2. Phân tích Trade-off: Đặt LLM Call trong hay ngoài @Transactional?
   Khi làm việc với các API gọi qua mạng (như gọi AI, gửi email) và database, vị trí đặt @Transactional rất quan trọng.

Cách 1: Đặt LLM Call BÊN TRONG @Transactional

Cách hoạt động: Mở transaction -> Lấy connection từ pool -> Gọi LLM chờ trả lời (mất 5-15 giây) -> Lưu DB -> Đóng transaction.

Nhược điểm (Rất nguy hiểm): Khi bạn gọi LLM, ứng dụng phải chờ đợi một khoảng thời gian khá lâu. Nếu đặt trong @Transactional, kết nối cơ sở dữ liệu (Database Connection) sẽ bị giữ trạng thái mở trong suốt thời gian chờ này mà không làm gì cả. Nếu có 100 người nộp CV cùng lúc, hệ thống sẽ mở 100 kết nối DB và treo ở đó để chờ AI. HikariCP (Connection pool mặc định) sẽ cạn kiệt kết nối, dẫn đến lỗi Connection Timeout và sập toàn bộ các chức năng khác của ứng dụng.

Ưu điểm: Dễ code, code nhìn ngắn gọn.

Cách 2: Đặt LLM Call BÊN NGOÀI @Transactional (Khuyên dùng)

Cách hoạt động: Gọi LLM lấy kết quả -> Mở transaction (bắt đầu gọi hàm save) -> Lưu DB -> Đóng transaction.

Ưu điểm: Kết nối DB chỉ được lấy ra ở đúng mili-giây cần thực hiện lệnh INSERT xuống bảng, giải phóng ngay lập tức. Không bị treo pool.

Nhược điểm: Bạn phải tách code ra làm các hàm riêng biệt hoặc quản lý lỗi cẩn thận hơn một chút.

Kết luận: Tuyệt đối không gọi AI (ChatModel) bên trong một block hoặc phương thức có gắn @Transactional. Hãy gọi AI xong, có dữ liệu đầy đủ rồi mới lưu xuống DB.
