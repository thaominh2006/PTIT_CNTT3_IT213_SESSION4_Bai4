package ra.edu.session4_bai4.controller;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@Slf4j
@RestController
@RequestMapping("/api/v1/incident")
@RequiredArgsConstructor
public class IncidentStreamController {
    private final ChatModel chatModel;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<Flux<String>> streamIncidentAnalysis(
            @RequestParam String rawMessage,
            @RequestParam(defaultValue = "0.5") Float temp,
            @RequestParam(defaultValue = "1000") Integer maxTokens) {

        log.info("Nhận request stream phân tích sự cố. Temp: {}, MaxTokens: {}", temp, maxTokens);

        // Cấu hình linh động (Dynamic ChatOptions) ghi đè tham số cho riêng request này
        OpenAiChatOptions dynamicOptions = OpenAiChatOptions.builder()
                .withTemperature(temp)
                .withMaxTokens(maxTokens)
                .build();

        Prompt prompt = new Prompt("Phân tích tin nhắn sự cố: " + rawMessage, dynamicOptions);

        // Gọi Stream từ LLM
        Flux<String> streamFlux = chatModel.stream(prompt)
                .map(response -> {
                    String content = response.getResult().getOutput().getContent();
                    return content != null ? content : "";
                })
                .doOnComplete(() -> log.info("Đã hoàn thành stream."));

        // Trả về ResponseEntity với Header X-Accel-Buffering: no để chặn Nginx đệm dữ liệu SSE
        return ResponseEntity.ok()
                .header("X-Accel-Buffering", "no")
                .body(streamFlux);
    }
}
