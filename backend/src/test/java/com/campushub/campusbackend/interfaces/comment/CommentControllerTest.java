package com.campushub.campusbackend.interfaces.comment;

import com.campushub.campusbackend.application.comment.dto.response.CommentLikeResponse;
import com.campushub.campusbackend.application.comment.dto.response.CommentPageResponse;
import com.campushub.campusbackend.application.comment.dto.response.CreateCommentResponse;
import com.campushub.campusbackend.application.comment.service.CommentApplicationService;
import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Identity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class CommentControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;
    @MockitoBean
    private CommentApplicationService commentApplicationService;
    @MockitoBean
    private AuthContextService authContextService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        AuthContext ctx = new AuthContext(1L, "123456789", Identity.NORMAL);
        when(authContextService.resolve("Bearer test-token")).thenReturn(ctx);
    }

    @Test
    void createComment_shouldReturn200() throws Exception {
        CreateCommentResponse resp = new CreateCommentResponse();
        resp.setCommentId(1L); resp.setText("test");
        when(commentApplicationService.createComment(eq(1L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/comments")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetId\":100,\"targetType\":\"CONTENT\",\"text\":\"Nice!\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void listComments_shouldReturn200() throws Exception {
        CommentPageResponse page = new CommentPageResponse();
        page.setItems(List.of()); page.setTotal(0L);
        when(commentApplicationService.listComments(eq(100L), eq("CONTENT"), anyInt(), anyInt())).thenReturn(page);

        mockMvc.perform(get("/api/comments?targetId=100&targetType=CONTENT"))
            .andExpect(status().isOk());
    }

    @Test
    void listReplies_shouldReturn200() throws Exception {
        when(commentApplicationService.listReplies(eq(1L), anyInt(), anyInt()))
            .thenReturn(new CommentPageResponse());

        mockMvc.perform(get("/api/comments?parentCommentId=1"))
            .andExpect(status().isOk());
    }

    @Test
    void likeComment_shouldReturn200() throws Exception {
        CommentLikeResponse resp = new CommentLikeResponse();
        resp.setCommentId(1L); resp.setLikeCount(1L);
        when(commentApplicationService.likeComment(1L, 1L)).thenReturn(resp);

        mockMvc.perform(post("/api/comments/1/like")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void unlikeComment_shouldReturn200() throws Exception {
        CommentLikeResponse resp = new CommentLikeResponse();
        resp.setCommentId(1L); resp.setLikeCount(0L);
        when(commentApplicationService.unlikeComment(1L, 1L)).thenReturn(resp);

        mockMvc.perform(delete("/api/comments/1/like")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void deleteComment_shouldReturn200() throws Exception {
        doNothing().when(commentApplicationService).deleteComment(1L, 1L);

        mockMvc.perform(delete("/api/comments/1")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(post("/api/comments").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }
}
