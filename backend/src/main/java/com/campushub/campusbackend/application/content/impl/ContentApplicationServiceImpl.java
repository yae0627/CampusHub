package com.campushub.campusbackend.application.content.impl;

import com.campushub.campusbackend.application.content.dto.request.CreateDemandRequest;
import com.campushub.campusbackend.application.content.dto.request.CreateInformationRequest;
import com.campushub.campusbackend.application.content.dto.request.DemandListQuery;
import com.campushub.campusbackend.application.content.dto.request.FavoriteListQuery;
import com.campushub.campusbackend.application.content.dto.request.InformationListQuery;
import com.campushub.campusbackend.application.content.dto.response.CreateDemandResponse;
import com.campushub.campusbackend.application.content.dto.response.CreateInformationResponse;
import com.campushub.campusbackend.application.content.dto.response.DemandDetailResponse;
import com.campushub.campusbackend.application.content.dto.response.DemandListItemResponse;
import com.campushub.campusbackend.application.content.dto.response.DemandPageResponse;
import com.campushub.campusbackend.application.content.dto.response.FavoriteListItemResponse;
import com.campushub.campusbackend.application.content.dto.response.FavoritePageResponse;
import com.campushub.campusbackend.application.content.dto.response.FavoriteResponse;
import com.campushub.campusbackend.application.content.dto.response.InformationDetailResponse;
import com.campushub.campusbackend.application.content.dto.response.InformationListItemResponse;
import com.campushub.campusbackend.application.content.dto.response.InformationPageResponse;
import com.campushub.campusbackend.application.content.dto.response.LikeResponse;
import com.campushub.campusbackend.application.content.service.ContentApplicationService;
import com.campushub.campusbackend.application.content.service.ViewCountService;
import com.campushub.campusbackend.application.image.dto.response.ImageItemResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.content.enums.ContentStatus;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import com.campushub.campusbackend.domain.content.enums.DemandTag;
import com.campushub.campusbackend.domain.content.enums.InformationTag;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.model.Favorite;
import com.campushub.campusbackend.domain.content.model.InformationContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.content.repository.FavoriteRepository;
import com.campushub.campusbackend.domain.content.repository.InformationLikeRepository;
import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.repository.ImageRepository;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 内容应用服务实现。
 */
@Service
public class ContentApplicationServiceImpl implements ContentApplicationService {
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;
    private static final int MAX_LOCATION_LENGTH = 100;

    private final ContentRepository contentRepository;
    private final FavoriteRepository favoriteRepository;
    private final ImageRepository imageRepository;
    private final UserRepository userRepository;
    private final InformationLikeRepository informationLikeRepository;
    private final ViewCountService viewCountService;
    private final OrderRepository orderRepository;

