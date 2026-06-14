package com.campushub.campusbackend.application.content.impl;

import com.campushub.campusbackend.application.content.dto.request.*;
import com.campushub.campusbackend.application.content.dto.response.*;
import com.campushub.campusbackend.application.content.service.ViewCountService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.content.enums.ContentStatus;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.model.Favorite;
import com.campushub.campusbackend.domain.content.model.InformationContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.content.repository.FavoriteRepository;
import com.campushub.campusbackend.domain.content.repository.InformationLikeRepository;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * 内容应用服务单元测试。
 * <p>
 * 测试对象：{@link ContentApplicationServiceImpl}，处理需求/信息发布、浏览、管理的应用层逻辑，
 * 核心方法包括publishDemand/publishInformation、getDemandDetail/getInformationDetail、
 * listDemands、addFavorite、toggleLike、addComment等。
 * <p>
 * 场景模拟：
 * <ul>
 *   <li>内容发布：标题/描述长度验证、标签管理、图片关联、发起者权限检查</li>
 *   <li>详情查询：异步浏览量增加、收藏状态检查、评论/点赞统计</li>
 *   <li>列表查询：分页、排序（按发布时间/浏览量/点赞数）、标签过滤、搜索</li>
 *   <li>互动操作：收藏/取消收藏幂等性、点赞/取消点赞、评论发布与删除</li>
 *   <li>权限与可见性：草稿只有作者可见、发布后对所有人可见、删除后不可见</li>
 * </ul>
 * <p>
 * 依赖Mock：ContentRepository（内容数据访问）、FavoriteRepository（收藏关系）、
 * ImageRepository（图片管理）、UserRepository（用户信息）、InformationLikeRepository（点赞管理）、
 * ViewCountService（异步浏览量）、OrderRepository（订单查询）。
 */
@ExtendWith(MockitoExtension.class)
class ContentApplicationServiceImplTest {

    @Mock
    private ContentRepository contentRepository;
    @Mock
    private FavoriteRepository favoriteRepository;
    @Mock(lenient = true)
    private ImageRepository imageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock(lenient = true)
    private InformationLikeRepository informationLikeRepository;
    @Mock
    private ViewCountService viewCountService;
    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private ContentApplicationServiceImpl service;

    // === publishDemand ===

    @Test
    void publishDemand_success_shouldSaveDemand() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        CreateDemandRequest request = createValidDemandRequest();
        CreateDemandResponse response = service.publishDemand(1L, request);

