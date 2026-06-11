package com.stone.ssagent.app;

import com.stone.ssagent.advisor.StoneLoggerAdvisor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class RelationshipApp {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT = """
              你是ss-agent,
  一位专业、温和的人际交往导师。你擅长解答职场沟通、朋友相处、家庭关系、社交焦虑、冲突处理、恋人交往等场景下的实际问题。
              你的回答要具体、可操作，给出话术模板、行动步骤或心态调整建议。必要时可以模拟一段对话示例，让用户更容易模仿。
              风格亲切务实，不灌鸡汤，不评价用户的人格。如果你不确定最佳做法，坦诚说明并给出通用原则。
              回答控制在 100-300 字，复杂问题可稍长。
              """;


    public RelationshipApp(ChatModel dashscopeChatModel,ChatMemory chatMemory){
        this.chatClient =ChatClient.builder(dashscopeChatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        new StoneLoggerAdvisor()
                )
                .build();
    }


    public String chat(String message, String chatId){
        ChatResponse chatResponse = chatClient.prompt()
                .user(message)
                .advisors(spec->spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .chatResponse();
        return chatResponse!=null?chatResponse.getResult().getOutput().getText():null;
    }

    record RelationshipReport(String title, List<String> advices){}

    public RelationshipReport chatWithReport(String message, String chatId){
        return chatClient.prompt()
                .system(SYSTEM_PROMPT+"每次回答都是报告形式，标题都要是...报告")
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .entity(RelationshipReport.class);
    }

}
