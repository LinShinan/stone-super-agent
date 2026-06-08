package com.stone.ssagent.test.invoke;

import jakarta.annotation.Resource;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class SpringAIInvoke implements CommandLineRunner {

//    @Resource：默认按名称注入（byName），找不到再按类型
//    @Autowired：默认按类型注入（byType）
    @Autowired
    private ChatModel dashscopeChatModel;

    @Override
    public void run(String... args) throws Exception {
        AssistantMessage msg = dashscopeChatModel.call(new Prompt("Hello, what's your name?"))
                .getResult()
                .getOutput();
        System.out.println(msg.getText());
    }
}
