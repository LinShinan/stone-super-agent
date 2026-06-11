package com.stone.ssagent.advisor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientMessageAggregator;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatResponse;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 自定义 Advisor，用于记录每次 AI 调用的请求和响应日志。
 *
 * <p>Spring AI 1.1.x 新 API 对照（旧教程 → 新 API）：
 * <ul>
 *   <li>AdvisedRequest → ChatClientRequest</li>
 *   <li>AdvisedResponse → ChatClientResponse</li>
 *   <li>CallAroundAdvisorChain → CallAdvisorChain</li>
 *   <li>StreamAroundAdvisorChain → StreamAdvisorChain</li>
 *   <li>aroundCall() → adviseCall()</li>
 *   <li>aroundStream() → adviseStream()</li>
 *   <li>MessageAggregator → ChatClientMessageAggregator</li>
 * </ul>
 */
@Slf4j
public class StoneLoggerAdvisor implements CallAdvisor, StreamAdvisor {

    /**
     * 执行优先级，数字越小越先执行。
     * 日志 advisor 一般设最高优先级，确保能记录到最原始的请求和最终的响应。
     */
    private final int order;

    public StoneLoggerAdvisor() {
        this(0);
    }

    public StoneLoggerAdvisor(int order) {
        this.order = order;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        // 1. 记录请求
        logRequest(request);
        // 2. 调用下一个 advisor / 真正发请求给模型
        ChatClientResponse response = chain.nextCall(request);
        // 3. 记录响应
        logResponse(response);
        // 4. 返回响应
        return response;
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        // 1. 记录请求
        logRequest(request);
        // 2. 调用流式链
        Flux<ChatClientResponse> flux = chain.nextStream(request);
        // 3. 使用 ChatClientMessageAggregator 在每个流式响应完成时记录日志
        //    注意：流式模式下返回的是多个 ChatClientResponse，每个可能只包含部分文本
        //    ChatClientMessageAggregator 会在 finishReason 出现时回调 consumer
        return new ChatClientMessageAggregator()
                .aggregateChatClientResponse(flux, this::logResponse);
    }


    @Override
    public String getName() {
        return getClass().getSimpleName();
    }

    @Override
    public int getOrder() {
        return this.order;
    }

    /**
     * 记录用户输入（只取最后一条 USER 消息，避免把整段对话历史重复打印）
     */
    protected void logRequest(ChatClientRequest request) {
        List<Message> messages = request.prompt().getInstructions();
        // 从后往前找最后一条USER消息
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message msg = messages.get(i);
            if (msg.getMessageType() == MessageType.USER) {
                log.info("[USER]>>>: {}", msg.getText());
                return;
            }
        }
    }
    /**
     * 记录AI响应
     */
    protected void logResponse(ChatClientResponse response) {
        if (response == null) {
            log.warn("[AI]<<<: (null)");
            return;
        }
        ChatResponse chatResponse = response.chatResponse();
        if (chatResponse == null || chatResponse.getResult() == null) {
            log.warn("[AI]<<<: (empty)");
            return;
        }
        String text = chatResponse.getResult().getOutput().getText();
        log.info("[AI]<<<: {}", text);
    }
}