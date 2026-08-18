Bài 4: Xây dựng API Stream WebFlux với Dynamic ChatOptions
1. Phân tích so sánh hiệu năng WebFlux vs Web MVC khi Streaming LLM
   Khi tích hợp ứng dụng với Trí tuệ Nhân tạo (LLM), đặc biệt là gọi các luồng dữ liệu (Stream/Server-Sent Events) sinh chữ cái trả về liên tục trong khoảng 10s - 30s, việc lựa chọn kiến trúc Spring Framework ảnh hưởng cực kỳ lớn đến hiệu năng toàn hệ thống.

Spring Web MVC (Đồng bộ - Blocking)
Cơ chế: Sử dụng mô hình Thread-per-request. Nghĩa là mỗi một request từ client gửi lên API sẽ chiếm giữ hoàn toàn 1 Thread trong Thread Pool (ví dụ Tomcat mặc định có 200 Threads).
Vấn đề khi tích hợp AI: LLM mất rất nhiều thời gian (I/O bound) để sinh từng token phản hồi. Trong suốt 30 giây stream dữ liệu trả về, Thread của request đó bị "chặn" (Blocked) và không thể làm việc khác.
Hậu quả: Nếu có 201 người dùng cùng lúc nhấn phân tích sự cố, 200 Thread của Tomcat sẽ bị kẹt chờ AI trả lời. Request thứ 201 sẽ bị nghẽn (Thread Exhaustion), gây đơ toàn bộ API server.
Spring WebFlux (Phản ứng - Reactive Non-blocking)
Cơ chế: Sử dụng mô hình Event-Loop (Netty) dựa trên luồng dữ liệu (Reactor Flux). Số lượng Worker Thread rất ít (bằng số core CPU).
Lợi ích khi tích hợp AI: Khi ứng dụng gửi Prompt lên LLM và chờ phản hồi stream, Thread sẽ lập tức được "giải phóng" (Non-blocking) để phục vụ request của client khác. Bất cứ khi nào LLM nhả về một token (chữ) mới qua mạng, Event-Loop sẽ nhận tín hiệu (callback) và đẩy (Push) token đó xuống kết nối SSE của client.
Kết quả: Spring WebFlux có thể duy trì hàng chục nghìn kết nối Stream AI cùng lúc mà không bị cạn kiệt CPU hay RAM, tối ưu hiệu năng tuyệt đối cho bài toán AI Chat.
2. Cấu hình quan trọng cho Streaming (SSE)
   Dynamic ChatOptions: OpenAiChatOptions (và các lớp tương tự) thiết kế theo mẫu Builder, cho phép truyền tham số temperature và maxTokens thay đổi linh hoạt cho từng Request mà không ảnh hưởng tới Bean toàn cục.
   X-Accel-Buffering: no: Đây là Header bắt buộc khi cấu hình Stream HTTP. Nếu API đi qua các Reverse Proxy (như Nginx), Proxy thường có xu hướng "đệm" (Buffer) dữ liệu lại cho đầy cục rồi mới trả về Client. Việc set Header này bắt Proxy xả thẳng (flush) từng chữ cái vừa sinh ra từ AI về UI, tránh hiện tượng giao diện bị "đơ" một lúc rồi mới xuất hiện toàn bộ kết quả.