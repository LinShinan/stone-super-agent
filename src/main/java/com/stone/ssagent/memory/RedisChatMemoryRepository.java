package com.stone.ssagent.memory;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.Message;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.*;

import static com.stone.ssagent.constants.RedisConstant.*;

/**
 * 基于 Redis 的 ChatMemoryRepository 实现
 * <p>
 * 使用 {@link MessageJsonUtil} 进行 Message ↔ JSON 的序列化/反序列化，
 * 避开 Spring AI Message 接口无法被 Jackson 多态反序列化的已知问题。
 */
@Component
@Slf4j
public class RedisChatMemoryRepository implements ChatMemoryRepository {

    private final StringRedisTemplate redisTemplate;

    public RedisChatMemoryRepository(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String getKey(String conversationId) {
        return KEY_PREFIX + conversationId;
    }

    /**
     * 查询所有对话id
     */
    @Override
    public List<String> findConversationIds() {
        Set<String> ids = redisTemplate.opsForZSet().reverseRange(IDS_KEY, 0, -1);
        if (CollectionUtils.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return new ArrayList<>(ids);
    }

    /**
     * 根据对话id查询对话消息列表
     */
    @Override
    public List<Message> findByConversationId(String conversationId) {
        if (!StringUtils.hasText(conversationId)) {
            return Collections.emptyList();
        }

        List<String> jsonList = redisTemplate.opsForList().range(getKey(conversationId), 0, -1);
        if (CollectionUtils.isEmpty(jsonList)) {
            return Collections.emptyList();
        }

        // 被查看后重新设置过期时间
        redisTemplate.expire(getKey(conversationId), Duration.ofDays(TTL_DAYS));

        return jsonList.stream()
                .map(s -> {
                    try {
                        return MessageJsonUtil.toMessage(s);
                    } catch (Exception e) {
                        log.warn("Message JSON 反序列化失败: {}", s, e);
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 保存对话消息列表（先删后增）
     */
    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        if (!StringUtils.hasText(conversationId) || CollectionUtils.isEmpty(messages)) {
            return;
        }

        String key = getKey(conversationId);
        ListOperations<String, String> listOps = redisTemplate.opsForList();

        // 先删后增
        this.deleteByConversationId(conversationId);

        List<String> jsonList = messages.stream()
                .map(m -> {
                    try {
                        return MessageJsonUtil.toJson(m);
                    } catch (Exception e) {
                        log.warn("Message JSON 序列化失败: {}", m, e);
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .toList();

        listOps.rightPushAll(key, jsonList);

        // 设置过期时间 + 注册对话id
        redisTemplate.expire(key, Duration.ofDays(TTL_DAYS));
        redisTemplate.opsForZSet().add(IDS_KEY, conversationId, System.currentTimeMillis());
    }

    /**
     * 删除对话
     */
    @Override
    public void deleteByConversationId(String conversationId) {
        if (!StringUtils.hasText(conversationId)) {
            return;
        }
        redisTemplate.delete(getKey(conversationId));
        redisTemplate.opsForZSet().remove(IDS_KEY, conversationId);
    }

}
