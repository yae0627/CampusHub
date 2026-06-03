package com.campushub.campusbackend.interfaces.content;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.content.dto.response.*;
import com.campushub.campusbackend.application.content.service.ContentApplicationService;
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
class ContentControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;
    @MockitoBean
    private ContentApplicationService contentApplicationService;
    @MockitoBean
    private AuthContextService authContextService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        AuthContext ctx = new AuthContext(1L, "123456789", Identity.NORMAL);
        when(authContextService.resolve("Bearer test-token")).thenReturn(ctx);
    }

    @Test
    void publishDemand_shouldReturn200() throws Exception {
        CreateDemandResponse resp = new CreateDemandResponse();
        resp.setContentId(100L); resp.setTitle("Test");
        when(contentApplicationService.publishDemand(eq(1L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/contents/demands")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Test\",\"description\":\"desc\",\"location\":\"NJU\",\"reward\":50,\"isNeedAgree\":false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.contentId").value(100));
    }

    @Test
    void publishInformation_shouldReturn200() throws Exception {
        CreateInformationResponse resp = new CreateInformationResponse();
        resp.setContentId(200L); resp.setTitle("Info");
        when(contentApplicationService.publishInformation(eq(1L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/contents/information")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Info\",\"description\":\"info desc\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void listDemands_shouldReturn200() throws Exception {
        DemandPageResponse page = new DemandPageResponse();
        page.setItems(List.of()); page.setTotal(0L);
        when(contentApplicationService.listDemands(any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/contents/demands"))
            .andExpect(status().isOk());
    }

    @Test
    void listInformation_shouldReturn200() throws Exception {
        InformationPageResponse page = new InformationPageResponse();
        page.setItems(List.of()); page.setTotal(0L);
        when(contentApplicationService.listInformation(any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/contents/information"))
            .andExpect(status().isOk());
    }

    @Test
    void getDemandDetail_shouldReturn200() throws Exception {
        DemandDetailResponse resp = new DemandDetailResponse();
        resp.setContentId(100L); resp.setTitle("Demand");
        when(contentApplicationService.getDemandDetail(eq(100L), any())).thenReturn(resp);

        mockMvc.perform(get("/api/contents/demands/100"))
            .andExpect(status().isOk());
    }

    @Test
    void getInformationDetail_shouldReturn200() throws Exception {
        InformationDetailResponse resp = new InformationDetailResponse();
        resp.setContentId(200L); resp.setTitle("Info");
        when(contentApplicationService.getInformationDetail(eq(200L), any())).thenReturn(resp);

        mockMvc.perform(get("/api/contents/information/200"))
            .andExpect(status().isOk());
    }

    @Test
    void addFavorite_shouldReturn200() throws Exception {
        FavoriteResponse resp = new FavoriteResponse();
        resp.setFavoriteId(1L);
        when(contentApplicationService.addFavorite(1L, 100L)).thenReturn(resp);

        mockMvc.perform(post("/api/contents/100/favorites")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void removeFavorite_shouldReturn200() throws Exception {
        doNothing().when(contentApplicationService).removeFavorite(1L, 100L);

        mockMvc.perform(delete("/api/contents/100/favorites")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void deleteDemand_shouldReturn200() throws Exception {
        doNothing().when(contentApplicationService).deleteDemand(1L, 100L);

        mockMvc.perform(delete("/api/contents/demands/100")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void likeInformation_shouldReturn200() throws Exception {
        LikeResponse resp = new LikeResponse();
        resp.setContentId(200L); resp.setLikeCount(1L);
        when(contentApplicationService.likeInformation(1L, 200L)).thenReturn(resp);

        mockMvc.perform(post("/api/contents/information/200/like")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void unlikeInformation_shouldReturn200() throws Exception {
        LikeResponse resp = new LikeResponse();
        resp.setContentId(200L); resp.setLikeCount(0L);
        when(contentApplicationService.unlikeInformation(1L, 200L)).thenReturn(resp);

        mockMvc.perform(delete("/api/contents/information/200/like")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void listFavorites_shouldReturn200() throws Exception {
        FavoritePageResponse page = new FavoritePageResponse();
        page.setItems(List.of()); page.setTotal(0L);
        when(contentApplicationService.listFavorites(eq(1L), any())).thenReturn(page);

        mockMvc.perform(get("/api/users/favorites")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(post("/api/contents/demands")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isUnauthorized());
    }
}
