package com.campushub.campusbackend.integration;

import com.campushub.campusbackend.application.comment.dto.request.CreateCommentRequest;
import com.campushub.campusbackend.application.comment.dto.response.CommentPageResponse;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;
import com.campushub.campusbackend.application.comment.impl.CommentApplicationServiceImpl;
import com.campushub.campusbackend.application.content.dto.request.CreateInformationRequest;
import com.campushub.campusbackend.application.content.dto.response.CreateInformationResponse;
import com.campushub.campusbackend.application.content.dto.response.FavoriteResponse;
import com.campushub.campusbackend.application.content.dto.response.InformationDetailResponse;
import com.campushub.campusbackend.application.content.dto.response.LikeResponse;
import com.campushub.campusbackend.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 内容集成测试：资讯发布、点赞、评论、回复、收藏。
 */
@Tag("integration-test")
class ContentIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private CommentApplicationServiceImpl commentService;

    @Test
    @DisplayName("资讯流程：发布 → 点赞 → 评论 → 回复 → 收藏 → 验证")
    void informationFullChain() {
        Long userAId = registerUser("202600041", "Password123!", "InfoAuthor");
        Long userBId = registerUser("202600042", "Password456!", "InfoReader");

        // 发布资讯
        CreateInformationRequest infoReq = new CreateInformationRequest();
        infoReq.setTitle("校园文化节活动通知");
        infoReq.setDescription("本学期校园文化节将于下周五举行，届时将有社团展演、美食摊位等活动，欢迎全校师生参加。");
        infoReq.setTags(List.of("LEARNING_MATERIAL", "CAMPUS_NEWS"));

        CreateInformationResponse infoRes = contentService.publishInformation(userAId, infoReq);
        assertEquals("校园文化节活动通知", infoRes.getTitle());
        assertEquals(userAId, infoRes.getAuthorId());
        Long infoId = infoRes.getContentId();

        // 点赞
        LikeResponse likeRes = contentService.likeInformation(userBId, infoId);
        assertEquals(1L, likeRes.getLikeCount());

        // 顶级评论
        CreateCommentRequest commentReq = new CreateCommentRequest();
        commentReq.setTargetId(infoId);
        commentReq.setTargetType("CONTENT");
        commentReq.setText("活动很有意义，一定参加！");
        CreateCommentResponse commentRes = commentService.createComment(userBId, commentReq);
        assertEquals(userBId, commentRes.getAuthorId());
        Long topCommentId = commentRes.getCommentId();

        // 回复评论
        CreateCommentRequest replyReq = new CreateCommentRequest();
        replyReq.setTargetId(infoId);
        replyReq.setTargetType("CONTENT");
        replyReq.setParentCommentId(topCommentId);
        replyReq.setText("欢迎参加！记得提前在系统报名哦。");
        CreateCommentResponse replyRes = commentService.createComment(userAId, replyReq);
        assertEquals(userAId, replyRes.getAuthorId());

        // 收藏
        FavoriteResponse favRes = contentService.addFavorite(userBId, infoId);
        assertEquals(infoId, favRes.getContentId());

        // 数据库计数验证（绕过 JPA 缓存）
        assertEquals(1L, jdbcTemplate.queryForObject(
            "SELECT like_count FROM contents WHERE content_id = ?", Long.class, infoId));
        assertEquals(1L, jdbcTemplate.queryForObject(
            "SELECT comment_count FROM contents WHERE content_id = ?", Long.class, infoId));
        assertEquals(1L, jdbcTemplate.queryForObject(
            "SELECT favorite_count FROM contents WHERE content_id = ?", Long.class, infoId));

        // B 视角：已点赞 + 已收藏
        InformationDetailResponse detailB = contentService.getInformationDetail(infoId, userBId);
        assertTrue(detailB.getLiked());
        assertTrue(detailB.getFavorited());

        // A 视角：未点赞 + 未收藏
        InformationDetailResponse detailA = contentService.getInformationDetail(infoId, userAId);
        assertFalse(detailA.getLiked());
        assertFalse(detailA.getFavorited());

        // 验证评论列表
        CommentPageResponse topComments = commentService.listComments(infoId, "CONTENT", 1, 10);
        assertEquals(1, topComments.getItems().size());
        assertEquals(1L, topComments.getItems().get(0).getReplyCount());

        CommentPageResponse replies = commentService.listReplies(topCommentId, 1, 10);
        assertEquals(1, replies.getItems().size());
    }
}