    public ContentApplicationServiceImpl(
        ContentRepository contentRepository,
        FavoriteRepository favoriteRepository,
        ImageRepository imageRepository,
        UserRepository userRepository,
        InformationLikeRepository informationLikeRepository,
        ViewCountService viewCountService,
        OrderRepository orderRepository
    ) {
        this.contentRepository = Objects.requireNonNull(contentRepository, "contentRepository cannot be null");
        this.favoriteRepository = Objects.requireNonNull(favoriteRepository, "favoriteRepository cannot be null");
        this.imageRepository = Objects.requireNonNull(imageRepository, "imageRepository cannot be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.informationLikeRepository = Objects.requireNonNull(informationLikeRepository, "informationLikeRepository cannot be null");
        this.viewCountService = Objects.requireNonNull(viewCountService, "viewCountService cannot be null");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository cannot be null");
    }

    @Override
    public CreateDemandResponse publishDemand(Long currentUserId, CreateDemandRequest request) {
        User author = requireUser(currentUserId);
        ensureCanPublish(author);
        validateRequest(request);
        validateTitleAndDescription(request.getTitle(), request.getDescription());
        validateDemandFields(request);

        Campus campus = resolveCampus(request.getCampus(), author.getCampus());
        DemandContent demand = new DemandContent();
        demand.setAuthorId(author.getUserId());
        demand.setTitle(request.getTitle().trim());
        demand.setDescription(request.getDescription().trim());
        demand.setDemandTags(convertStringTagsToDemandTags(request.getTags()));
        demand.setLocation(request.getLocation().trim());
        demand.setReward(request.getReward());
        demand.setDeadline(request.getDeadline());
        demand.setIsNeedAgree(request.getIsNeedAgree());
        demand.setCampus(campus);
        demand.setStatus(ContentStatus.PUBLISHED);
        demand.setImageIds(validateImageIds(request.getImageIds()));

        contentRepository.saveDemand(demand);

        CreateDemandResponse response = new CreateDemandResponse();
        response.setContentId(demand.getContentId());
        response.setTitle(demand.getTitle());
        response.setAuthorId(demand.getAuthorId());
        response.setStatus(demand.getStatus().name());
        response.setCreatedDate(demand.getCreatedDate());
        response.setImages(toImageResponses(demand.getImageIds(), loadImageMap(demand.getImageIds())));
        return response;
    }

    @Override
    public CreateInformationResponse publishInformation(Long currentUserId, CreateInformationRequest request) {
        User author = requireUser(currentUserId);
        ensureCanPublish(author);
        validateRequest(request);
        validateTitleAndDescription(request.getTitle(), request.getDescription());

        InformationContent information = new InformationContent();
        information.setAuthorId(author.getUserId());
        information.setTitle(request.getTitle().trim());
        information.setDescription(request.getDescription().trim());
        information.setInformationTags(convertStringTagsToInformationTags(request.getTags()));
        information.setStatus(ContentStatus.PUBLISHED);
        information.setImageIds(validateImageIds(request.getImageIds()));

        contentRepository.saveInformation(information);

        CreateInformationResponse response = new CreateInformationResponse();
        response.setContentId(information.getContentId());
        response.setTitle(information.getTitle());
        response.setAuthorId(information.getAuthorId());
        response.setStatus(information.getStatus().name());
        response.setCreatedDate(information.getCreatedDate());
        response.setImages(toImageResponses(information.getImageIds(), loadImageMap(information.getImageIds())));
        return response;
    }

    @Override
    public DemandDetailResponse getDemandDetail(Long contentId, Long currentUserId) {
        DemandContent demand = contentRepository.findDemandById(contentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));
        ensureContentVisible(demand.getStatus());
        viewCountService.increment(demand.getContentId());
        Optional<User> author = userRepository.findById(demand.getAuthorId());

        DemandDetailResponse response = new DemandDetailResponse();
        response.setContentId(demand.getContentId());
        response.setTitle(demand.getTitle());
        response.setDescription(demand.getDescription());
        response.setAuthorId(demand.getAuthorId());
        response.setAuthorName(author.map(User::getNickname).orElse(null));
        response.setAuthorCampus(author.map(user -> user.getCampus().name()).orElse(null));
        response.setTags(convertDemandTagsToStrings(demand.getDemandTags()));
        response.setLocation(demand.getLocation());
        response.setReward(demand.getReward());
        response.setDeadline(demand.getDeadline());
        response.setCampus(demand.getCampus() == null ? null : demand.getCampus().name());
        response.setViewCount(demand.getViewCount());
        response.setFavoriteCount(demand.getFavoriteCount());
        response.setCommentCount(demand.getCommentCount());
        response.setImages(toImageResponses(demand.getImageIds(), loadImageMap(demand.getImageIds())));
        response.setNeedApproval(demand.getIsNeedAgree());
        response.setOrderId(orderRepository.findByDemandId(contentId).map(Order::getOrderId).orElse(null));
        response.setDemandStatus(demand.getDemandStatus().name());
        response.setContentStatus(demand.getStatus().name());
        response.setCreatedDate(demand.getCreatedDate());
        response.setUpdatedDate(demand.getUpdatedDate());
        // 设置收藏状态：如果currentUserId为null，则默认为false
        response.setFavorited(currentUserId != null && favoriteRepository.existsByUserIdAndContentId(currentUserId, contentId));
        return response;
    }

