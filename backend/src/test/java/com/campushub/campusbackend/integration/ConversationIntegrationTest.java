package com.campushub.campusbackend.integration;

import com.campushub.campusbackend.application.communication.dto.request.SendMessageRequest;
import com.campushub.campusbackend.application.communication.dto.response.ConversationResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessagePageResponse;
import com.campushub.campusbackend.application.communication.dto.response.MessageResponse;
import com.campushub.campusbackend.application.communication.impl.ConversationApplicationServiceImpl;
import com.campushub.campusbackend.application.communication.impl.MessageApplicationServiceImpl;
import com.campushub.campusbackend.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 聊天集成测试：消息收发、软删除、撤回。
 */
@Tag("integration-test")
class ConversationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MessageApplicationServiceImpl messageService;

    @Autowired
    private ConversationApplicationServiceImpl conversationService;

    @Test
    @DisplayName("会话流程：双用户互发消息 → 删除消息 → 撤回消息 → 验证")
    void conversationFullChain() {
        Long userAId = registerUser("202600051", "Password123!", "ChatUserA");
        Long userBId = registerUser("202600052", "Password456!", "ChatUserB");

        // A 发送消息给 B
        SendMessageRequest msgReq1 = new SendMessageRequest();
        msgReq1.setParticipantId(userBId);
        msgReq1.setContent("你好，请问明天的活动是几点开始？");
        MessageResponse msgRes1 = messageService.sendMessage(userAId, msgReq1);
        assertEquals(userAId, msgRes1.getSenderId());
        Long conversationId = msgRes1.getConversationId();
        Long msgId1 = msgRes1.getMessageId();

        // B 回复
        SendMessageRequest msgReq2 = new SendMessageRequest();
        msgReq2.setParticipantId(userAId);
        msgReq2.setContent("下午3点，在图书馆一楼。");
        MessageResponse msgRes2 = messageService.sendMessage(userBId, msgReq2);
        assertEquals(conversationId, msgRes2.getConversationId());
        assertEquals(userBId, msgRes2.getSenderId());
        Long msgId2 = msgRes2.getMessageId();

        // 会话列表
        List<ConversationResponse> convsA = conversationService.getConversations(userAId, null);
        assertEquals(1, convsA.size());
        assertEquals(userBId, convsA.get(0).getParticipantId());
        assertEquals("ChatUserB", convsA.get(0).getParticipantName());

        List<ConversationResponse> convsB = conversationService.getConversations(userBId, null);
        assertEquals(1, convsB.size());
        assertEquals(userAId, convsB.get(0).getParticipantId());

        // 双方都能看到 2 条消息
        assertEquals(2, conversationService.getConversationMessages(conversationId, userAId, 1, 20).getTotal());
        assertEquals(2, conversationService.getConversationMessages(conversationId, userBId, 1, 20).getTotal());

        // B 删除 A 的消息（接收者侧软删除）
        messageService.deleteMessage(msgId1, userBId);
        MessagePageResponse msgsBAfter = conversationService.getConversationMessages(conversationId, userBId, 1, 20);
        assertEquals(1, msgsBAfter.getTotal(), "B 只能看到自己消息");
        assertEquals(msgId2, msgsBAfter.getItems().get(0).getMessageId());

        // A 仍然能看到 2 条
        assertEquals(2, conversationService.getConversationMessages(conversationId, userAId, 1, 20).getTotal());

        // B 撤回自己的消息
        messageService.recallMessage(msgId2, userBId);
        MessagePageResponse msgsAAfter = conversationService.getConversationMessages(conversationId, userAId, 1, 20);
        assertTrue(msgsAAfter.getItems().stream()
            .anyMatch(m -> m.getMessageId().equals(msgId2) && m.getIsRecalled()));
    }
}
