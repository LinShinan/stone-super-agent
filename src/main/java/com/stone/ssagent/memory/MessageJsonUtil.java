package com.stone.ssagent.memory;

import cn.hutool.json.JSONUtil;
import org.springframework.ai.chat.messages.*;

public class MessageJsonUtil {

    /**
     * Message → JSON 字符串
     * <p>
     * 使用 StoneMessage 作为中间 POJO，绕过 Spring AI Message 接口的 Jackson 序列化问题。
     */
    public static String toJson(Message message) {
        StoneMessage stoneMessage = new StoneMessage();

        // 显式转换 messageType（枚举 → 字符串），不用 BeanUtil 隐式转换
        stoneMessage.setMessageType(message.getMessageType().name());
        stoneMessage.setTextContent(message.getText());
        stoneMessage.setMetadata(message.getMetadata());

        // media: 只有实现了 MediaContent 的消息才有
        if (message instanceof org.springframework.ai.content.MediaContent mc) {
            stoneMessage.setMedia(mc.getMedia());
        }

        // toolCalls: AssistantMessage 特有
        if (message instanceof AssistantMessage assistantMessage) {
            stoneMessage.setToolCalls(assistantMessage.getToolCalls());
        }

        // toolResponses: ToolResponseMessage 特有
        if (message instanceof ToolResponseMessage toolResponseMessage) {
            stoneMessage.setToolResponses(toolResponseMessage.getResponses());
        }

        return JSONUtil.toJsonStr(stoneMessage);
    }

    /**
     * JSON 字符串 → Message
     * <p>
     * 根据 messageType 还原为对应的 Spring AI Message 实现类。
     */
    public static Message toMessage(String json) {
        StoneMessage stoneMessage = JSONUtil.toBean(json, StoneMessage.class);
        MessageType messageType = MessageType.valueOf(stoneMessage.getMessageType());

        return switch (messageType) {
            case SYSTEM -> SystemMessage.builder()
                    .text(stoneMessage.getTextContent())
                    .metadata(stoneMessage.getMetadata())
                    .build();

            case USER -> UserMessage.builder()
                    .text(stoneMessage.getTextContent())
                    .metadata(stoneMessage.getMetadata())
                    .media(stoneMessage.getMedia())
                    .build();

            case ASSISTANT -> AssistantMessage.builder()
                    .content(stoneMessage.getTextContent())
                    .properties(stoneMessage.getMetadata())
                    .toolCalls(stoneMessage.getToolCalls())
                    .media(stoneMessage.getMedia())
                    .build();

            case TOOL -> ToolResponseMessage.builder()
                    .responses(stoneMessage.getToolResponses())
                    .metadata(stoneMessage.getMetadata())
                    .build();
        };
    }

}
