package com.stone.ssagent.task;

import com.stone.ssagent.constants.RedisConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Set;

@Component
@Slf4j
public class ChatIdCleanTask {

    @Autowired
    private StringRedisTemplate redisTemplate;
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanExpiredChatIds(){
        ZSetOperations<String, String> zSetOps = redisTemplate.opsForZSet();
        //1. 获取所有对话id
        Set<String> ids = zSetOps.range(RedisConstant.IDS_KEY, 0, -1);
        if(CollectionUtils.isEmpty(ids)){
            return;
        }
        //2. 如果有对话id过期了，在集合中删除对话id
        int removedCount = 0;
        for(String id: ids){
            Boolean isExist = redisTemplate.hasKey(RedisConstant.KEY_PREFIX+id);
            if(!isExist){
                zSetOps.remove(RedisConstant.IDS_KEY,id);
                removedCount++;
            }
        }
        log.info("已删除{}个过期对话id",removedCount);
    }
}
