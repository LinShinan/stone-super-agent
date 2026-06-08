package com.stone.ssagent.app;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class RelationshipAppTest {

    @Autowired
    private RelationshipApp relationshipApp;

    @Test
    public void testChat(){
        String chatId = UUID.randomUUID().toString();
        String answer = relationshipApp.chat("你好，我是Stone", chatId);

        answer = relationshipApp.chat("你好，我的朋友叫Jack",chatId);
        Assertions.assertNotNull(answer);

        answer = relationshipApp.chat("请问我叫什么，我的朋友叫什么",chatId);
        Assertions.assertNotNull(answer);
    }

}