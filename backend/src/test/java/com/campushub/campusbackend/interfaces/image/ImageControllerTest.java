package com.campushub.campusbackend.interfaces.image;

import com.campushub.campusbackend.application.common.AuthContext;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.image.dto.response.ImageItemResponse;
import com.campushub.campusbackend.application.image.service.ImageApplicationService;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class ImageControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @MockitoBean
    private ImageApplicationService imageApplicationService;
    @MockitoBean
    private AuthContextService authContextService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        AuthContext ctx = new AuthContext(1L, "123456789", Identity.NORMAL);
        when(authContextService.resolve("Bearer test-token")).thenReturn(ctx);
    }

    @Test
    void uploadImage_shouldReturn200() throws Exception {
        ImageItemResponse resp = new ImageItemResponse();
        resp.setImageId(1L); resp.setUrl("https://img.com/test.png");
        when(imageApplicationService.upload(any(), eq(1L))).thenReturn(resp);

        mockMvc.perform(post("/api/images")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fileName\":\"test.png\",\"mimeType\":\"image/png\",\"size\":100,\"base64Content\":\"aaaa\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void getImage_shouldReturn200() throws Exception {
        ImageItemResponse resp = new ImageItemResponse();
        resp.setImageId(1L); resp.setName("test.png");
        when(imageApplicationService.getById(1L, 1L)).thenReturn(resp);

        mockMvc.perform(get("/api/images/1")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void deleteImage_shouldReturn200() throws Exception {
        doNothing().when(imageApplicationService).delete(1L, 1L);

        mockMvc.perform(delete("/api/images/1")
                .header("Authorization", "Bearer test-token"))
            .andExpect(status().isOk());
    }

    @Test
    void noAuth_shouldReturn401() throws Exception {
        when(authContextService.resolve(null))
            .thenThrow(new BusinessException(ErrorCode.AUTH_TOKEN_MISSING, "missing"));

        mockMvc.perform(post("/api/images").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }
}