    @Override
    public InformationDetailResponse getInformationDetail(Long contentId, Long currentUserId) {
        InformationContent information = contentRepository.findInformationById(contentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));
        ensureContentVisible(information.getStatus());
        viewCountService.increment(information.getContentId());
        Optional<User> author = userRepository.findById(information.getAuthorId());

        InformationDetailResponse response = new InformationDetailResponse();
        response.setContentId(information.getContentId());
        response.setTitle(information.getTitle());
        response.setDescription(information.getDescription());
        response.setAuthorId(information.getAuthorId());
        response.setAuthorName(author.map(User::getNickname).orElse(null));
        response.setTags(convertInformationTagsToStrings(information.getInformationTags()));
        response.setViewCount(information.getViewCount());
        response.setFavoriteCount(information.getFavoriteCount());
        response.setLikeCount(information.getLikeCount());
        response.setCommentCount(information.getCommentCount());
        response.setImages(toImageResponses(information.getImageIds(), loadImageMap(information.getImageIds())));
        response.setStatus(information.getStatus().name());
        response.setCreatedDate(information.getCreatedDate());
        response.setUpdatedDate(information.getUpdatedDate());
        // 设置点赞和收藏状态：如果currentUserId为null，则默认为false
        response.setLiked(currentUserId != null && informationLikeRepository.existsByUserIdAndContentId(currentUserId, contentId));
        response.setFavorited(currentUserId != null && favoriteRepository.existsByUserIdAndContentId(currentUserId, contentId));
        return response;
    }

    @Override
    public DemandPageResponse listDemands(DemandListQuery query, Long currentUserId) {
        DemandListQuery safeQuery = query == null ? new DemandListQuery() : query;
        validateDemandQuery(safeQuery);
        List<DemandContent> demands = contentRepository.findDemands(safeQuery);
        long total = contentRepository.countDemands(safeQuery);

        List<Long> allImageIds = demands.stream()
            .flatMap(d -> d.getImageIds().stream()).distinct().toList();
        Map<Long, Image> imageMap = loadImageMap(allImageIds);

        List<DemandListItemResponse> items = new ArrayList<>();
        for (DemandContent demand : demands) {
            if (!isVisibleStatus(demand.getStatus())) {
                continue;
            }
            Long contentId = demand.getContentId();
            DemandListItemResponse item = new DemandListItemResponse();
            item.setContentId(contentId);
            item.setTitle(demand.getTitle());
            item.setDescription(demand.getDescription());
            item.setAuthorId(demand.getAuthorId());
            item.setAuthorName(resolveAuthorName(demand.getAuthorId()));
            item.setTags(convertDemandTagsToStrings(demand.getDemandTags()));
            item.setLocation(demand.getLocation());
            item.setReward(demand.getReward());
            item.setDeadline(demand.getDeadline());
            item.setCampus(demand.getCampus() == null ? null : demand.getCampus().name());
            item.setViewCount(demand.getViewCount());
            item.setFavoriteCount(demand.getFavoriteCount());
            item.setFavorited(currentUserId != null && favoriteRepository.existsByUserIdAndContentId(currentUserId, contentId));
            item.setImages(toImageResponses(demand.getImageIds(), imageMap));
            item.setDemandStatus(demand.getDemandStatus().name());
            item.setContentStatus(demand.getStatus().name());
            item.setCreatedDate(demand.getCreatedDate());
            items.add(item);
        }

        DemandPageResponse response = new DemandPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safeQuery.getPage());
        response.setPageSize(safeQuery.getPageSize());
        return response;
    }

    @Override
    public InformationPageResponse listInformation(InformationListQuery query, Long currentUserId) {
        InformationListQuery safeQuery = query == null ? new InformationListQuery() : query;
        List<InformationContent> informationList = contentRepository.findInformation(safeQuery);
        long total = contentRepository.countInformation(safeQuery);

        List<Long> allImageIds = informationList.stream()
            .flatMap(i -> i.getImageIds().stream()).distinct().toList();
        Map<Long, Image> imageMap = loadImageMap(allImageIds);

        List<InformationListItemResponse> items = new ArrayList<>();
        for (InformationContent information : informationList) {
            if (!isVisibleStatus(information.getStatus())) {
                continue;
            }
            Long contentId = information.getContentId();
            InformationListItemResponse item = new InformationListItemResponse();
            item.setContentId(contentId);
            item.setTitle(information.getTitle());
            item.setDescription(information.getDescription());
            item.setAuthorId(information.getAuthorId());
            item.setAuthorName(resolveAuthorName(information.getAuthorId()));
            item.setTags(convertInformationTagsToStrings(information.getInformationTags()));
            item.setViewCount(information.getViewCount());
            item.setFavoriteCount(information.getFavoriteCount());
            item.setLikeCount(information.getLikeCount());
            item.setCommentCount(information.getCommentCount());
            item.setLiked(currentUserId != null && informationLikeRepository.existsByUserIdAndContentId(currentUserId, contentId));
            item.setFavorited(currentUserId != null && favoriteRepository.existsByUserIdAndContentId(currentUserId, contentId));
            item.setImages(toImageResponses(information.getImageIds(), imageMap));
            item.setStatus(information.getStatus().name());
            item.setCreatedDate(information.getCreatedDate());
            items.add(item);
        }

        InformationPageResponse response = new InformationPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safeQuery.getPage());
        response.setPageSize(safeQuery.getPageSize());
        return response;
    }

    @Override
    public DemandPageResponse listUserDemands(Long userId, DemandListQuery query, Long currentUserId) {
        DemandListQuery safeQuery = query == null ? new DemandListQuery() : query;
        List<DemandContent> demands = contentRepository.findDemandsByUserId(userId, safeQuery);
        long total = contentRepository.countDemandsByUserId(userId, safeQuery);

        List<Long> allImageIds = demands.stream()
            .flatMap(d -> d.getImageIds().stream()).distinct().toList();
        Map<Long, Image> imageMap = loadImageMap(allImageIds);

        List<DemandListItemResponse> items = new ArrayList<>();
        for (DemandContent demand : demands) {
            if (!isVisibleStatus(demand.getStatus())) {
                continue;
            }
            Long contentId = demand.getContentId();
            DemandListItemResponse item = new DemandListItemResponse();
            item.setContentId(contentId);
            item.setTitle(demand.getTitle());
            item.setDescription(demand.getDescription());
            item.setAuthorId(demand.getAuthorId());
            item.setAuthorName(resolveAuthorName(demand.getAuthorId()));
            item.setTags(convertDemandTagsToStrings(demand.getDemandTags()));
            item.setLocation(demand.getLocation());
            item.setReward(demand.getReward());
            item.setDeadline(demand.getDeadline());
            item.setCampus(demand.getCampus() == null ? null : demand.getCampus().name());
            item.setViewCount(demand.getViewCount());
            item.setFavoriteCount(demand.getFavoriteCount());
            item.setFavorited(currentUserId != null && favoriteRepository.existsByUserIdAndContentId(currentUserId, contentId));
            item.setImages(toImageResponses(demand.getImageIds(), imageMap));
            item.setDemandStatus(demand.getDemandStatus().name());
            item.setContentStatus(demand.getStatus().name());
            item.setCreatedDate(demand.getCreatedDate());
            items.add(item);
        }

        DemandPageResponse response = new DemandPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safeQuery.getPage());
        response.setPageSize(safeQuery.getPageSize());
        return response;
    }

    @Override
    public InformationPageResponse listUserInformation(Long userId, InformationListQuery query, Long currentUserId) {
        InformationListQuery safeQuery = query == null ? new InformationListQuery() : query;
        List<InformationContent> informationList = contentRepository.findInformationByUserId(userId, safeQuery);
        long total = contentRepository.countInformationByUserId(userId, safeQuery);

        List<Long> allImageIds = informationList.stream()
            .flatMap(i -> i.getImageIds().stream()).distinct().toList();
        Map<Long, Image> imageMap = loadImageMap(allImageIds);

        List<InformationListItemResponse> items = new ArrayList<>();
        for (InformationContent information : informationList) {
            if (!isVisibleStatus(information.getStatus())) {
                continue;
            }
            Long contentId = information.getContentId();
            InformationListItemResponse item = new InformationListItemResponse();
            item.setContentId(contentId);
            item.setTitle(information.getTitle());
            item.setDescription(information.getDescription());
            item.setAuthorId(information.getAuthorId());
            item.setAuthorName(resolveAuthorName(information.getAuthorId()));
            item.setTags(convertInformationTagsToStrings(information.getInformationTags()));
            item.setViewCount(information.getViewCount());
            item.setFavoriteCount(information.getFavoriteCount());
            item.setLikeCount(information.getLikeCount());
            item.setCommentCount(information.getCommentCount());
            item.setLiked(currentUserId != null && informationLikeRepository.existsByUserIdAndContentId(currentUserId, contentId));
            item.setFavorited(currentUserId != null && favoriteRepository.existsByUserIdAndContentId(currentUserId, contentId));
            item.setImages(toImageResponses(information.getImageIds(), imageMap));
            item.setStatus(information.getStatus().name());
            item.setCreatedDate(information.getCreatedDate());
            items.add(item);
        }

        InformationPageResponse response = new InformationPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safeQuery.getPage());
        response.setPageSize(safeQuery.getPageSize());
        return response;
    }

    @Override
    @Transactional
    public FavoriteResponse addFavorite(Long currentUserId, Long contentId) {
        User user = requireUser(currentUserId);
        ContentType type = resolveContentType(contentId);
        if (favoriteRepository.existsByUserIdAndContentId(user.getUserId(), contentId)) {
            Favorite existing = favoriteRepository.findByUserIdAndContentId(user.getUserId(), contentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR, "favorite already exists"));
            return toFavoriteResponse(existing);
        }

        Favorite favorite = Favorite.create(user.getUserId(), contentId, type);
        favoriteRepository.save(favorite);
        contentRepository.incrementFavoriteCount(contentId);
        return toFavoriteResponse(favorite);
    }

    @Override
    @Transactional
    public void removeFavorite(Long currentUserId, Long contentId) {
        User user = requireUser(currentUserId);
        Optional<Favorite> existing = favoriteRepository.findByUserIdAndContentId(user.getUserId(), contentId);
        if (existing.isEmpty()) {
            return;
        }
        favoriteRepository.deleteByUserIdAndContentId(user.getUserId(), contentId);
        contentRepository.decrementFavoriteCount(contentId);
    }

    @Override
    public FavoritePageResponse listFavorites(Long currentUserId, FavoriteListQuery query) {
        User user = requireUser(currentUserId);
        FavoriteListQuery safeQuery = query == null ? new FavoriteListQuery() : query;
        validateFavoriteQuery(safeQuery);
        List<Favorite> favorites = favoriteRepository.findByUserId(user.getUserId(), safeQuery);
        long total = favoriteRepository.countByUserId(user.getUserId(), safeQuery.getContentType());

        List<FavoriteListItemResponse> items = new ArrayList<>();
        for (Favorite favorite : favorites) {
            ContentType type = favorite.getContentType();
            if (type == ContentType.DEMAND) {
                contentRepository.findDemandById(favorite.getContentId())
                    .ifPresent(demand -> items.add(toFavoriteItem(demand, favorite)));
            } else if (type == ContentType.INFORMATION) {
                contentRepository.findInformationById(favorite.getContentId())
                    .ifPresent(info -> items.add(toFavoriteItem(info, favorite)));
            }
        }

        FavoritePageResponse response = new FavoritePageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safeQuery.getPage());
        response.setPageSize(safeQuery.getPageSize());
        return response;
    }

    @Override
    public FavoritePageResponse listUserFavorites(Long userId, FavoriteListQuery query) {
        // 验证用户是否存在
        requireUser(userId);
        FavoriteListQuery safeQuery = query == null ? new FavoriteListQuery() : query;
        validateFavoriteQuery(safeQuery);
        List<Favorite> favorites = favoriteRepository.findByUserId(userId, safeQuery);
        long total = favoriteRepository.countByUserId(userId, safeQuery.getContentType());

        List<FavoriteListItemResponse> items = new ArrayList<>();
        for (Favorite favorite : favorites) {
            ContentType type = favorite.getContentType();
            if (type == ContentType.DEMAND) {
                contentRepository.findDemandById(favorite.getContentId())
                    .ifPresent(demand -> items.add(toFavoriteItem(demand, favorite)));
            } else if (type == ContentType.INFORMATION) {
                contentRepository.findInformationById(favorite.getContentId())
                    .ifPresent(info -> items.add(toFavoriteItem(info, favorite)));
            }
        }

        FavoritePageResponse response = new FavoritePageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safeQuery.getPage());
        response.setPageSize(safeQuery.getPageSize());
        return response;
    }

    private FavoriteListItemResponse toFavoriteItem(DemandContent demand, Favorite favorite) {
        FavoriteListItemResponse response = new FavoriteListItemResponse();
        response.setFavoriteId(favorite.getFavoriteId());
        response.setContentId(demand.getContentId());
        response.setContentType(demand.getContentType().name());
        response.setTitle(demand.getTitle());
        response.setDescription(truncateDescription(demand.getDescription()));
        response.setAuthorId(demand.getAuthorId());
        response.setAuthorName(resolveAuthorName(demand.getAuthorId()));
        response.setViewCount(demand.getViewCount());
        response.setFavoriteCount(demand.getFavoriteCount());
        response.setStatus(demand.getStatus().name());
        response.setTags(convertDemandTagsToStrings(demand.getDemandTags()));
        response.setReward(demand.getReward());
        response.setDeadline(demand.getDeadline());
        response.setCampus(demand.getCampus() == null ? null : demand.getCampus().name());
        response.setLocation(demand.getLocation());
        response.setContentCreatedDate(demand.getCreatedDate());
        response.setFavoriteCreatedDate(favorite.getCreatedDate());
        return response;
    }

    private FavoriteListItemResponse toFavoriteItem(InformationContent information, Favorite favorite) {
        FavoriteListItemResponse response = new FavoriteListItemResponse();
        response.setFavoriteId(favorite.getFavoriteId());
        response.setContentId(information.getContentId());
        response.setContentType(information.getContentType().name());
        response.setTitle(information.getTitle());
        response.setDescription(truncateDescription(information.getDescription()));
        response.setAuthorId(information.getAuthorId());
        response.setAuthorName(resolveAuthorName(information.getAuthorId()));
        response.setViewCount(information.getViewCount());
        response.setFavoriteCount(information.getFavoriteCount());
        response.setStatus(information.getStatus().name());
        response.setTags(convertInformationTagsToStrings(information.getInformationTags()));
        response.setLikeCount(information.getLikeCount());
        response.setCommentCount(information.getCommentCount());
        response.setContentCreatedDate(information.getCreatedDate());
        response.setFavoriteCreatedDate(favorite.getCreatedDate());
        return response;
    }

    private FavoriteResponse toFavoriteResponse(Favorite favorite) {
        FavoriteResponse response = new FavoriteResponse();
        response.setFavoriteId(favorite.getFavoriteId());
        response.setContentId(favorite.getContentId());
        response.setContentType(favorite.getContentType().name());
        response.setCreatedDate(favorite.getCreatedDate());
        return response;
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "currentUserId cannot be null");
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void ensureCanPublish(User user) {
        if (!user.canPublishContent()) {
            throw new BusinessException(ErrorCode.USER_ACCESS_DENIED);
        }
    }

    private void validateRequest(Object request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request cannot be null");
        }
    }

    private void validateTitleAndDescription(String title, String description) {
        if (title == null || title.isBlank()) {
            throw new BusinessException(ErrorCode.CONTENT_TITLE_BLANK);
        }
        if (title.trim().length() > MAX_TITLE_LENGTH) {
            throw new BusinessException(ErrorCode.CONTENT_TITLE_TOO_LONG);
        }
        if (description == null || description.isBlank()) {
            throw new BusinessException(ErrorCode.CONTENT_DESCRIPTION_BLANK);
        }
        if (description.trim().length() > MAX_DESCRIPTION_LENGTH) {
            throw new BusinessException(ErrorCode.CONTENT_DESCRIPTION_TOO_LONG);
        }
    }

    private void validateDemandFields(CreateDemandRequest request) {
        if (request.getLocation() == null || request.getLocation().isBlank()) {
            throw new BusinessException(ErrorCode.DEMAND_LOCATION_BLANK);
        }
        if (request.getLocation().trim().length() > MAX_LOCATION_LENGTH) {
            throw new BusinessException(ErrorCode.DEMAND_LOCATION_TOO_LONG);
        }
        BigDecimal reward = request.getReward();
        if (reward == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "reward cannot be null");
        }
        if (reward.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.DEMAND_REWARD_NEGATIVE);
        }
        LocalDateTime deadline = request.getDeadline();
        if (deadline == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "deadline cannot be null");
        }
        if (deadline.isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.DEMAND_DEADLINE_PAST);
        }
    }

    private Campus resolveCampus(String campus, Campus fallback) {
        if (campus == null || campus.isBlank()) {
            return fallback;
        }
        try {
            return Campus.valueOf(campus.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "invalid campus");
        }
    }

    private ContentType parseContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "contentType cannot be blank");
        }
        try {
            return ContentType.valueOf(contentType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "invalid contentType");
        }
    }

    private ContentType resolveContentType(Long contentId) {
        return contentRepository.findContentTypeById(contentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));
    }

    private void validateFavoriteQuery(FavoriteListQuery query) {
        if (query.getContentType() == null || query.getContentType().isBlank()) {
            return;
        }
        parseContentType(query.getContentType());
    }

    private void validateDemandQuery(DemandListQuery query) {
        if (query.getCampus() == null || query.getCampus().isBlank()) {
            return;
        }
        resolveCampus(query.getCampus(), null);
    }

    private List<Long> validateImageIds(List<Long> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) {
            return List.of();
        }
        List<Long> deduped = imageIds.stream().filter(Objects::nonNull).distinct().toList();
        List<Image> found = imageRepository.findAllByIds(deduped);
        if (found.size() != deduped.size()) {
            throw new BusinessException(ErrorCode.IMAGE_NOT_FOUND);
        }
        // 保持原始顺序
        return imageIds.stream().filter(Objects::nonNull).toList();
    }

    private List<ImageItemResponse> toImageResponses(List<Long> imageIds, Map<Long, Image> imageMap) {
        if (imageIds == null || imageIds.isEmpty()) {
            return List.of();
        }
        List<ImageItemResponse> items = new ArrayList<>();
        for (Long imageId : imageIds) {
            Image image = imageMap.get(imageId);
            if (image == null) continue;
            ImageItemResponse item = new ImageItemResponse();
            item.setImageId(image.getImageId());
            item.setUrl(image.getUrl());
            item.setName(image.getName());
            item.setSize(image.getSize());
            item.setMimeType(image.getMimeType());
            item.setDescription(image.getDescription());
            item.setUploadedDate(image.getUploadedDate());
            items.add(item);
        }
        return items;
    }

    private Map<Long, Image> loadImageMap(List<Long> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) return Map.of();
        return imageRepository.findAllByIds(imageIds).stream()
            .collect(java.util.stream.Collectors.toMap(Image::getImageId, img -> img));
    }

    private void ensureContentVisible(ContentStatus status) {
        if (status == ContentStatus.DELETED) {
            throw new BusinessException(ErrorCode.CONTENT_DELETED);
        }
    }

    private boolean isVisibleStatus(ContentStatus status) {
        return status != ContentStatus.DELETED;
    }

    private String resolveAuthorName(Long authorId) {
        if (authorId == null) {
            return null;
        }
        return userRepository.findById(authorId).map(User::getNickname).orElse(null);
    }

    private String truncateDescription(String description) {
        if (description == null) {
            return null;
        }
        if (description.length() <= 100) {
            return description;
        }
        return description.substring(0, 100);
    }

    @Override
    public void deleteDemand(Long currentUserId, Long contentId) {
        User user = requireUser(currentUserId);
        DemandContent demand = contentRepository.findDemandById(contentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));
        ensureContentVisible(demand.getStatus());
        if (!demand.getAuthorId().equals(user.getUserId())) {
            throw new BusinessException(ErrorCode.CONTENT_ACCESS_DENIED);
        }
        if (demand.getDemandStatus() == DemandStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.DEMAND_ALREADY_ASSIGNED);
        }
        demand.setStatus(ContentStatus.DELETED);
        contentRepository.saveDemand(demand);
    }

    @Override
    public void deleteInformation(Long currentUserId, Long contentId) {
        User user = requireUser(currentUserId);
        InformationContent information = contentRepository.findInformationById(contentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));
        ensureContentVisible(information.getStatus());
        if (!information.getAuthorId().equals(user.getUserId())) {
            throw new BusinessException(ErrorCode.CONTENT_ACCESS_DENIED);
        }
        information.setStatus(ContentStatus.DELETED);
        contentRepository.saveInformation(information);
    }

    @Override
    @Transactional
    public LikeResponse likeInformation(Long currentUserId, Long contentId) {
        User user = requireUser(currentUserId);
        InformationContent information = contentRepository.findInformationById(contentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));
        if (!informationLikeRepository.existsByUserIdAndContentId(user.getUserId(), contentId)) {
            informationLikeRepository.save(user.getUserId(), contentId);
            contentRepository.incrementLikeCount(contentId);
            information.incrementLikeCount(); // 内存同步，仅用于响应体
        }
        return buildLikeResponse(information);
    }

    @Override
    @Transactional
    public LikeResponse unlikeInformation(Long currentUserId, Long contentId) {
        User user = requireUser(currentUserId);
        InformationContent information = contentRepository.findInformationById(contentId)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONTENT_NOT_FOUND));
        if (informationLikeRepository.existsByUserIdAndContentId(user.getUserId(), contentId)) {
            informationLikeRepository.deleteByUserIdAndContentId(user.getUserId(), contentId);
            contentRepository.decrementLikeCount(contentId);
            information.decrementLikeCount(); // 内存同步，仅用于响应体
        }
        return buildLikeResponse(information);
    }

    private LikeResponse buildLikeResponse(InformationContent information) {
        LikeResponse response = new LikeResponse();
        response.setContentId(information.getContentId());
        response.setLikeCount(information.getLikeCount());
        return response;
    }

    /**
     * 将字符串标签列表转换为 DemandTag 枚举列表
     */
    private List<DemandTag> convertStringTagsToDemandTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return new ArrayList<>();
        }
        List<DemandTag> demandTags = new ArrayList<>();
        for (String tagName : tags) {
            try {
                demandTags.add(DemandTag.valueOf(tagName.trim().toUpperCase(Locale.ENGLISH)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return demandTags;
    }

    /**
     * 将字符串标签列表转换为 InformationTag 枚举列表
     */
    private List<InformationTag> convertStringTagsToInformationTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return new ArrayList<>();
        }
        List<InformationTag> informationTags = new ArrayList<>();
        for (String tagName : tags) {
            try {
                informationTags.add(InformationTag.valueOf(tagName.trim().toUpperCase(Locale.ENGLISH)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return informationTags;
    }

    /**
     * 将 DemandTag 枚举列表转换为字符串列表
     */
    private List<String> convertDemandTagsToStrings(List<DemandTag> demandTags) {
        if (demandTags == null || demandTags.isEmpty()) {
            return new ArrayList<>();
        }
        return demandTags.stream()
            .map(DemandTag::getDisplayName)
            .toList();
    }

    /**
     * 将 InformationTag 枚举列表转换为字符串列表
     */
    private List<String> convertInformationTagsToStrings(List<InformationTag> informationTags) {
        if (informationTags == null || informationTags.isEmpty()) {
            return new ArrayList<>();
        }
        return informationTags.stream()
            .map(InformationTag::getDisplayName)
            .toList();
    }
}