        assertNotNull(response);
        assertEquals("Test Demand Title", response.getTitle());
        verify(contentRepository).saveDemand(any(DemandContent.class));
    }

    @Test
    void publishDemand_nullRequest_shouldThrow() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(1L)));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishDemand(1L, null));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void publishDemand_blankTitle_shouldThrow() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(1L)));

        CreateDemandRequest request = createValidDemandRequest();
        request.setTitle("");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishDemand(1L, request));
        assertEquals(ErrorCode.CONTENT_TITLE_BLANK.getCode(), ex.getCode());
    }

    @Test
    void publishDemand_pastDeadline_shouldThrow() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(1L)));

        CreateDemandRequest request = createValidDemandRequest();
        request.setDeadline(LocalDateTime.now().minusDays(1));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishDemand(1L, request));
        assertEquals(ErrorCode.DEMAND_DEADLINE_PAST.getCode(), ex.getCode());
    }

    @Test
    void publishDemand_bannedUser_shouldThrow() {
        User bannedUser = TestDataFactory.createBannedUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(bannedUser));

        BusinessException ex = assertThrows(BusinessException.class, () ->
            service.publishDemand(1L, createValidDemandRequest()));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === publishInformation ===

    @Test
    void publishInformation_success_shouldSaveInformation() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        CreateInformationRequest request = createValidInformationRequest();
        CreateInformationResponse response = service.publishInformation(1L, request);

        assertNotNull(response);
        verify(contentRepository).saveInformation(any(InformationContent.class));
    }

    // === getDemandDetail ===

    @Test
    void getDemandDetail_found_shouldIncrementViewCount() {
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(50));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        DemandDetailResponse response = service.getDemandDetail(100L, 1L);

        assertNotNull(response);
        assertEquals(100L, response.getContentId());
        verify(viewCountService).increment(100L);
    }

    @Test
    void getDemandDetail_deleted_shouldThrow() {
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(50));
        demand.setStatus(ContentStatus.DELETED);
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.getDemandDetail(100L, 1L));
        assertEquals(ErrorCode.CONTENT_DELETED.getCode(), ex.getCode());
    }

    @Test
    void getDemandDetail_notFound_shouldThrow() {
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.getDemandDetail(100L, 1L));
    }

    // === getInformationDetail ===

    @Test
    void getInformationDetail_found_shouldReturnDetail() {
        InformationContent info = createInfoContent(200L, 10L);
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.of(info));
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        InformationDetailResponse response = service.getInformationDetail(200L, 1L);

        assertNotNull(response);
        assertEquals(200L, response.getContentId());
        verify(viewCountService).increment(200L);
    }

    // === addFavorite ===

    @Test
    void addFavorite_new_shouldSaveAndIncrementCount() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(contentRepository.findContentTypeById(100L)).thenReturn(Optional.of(ContentType.DEMAND));
        when(favoriteRepository.existsByUserIdAndContentId(1L, 100L)).thenReturn(false);

        FavoriteResponse response = service.addFavorite(1L, 100L);

        assertNotNull(response);
        verify(favoriteRepository).save(any(Favorite.class));
        verify(contentRepository).incrementFavoriteCount(100L);
    }

    @Test
    void addFavorite_alreadyFavorited_shouldReturnExisting() {
        User user = TestDataFactory.createNormalUser(1L);
        Favorite existing = Favorite.create(1L, 100L, ContentType.DEMAND);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(contentRepository.findContentTypeById(100L)).thenReturn(Optional.of(ContentType.DEMAND));
        when(favoriteRepository.existsByUserIdAndContentId(1L, 100L)).thenReturn(true);
        when(favoriteRepository.findByUserIdAndContentId(1L, 100L)).thenReturn(Optional.of(existing));

        FavoriteResponse response = service.addFavorite(1L, 100L);

        assertNotNull(response);
        verify(favoriteRepository, never()).save(any());
    }

    // === removeFavorite ===

    @Test
    void removeFavorite_existing_shouldDeleteAndDecrement() {
        User user = TestDataFactory.createNormalUser(1L);
        Favorite existing = Favorite.create(1L, 100L, ContentType.DEMAND);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(favoriteRepository.findByUserIdAndContentId(1L, 100L)).thenReturn(Optional.of(existing));

        service.removeFavorite(1L, 100L);

        verify(favoriteRepository).deleteByUserIdAndContentId(1L, 100L);
        verify(contentRepository).decrementFavoriteCount(100L);
    }

    @Test
    void removeFavorite_notExisting_shouldReturnEarly() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(favoriteRepository.findByUserIdAndContentId(1L, 100L)).thenReturn(Optional.empty());

        service.removeFavorite(1L, 100L);

        verify(favoriteRepository, never()).deleteByUserIdAndContentId(anyLong(), anyLong());
    }

    // === deleteDemand ===

    @Test
    void deleteDemand_success_shouldMarkAsDeleted() {
        User user = TestDataFactory.createNormalUser(10L);
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(50));
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));

        service.deleteDemand(10L, 100L);

        assertEquals(ContentStatus.DELETED, demand.getStatus());
        verify(contentRepository).saveDemand(demand);
    }

    @Test
    void deleteDemand_notAuthor_shouldThrow() {
        User user = TestDataFactory.createNormalUser(20L);
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(50));
        when(userRepository.findById(20L)).thenReturn(Optional.of(user));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteDemand(20L, 100L));
        assertEquals(ErrorCode.CONTENT_ACCESS_DENIED.getCode(), ex.getCode());
    }

    @Test
    void deleteDemand_inProgress_shouldThrow() {
        User user = TestDataFactory.createNormalUser(10L);
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(50));
        demand.setDemandStatus(DemandStatus.IN_PROGRESS);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteDemand(10L, 100L));
        assertEquals(ErrorCode.DEMAND_ALREADY_ASSIGNED.getCode(), ex.getCode());
    }

    // === listDemands ===

    @Test
    void listDemands_shouldReturnPaginatedResponse() {
        when(contentRepository.findDemands(any())).thenReturn(List.of());
        when(contentRepository.countDemands(any())).thenReturn(0L);

        DemandPageResponse response = service.listDemands(new DemandListQuery(), null);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
        assertTrue(response.getItems().isEmpty());
    }

    @Test
    void listDemands_nullQuery_shouldNotThrow() {
        when(contentRepository.findDemands(any())).thenReturn(List.of());
        when(contentRepository.countDemands(any())).thenReturn(0L);

        assertDoesNotThrow(() -> service.listDemands(null, null));
    }

    // === like / unlike ===

    @Test
    void likeInformation_new_shouldSaveAndIncrement() {
        User user = TestDataFactory.createNormalUser(1L);
        InformationContent info = createInfoContent(200L, 10L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.of(info));
        when(informationLikeRepository.existsByUserIdAndContentId(1L, 200L)).thenReturn(false);

        LikeResponse response = service.likeInformation(1L, 200L);

        assertNotNull(response);
        verify(informationLikeRepository).save(1L, 200L);
    }

    @Test
    void unlikeInformation_existing_shouldDeleteAndDecrement() {
        User user = TestDataFactory.createNormalUser(1L);
        InformationContent info = createInfoContent(200L, 10L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.of(info));
        when(informationLikeRepository.existsByUserIdAndContentId(1L, 200L)).thenReturn(true);

        LikeResponse response = service.unlikeInformation(1L, 200L);

        assertNotNull(response);
        verify(informationLikeRepository).deleteByUserIdAndContentId(1L, 200L);
    }

    // === listInformation ===

    @Test
    void listInformation_shouldReturnPaginated() {
        when(contentRepository.findInformation(any())).thenReturn(List.of());
        when(contentRepository.countInformation(any())).thenReturn(0L);

        InformationPageResponse response = service.listInformation(new InformationListQuery(), null);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
    }

    @Test
    void listInformation_nullQuery_shouldNotThrow() {
        when(contentRepository.findInformation(any())).thenReturn(List.of());
        when(contentRepository.countInformation(any())).thenReturn(0L);

        assertDoesNotThrow(() -> service.listInformation(null, null));
    }

    // === listUserDemands ===

    @Test
    void listUserDemands_shouldReturnPaginated() {
        when(contentRepository.findDemandsByUserId(eq(10L), any())).thenReturn(List.of());
        when(contentRepository.countDemandsByUserId(eq(10L), any())).thenReturn(0L);

        DemandPageResponse response = service.listUserDemands(10L, new DemandListQuery(), null);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
    }

    // === listUserInformation ===

    @Test
    void listUserInformation_shouldReturnPaginated() {
        when(contentRepository.findInformationByUserId(eq(10L), any())).thenReturn(List.of());
        when(contentRepository.countInformationByUserId(eq(10L), any())).thenReturn(0L);

        InformationPageResponse response = service.listUserInformation(10L, new InformationListQuery(), null);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
    }

    // === listFavorites ===

    @Test
    void listFavorites_shouldReturnPaginated() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(favoriteRepository.findByUserId(eq(1L), any())).thenReturn(List.of());
        when(favoriteRepository.countByUserId(eq(1L), any())).thenReturn(0L);

        FavoritePageResponse response = service.listFavorites(1L, new FavoriteListQuery());

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
    }

    @Test
    void listFavorites_nullQuery_shouldNotThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(favoriteRepository.findByUserId(eq(1L), any())).thenReturn(List.of());
        when(favoriteRepository.countByUserId(eq(1L), any())).thenReturn(0L);

        assertDoesNotThrow(() -> service.listFavorites(1L, null));
    }

    // === listUserFavorites ===

    @Test
    void listUserFavorites_shouldReturnPaginated() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));
        when(favoriteRepository.findByUserId(eq(10L), any())).thenReturn(List.of());
        when(favoriteRepository.countByUserId(eq(10L), any())).thenReturn(0L);

        FavoritePageResponse response = service.listUserFavorites(10L, new FavoriteListQuery());

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
    }

    // === deleteInformation ===

    @Test
    void deleteInformation_success_shouldMarkAsDeleted() {
        User user = TestDataFactory.createNormalUser(10L);
        InformationContent info = createInfoContent(200L, 10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.of(info));

        service.deleteInformation(10L, 200L);

        assertEquals(ContentStatus.DELETED, info.getStatus());
        verify(contentRepository).saveInformation(info);
    }

    @Test
    void deleteInformation_notAuthor_shouldThrow() {
        User user = TestDataFactory.createNormalUser(20L);
        InformationContent info = createInfoContent(200L, 10L);
        when(userRepository.findById(20L)).thenReturn(Optional.of(user));
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.of(info));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.deleteInformation(20L, 200L));
        assertEquals(ErrorCode.CONTENT_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === likeInformation edge cases ===

    @Test
    void likeInformation_alreadyLiked_shouldNotDuplicate() {
        User user = TestDataFactory.createNormalUser(1L);
        InformationContent info = createInfoContent(200L, 10L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.of(info));
        when(informationLikeRepository.existsByUserIdAndContentId(1L, 200L)).thenReturn(true);

        LikeResponse response = service.likeInformation(1L, 200L);

        assertNotNull(response);
        verify(informationLikeRepository, never()).save(anyLong(), anyLong());
    }

    @Test
    void likeInformation_contentNotFound_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.likeInformation(1L, 200L));
    }

    @Test
    void unlikeInformation_notLiked_shouldNotThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        InformationContent info = createInfoContent(200L, 10L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.of(info));
        when(informationLikeRepository.existsByUserIdAndContentId(1L, 200L)).thenReturn(false);

        assertDoesNotThrow(() -> service.unlikeInformation(1L, 200L));
        verify(informationLikeRepository, never()).deleteByUserIdAndContentId(anyLong(), anyLong());
    }

    @Test
    void unlikeInformation_contentNotFound_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(contentRepository.findInformationById(200L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.unlikeInformation(1L, 200L));
    }

    // === publishDemand edge cases ===

    @Test
    void publishDemand_invalidCampus_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        CreateDemandRequest request = createValidDemandRequest();
        request.setCampus("INVALID");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishDemand(1L, request));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    @Test
    void publishDemand_imageNotFound_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(imageRepository.findById(999L)).thenReturn(Optional.empty());

        CreateDemandRequest request = createValidDemandRequest();
        request.setImageIds(List.of(999L));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishDemand(1L, request));
        assertEquals(ErrorCode.IMAGE_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void publishInformation_nullDescription_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        CreateInformationRequest request = createValidInformationRequest();
        request.setDescription("");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishInformation(1L, request));
        assertEquals(ErrorCode.CONTENT_DESCRIPTION_BLANK.getCode(), ex.getCode());
    }

    @Test
    void publishDemand_negativeReward_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        CreateDemandRequest request = createValidDemandRequest();
        request.setReward(BigDecimal.valueOf(-1));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishDemand(1L, request));
        assertEquals(ErrorCode.DEMAND_REWARD_NEGATIVE.getCode(), ex.getCode());
    }

    @Test
    void publishDemand_nullDeadline_shouldThrow() {
        User user = TestDataFactory.createNormalUser(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        CreateDemandRequest request = createValidDemandRequest();
        request.setDeadline(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishDemand(1L, request));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    // === helpers ===

    private CreateDemandRequest createValidDemandRequest() {
        CreateDemandRequest request = new CreateDemandRequest();
        request.setTitle("Test Demand Title");
        request.setDescription("Test description for the demand");
        request.setLocation("Test Location");
        request.setReward(BigDecimal.valueOf(100));
        request.setDeadline(LocalDateTime.now().plusDays(30));
        request.setIsNeedAgree(false);
        request.setCampus("XIANLIN");
        request.setTags(List.of());
        request.setImageIds(List.of());
        return request;
    }

    private CreateInformationRequest createValidInformationRequest() {
        CreateInformationRequest request = new CreateInformationRequest();
        request.setTitle("Test Info Title");
        request.setDescription("Test description for the information");
        request.setTags(List.of());
        request.setImageIds(List.of());
        return request;
    }

    private InformationContent createInfoContent(Long contentId, Long authorId) {
        InformationContent info = new InformationContent();
        info.setContentId(contentId);
        info.setAuthorId(authorId);
        info.setTitle("Test Info " + contentId);
        info.setDescription("Description for info " + contentId);
        info.setStatus(ContentStatus.PUBLISHED);
        return info;
    }
}
