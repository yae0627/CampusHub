package com.campushub.campusbackend.infrastructure.persistence.content.persistence;

import com.campushub.campusbackend.application.content.dto.request.DemandListQuery;
import com.campushub.campusbackend.application.content.dto.request.InformationListQuery;
import com.campushub.campusbackend.domain.content.enums.ContentStatus;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import com.campushub.campusbackend.domain.content.enums.DemandTag;
import com.campushub.campusbackend.domain.content.enums.InformationTag;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.model.InformationContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.infrastructure.persistence.content.jpa.ContentImageJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.content.jpa.ContentJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.content.jpa.SpringDataContentImageJpaRepository;
import com.campushub.campusbackend.infrastructure.persistence.content.jpa.SpringDataContentJpaRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的内容仓储实现。
 */
@Repository
@Primary
public class MysqlContentRepository implements ContentRepository {
    private final SpringDataContentJpaRepository contentJpaRepository;
    private final SpringDataContentImageJpaRepository contentImageRepository;

    public MysqlContentRepository(
        SpringDataContentJpaRepository contentJpaRepository,
        SpringDataContentImageJpaRepository contentImageRepository
    ) {
        this.contentJpaRepository = contentJpaRepository;
        this.contentImageRepository = contentImageRepository;
    }

    @Override
    public Optional<DemandContent> findDemandById(Long contentId) {
        Optional<DemandContent> result = contentJpaRepository.findById(contentId)
            .filter(entity -> entity.getContentType() == ContentType.DEMAND)
            .map(this::toDemand);
        result.ifPresent(d -> d.setImageIds(loadImageIds(d.getContentId())));
        return result;
    }

    @Override
    public Optional<InformationContent> findInformationById(Long contentId) {
        Optional<InformationContent> result = contentJpaRepository.findById(contentId)
            .filter(entity -> entity.getContentType() == ContentType.INFORMATION)
            .map(this::toInformation);
        result.ifPresent(i -> i.setImageIds(loadImageIds(i.getContentId())));
        return result;
    }

    @Override
    public Optional<ContentType> findContentTypeById(Long contentId) {
        return contentJpaRepository.findContentTypeById(contentId);
    }

    @Override
    public List<DemandContent> findDemands(DemandListQuery query) {
        Specification<ContentJpaEntity> spec = buildDemandSpecification(query);
        Pageable pageable = buildDemandPageable(query);
        List<DemandContent> demands = contentJpaRepository.findAll(spec, pageable).stream()
            .map(this::toDemand)
            .toList();
        List<Long> contentIds = demands.stream().map(DemandContent::getContentId).toList();
        Map<Long, List<Long>> imageMap = batchLoadImageIds(contentIds);
        demands.forEach(d -> d.setImageIds(imageMap.getOrDefault(d.getContentId(), List.of())));
        return demands;
    }

    @Override
    public List<InformationContent> findInformation(InformationListQuery query) {
        Specification<ContentJpaEntity> spec = buildInformationSpecification(query);
        Pageable pageable = buildInformationPageable(query);
        List<InformationContent> infoList = contentJpaRepository.findAll(spec, pageable).stream()
            .map(this::toInformation)
            .toList();
        List<Long> contentIds = infoList.stream().map(InformationContent::getContentId).toList();
        Map<Long, List<Long>> imageMap = batchLoadImageIds(contentIds);
        infoList.forEach(i -> i.setImageIds(imageMap.getOrDefault(i.getContentId(), List.of())));
        return infoList;
    }

    @Override
    public long countDemands(DemandListQuery query) {
        Specification<ContentJpaEntity> spec = buildDemandSpecification(query);
        return contentJpaRepository.count(spec);
    }

    @Override
    public long countInformation(InformationListQuery query) {
        Specification<ContentJpaEntity> spec = buildInformationSpecification(query);
        return contentJpaRepository.count(spec);
    }

    @Override
    public List<DemandContent> findDemandsByUserId(Long userId, DemandListQuery query) {
        Specification<ContentJpaEntity> spec = buildDemandByUserSpecification(userId, query);
        Pageable pageable = buildDemandPageable(query);
        List<DemandContent> demands = contentJpaRepository.findAll(spec, pageable).stream()
            .map(this::toDemand)
            .toList();
        List<Long> contentIds = demands.stream().map(DemandContent::getContentId).toList();
        Map<Long, List<Long>> imageMap = batchLoadImageIds(contentIds);
        demands.forEach(d -> d.setImageIds(imageMap.getOrDefault(d.getContentId(), List.of())));
        return demands;
    }

    @Override
    public List<InformationContent> findInformationByUserId(Long userId, InformationListQuery query) {
        Specification<ContentJpaEntity> spec = buildInformationByUserSpecification(userId, query);
        Pageable pageable = buildInformationPageable(query);
        List<InformationContent> infoList = contentJpaRepository.findAll(spec, pageable).stream()
            .map(this::toInformation)
            .toList();
        List<Long> contentIds = infoList.stream().map(InformationContent::getContentId).toList();
        Map<Long, List<Long>> imageMap = batchLoadImageIds(contentIds);
        infoList.forEach(i -> i.setImageIds(imageMap.getOrDefault(i.getContentId(), List.of())));
        return infoList;
    }

    @Override
    public long countDemandsByUserId(Long userId, DemandListQuery query) {
        Specification<ContentJpaEntity> spec = buildDemandByUserSpecification(userId, query);
        return contentJpaRepository.count(spec);
    }

    @Override
    public long countInformationByUserId(Long userId, InformationListQuery query) {
        Specification<ContentJpaEntity> spec = buildInformationByUserSpecification(userId, query);
        return contentJpaRepository.count(spec);
    }

    @Override
    public void saveDemand(DemandContent demand) {
        ContentJpaEntity saved = contentJpaRepository.save(toEntity(demand));
        demand.setContentId(saved.getContentId());
        saveImages(saved.getContentId(), demand.getImageIds());
    }

    @Override
    public void saveInformation(InformationContent information) {
        ContentJpaEntity saved = contentJpaRepository.save(toEntity(information));
        information.setContentId(saved.getContentId());
        saveImages(saved.getContentId(), information.getImageIds());
    }

    @Override
    public void deleteById(Long contentId) {
        contentImageRepository.deleteByContentId(contentId);
        contentJpaRepository.deleteById(contentId);
    }

    @Override
    public boolean existsById(Long contentId) {
        return contentJpaRepository.existsById(contentId);
    }

    /**
     * 将内容 JPA 实体转换为需求领域模型。
     *
     * @param entity 内容 JPA 实体
     * @return 需求领域模型
     */
    private DemandContent toDemand(ContentJpaEntity entity) {
        DemandContent demand = new DemandContent();
        demand.setContentId(entity.getContentId());
        demand.setAuthorId(entity.getAuthorId());
        demand.setTitle(entity.getTitle());
        demand.setDescription(entity.getDescription());
        demand.setDemandTags(convertStringTagsToDemandTags(entity.getTags()));
        demand.setCampus(entity.getCampus());
        if (entity.getLocation() != null) {
            demand.setLocation(entity.getLocation());
        }
        if (entity.getReward() != null) {
            demand.setReward(entity.getReward());
        }
        demand.setDeadline(entity.getDeadline());
        demand.setIsNeedAgree(entity.getIsNeedAgree());
        demand.setDemandStatus(entity.getDemandStatus());
        demand.setViewCount(entity.getViewCount());
        demand.setFavoriteCount(entity.getFavoriteCount());
        demand.setCommentCount(entity.getCommentCount());
        demand.setStatus(entity.getStatus());
        demand.setCreatedDate(entity.getCreatedDate());
        demand.setUpdatedDate(entity.getUpdatedDate());
        demand.setVersion(entity.getVersion());
        return demand;
    }

    /**
     * 将内容 JPA 实体转换为资讯领域模型。
     *
     * @param entity 内容 JPA 实体
     * @return 资讯领域模型
     */
    private InformationContent toInformation(ContentJpaEntity entity) {
        InformationContent information = new InformationContent();
        information.setContentId(entity.getContentId());
        information.setAuthorId(entity.getAuthorId());
        information.setTitle(entity.getTitle());
        information.setDescription(entity.getDescription());
        information.setInformationTags(convertStringTagsToInformationTags(entity.getTags()));
        information.setLikeCount(entity.getLikeCount());
        information.setCommentCount(entity.getCommentCount());
        information.setViewCount(entity.getViewCount());
        information.setFavoriteCount(entity.getFavoriteCount());
        information.setStatus(entity.getStatus());
        information.setCreatedDate(entity.getCreatedDate());
        information.setUpdatedDate(entity.getUpdatedDate());
        return information;
    }

    /**
     * 将需求领域模型转换为 JPA 实体。
     *
     * @param demand 需求领域模型
     * @return 内容 JPA 实体
     */
    private ContentJpaEntity toEntity(DemandContent demand) {
        ContentJpaEntity entity = new ContentJpaEntity();
        entity.setContentId(demand.getContentId());
        entity.setContentType(ContentType.DEMAND);
        entity.setAuthorId(demand.getAuthorId());
        entity.setTitle(demand.getTitle());
        entity.setDescription(demand.getDescription());
        entity.setTags(convertDemandTagsToStrings(demand.getDemandTags()));
        entity.setCampus(demand.getCampus());
        entity.setLocation(demand.getLocation());
        entity.setReward(demand.getReward());
        entity.setDeadline(demand.getDeadline());
        entity.setIsNeedAgree(demand.getIsNeedAgree());
        entity.setDemandStatus(demand.getDemandStatus());
        entity.setLikeCount(0L);
        entity.setCommentCount(demand.getCommentCount());
        entity.setViewCount(demand.getViewCount());
        entity.setFavoriteCount(demand.getFavoriteCount());
        entity.setStatus(demand.getStatus());
        entity.setCreatedDate(defaultDate(demand.getCreatedDate()));
        entity.setUpdatedDate(defaultDate(demand.getUpdatedDate()));
        entity.setVersion(demand.getVersion());
        return entity;
    }

    /**
     * 将资讯领域模型转换为 JPA 实体。
     *
     * @param information 资讯领域模型
     * @return 内容 JPA 实体
     */
    private ContentJpaEntity toEntity(InformationContent information) {
        ContentJpaEntity entity = new ContentJpaEntity();
        entity.setContentId(information.getContentId());
        entity.setContentType(ContentType.INFORMATION);
        entity.setAuthorId(information.getAuthorId());
        entity.setTitle(information.getTitle());
        entity.setDescription(information.getDescription());
        entity.setTags(convertInformationTagsToStrings(information.getInformationTags()));
        entity.setCampus(null);
        entity.setLocation(null);
        entity.setReward(null);
        entity.setDeadline(null);
        entity.setIsNeedAgree(Boolean.TRUE);
        entity.setDemandStatus(null);
        entity.setLikeCount(information.getLikeCount());
        entity.setCommentCount(information.getCommentCount());
        entity.setViewCount(information.getViewCount());
        entity.setFavoriteCount(information.getFavoriteCount());
        entity.setStatus(information.getStatus());
        entity.setCreatedDate(defaultDate(information.getCreatedDate()));
        entity.setUpdatedDate(defaultDate(information.getUpdatedDate()));
        return entity;
    }

    /**
     * 根据内容 ID 加载关联的图片 ID 列表，按显示顺序排序。
     *
     * @param contentId 内容 ID
     * @return 图片 ID 列表
     */
    private List<Long> loadImageIds(Long contentId) {
        if (contentId == null) {
            return List.of();
        }
        return contentImageRepository.findByContentIdOrderByDisplayOrderAsc(contentId).stream()
            .map(ContentImageJpaEntity::getImageId)
            .toList();
    }

    private Map<Long, List<Long>> batchLoadImageIds(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return Map.of();
        }
        return contentImageRepository.findByContentIdInOrderByDisplayOrderAsc(contentIds).stream()
            .collect(Collectors.groupingBy(
                ContentImageJpaEntity::getContentId,
                LinkedHashMap::new,
                Collectors.mapping(ContentImageJpaEntity::getImageId, Collectors.toList())
            ));
    }

    /**
     * 保存内容与图片的关联关系，先删除旧关联再批量写入新关联。
     *
     * @param contentId 内容 ID
     * @param imageIds  图片 ID 列表
     */
    private void saveImages(Long contentId, List<Long> imageIds) {
        if (contentId == null) {
            return;
        }
        contentImageRepository.deleteByContentId(contentId);
        if (imageIds == null || imageIds.isEmpty()) {
            return;
        }
        List<ContentImageJpaEntity> entities = new ArrayList<>();
        int order = 0;
        for (Long imageId : imageIds) {
            if (imageId == null) {
                continue;
            }
            ContentImageJpaEntity entity = new ContentImageJpaEntity();
            entity.setContentId(contentId);
            entity.setImageId(imageId);
            entity.setDisplayOrder(order++);
            entity.setCreatedDate(LocalDateTime.now());
            entities.add(entity);
        }
        contentImageRepository.saveAll(entities);
    }

    /**
     * 构建需求内容列表查询的 JPA 动态条件规格。
     * 按内容类型过滤为需求，排除已删除状态，并支持按校区和标签筛选。
     *
     * @param query 需求列表查询参数
     * @return JPA 规格对象
     */
    private Specification<ContentJpaEntity> buildDemandSpecification(DemandListQuery query) {
        return (root, criteriaQuery, builder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("contentType"), ContentType.DEMAND));
            predicates.add(builder.notEqual(root.get("status"), ContentStatus.DELETED));
            if (query != null && query.getCampus() != null && !query.getCampus().isBlank()) {
                Campus campus = Campus.valueOf(query.getCampus().trim().toUpperCase(Locale.ROOT));
                predicates.add(builder.equal(root.get("campus"), campus));
            }
            if (query != null && query.getTag() != null && !query.getTag().isBlank()) {
                String likeValue = "%\"" + query.getTag().trim() + "\"%";
                predicates.add(builder.like(root.get("tags").as(String.class), likeValue));
            }
            if (query != null && query.getDemandStatus() != null && !query.getDemandStatus().isBlank()) {
                DemandStatus status = DemandStatus.valueOf(query.getDemandStatus().trim().toUpperCase(Locale.ROOT));
                predicates.add(builder.equal(root.get("demandStatus"), status));
            }
            return builder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /**
     * 构建资讯内容列表查询的 JPA 动态条件规格。
     * 按内容类型过滤为资讯，排除已删除状态，并支持按标签筛选。
     *
     * @param query 资讯列表查询参数
     * @return JPA 规格对象
     */
    private Specification<ContentJpaEntity> buildInformationSpecification(InformationListQuery query) {
        return (root, criteriaQuery, builder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("contentType"), ContentType.INFORMATION));
            predicates.add(builder.notEqual(root.get("status"), ContentStatus.DELETED));
            if (query != null && query.getTag() != null && !query.getTag().isBlank()) {
                String likeValue = "%\"" + query.getTag().trim() + "\"%";
                predicates.add(builder.like(root.get("tags").as(String.class), likeValue));
            }
            return builder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /**
     * 构建指定用户的需求内容列表查询的 JPA 动态条件规格。
     * 按用户ID、内容类型、排除已删除状态，并支持按校区和标签筛选。
     *
     * @param userId 用户ID
     * @param query 需求列表查询参数
     * @return JPA 规格对象
     */
    private Specification<ContentJpaEntity> buildDemandByUserSpecification(Long userId, DemandListQuery query) {
        return (root, criteriaQuery, builder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("authorId"), userId));
            predicates.add(builder.equal(root.get("contentType"), ContentType.DEMAND));
            predicates.add(builder.notEqual(root.get("status"), ContentStatus.DELETED));
            if (query != null && query.getCampus() != null && !query.getCampus().isBlank()) {
                Campus campus = Campus.valueOf(query.getCampus().trim().toUpperCase(Locale.ROOT));
                predicates.add(builder.equal(root.get("campus"), campus));
            }
            if (query != null && query.getTag() != null && !query.getTag().isBlank()) {
                String likeValue = "%\"" + query.getTag().trim() + "\"%";
                predicates.add(builder.like(root.get("tags").as(String.class), likeValue));
            }
            if (query != null && query.getDemandStatus() != null && !query.getDemandStatus().isBlank()) {
                DemandStatus status = DemandStatus.valueOf(query.getDemandStatus().trim().toUpperCase(Locale.ROOT));
                predicates.add(builder.equal(root.get("demandStatus"), status));
            }
            return builder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /**
     * 构建指定用户的资讯内容列表查询的 JPA 动态条件规格。
     * 按用户ID、内容类型、排除已删除状态，并支持按标签筛选。
     *
     * @param userId 用户ID
     * @param query 资讯列表查询参数
     * @return JPA 规格对象
     */
    private Specification<ContentJpaEntity> buildInformationByUserSpecification(Long userId, InformationListQuery query) {
        return (root, criteriaQuery, builder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("authorId"), userId));
            predicates.add(builder.equal(root.get("contentType"), ContentType.INFORMATION));
            predicates.add(builder.notEqual(root.get("status"), ContentStatus.DELETED));
            if (query != null && query.getTag() != null && !query.getTag().isBlank()) {
                String likeValue = "%\"" + query.getTag().trim() + "\"%";
                predicates.add(builder.like(root.get("tags").as(String.class), likeValue));
            }
            return builder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /**
     * 构建需求内容的分页请求对象。
     *
     * @param query 需求列表查询参数
     * @return 分页请求对象
     */
    private Pageable buildDemandPageable(DemandListQuery query) {
        int page = query == null || query.getPage() <= 0 ? 0 : query.getPage() - 1;
        int pageSize = query == null || query.getPageSize() <= 0 ? 10 : query.getPageSize();
        Sort sort = buildDemandSort(query == null ? null : query.getSortBy());
        return PageRequest.of(page, pageSize, sort);
    }

    /**
     * 构建资讯内容的分页请求对象。
     *
     * @param query 资讯列表查询参数
     * @return 分页请求对象
     */
    private Pageable buildInformationPageable(InformationListQuery query) {
        int page = query == null || query.getPage() <= 0 ? 0 : query.getPage() - 1;
        int pageSize = query == null || query.getPageSize() <= 0 ? 10 : query.getPageSize();
        Sort sort = buildInformationSort(query == null ? null : query.getSortBy());
        return PageRequest.of(page, pageSize, sort);
    }

    /**
     * 构建需求内容的排序规则，支持按报酬降序、截止时间升序或默认按创建时间降序。
     *
     * @param sortBy 排序字段
     * @return Spring Data Sort 对象
     */
    private Sort buildDemandSort(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdDate");
        }
        String key = sortBy.trim();
        return switch (key) {
            case "reward" -> Sort.by(Sort.Direction.DESC, "reward");
            case "deadline" -> Sort.by(Sort.Direction.ASC, "deadline");
            default -> Sort.by(Sort.Direction.DESC, "createdDate");
        };
    }

    /**
     * 构建资讯内容的排序规则，支持按浏览量、点赞数降序或默认按创建时间降序。
     *
     * @param sortBy 排序字段
     * @return Spring Data Sort 对象
     */
    private Sort buildInformationSort(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdDate");
        }
        String key = sortBy.trim();
        return switch (key) {
            case "viewCount" -> Sort.by(Sort.Direction.DESC, "viewCount");
            case "likeCount" -> Sort.by(Sort.Direction.DESC, "likeCount");
            default -> Sort.by(Sort.Direction.DESC, "createdDate");
        };
    }

    private LocalDateTime defaultDate(LocalDateTime time) {
        return time == null ? LocalDateTime.now() : time;
    }

    @Override
    public List<DemandContent> findAllDemandsByIds(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return List.of();
        }
        return contentJpaRepository.findAllById(contentIds).stream()
            .filter(entity -> entity.getContentType() == ContentType.DEMAND)
            .map(this::toDemand)
            .toList();
    }

    @Override
    public void incrementLikeCount(Long contentId) {
        contentJpaRepository.incrementLikeCount(contentId);
    }

    @Override
    public void decrementLikeCount(Long contentId) {
        contentJpaRepository.decrementLikeCount(contentId);
    }

    @Override
    public void incrementCommentCount(Long contentId) {
        contentJpaRepository.incrementCommentCount(contentId);
    }

    @Override
    public void decrementCommentCount(Long contentId) {
        contentJpaRepository.decrementCommentCount(contentId);
    }

    @Override
    public void incrementFavoriteCount(Long contentId) {
        contentJpaRepository.incrementFavoriteCount(contentId);
    }

    @Override
    public void decrementFavoriteCount(Long contentId) {
        contentJpaRepository.decrementFavoriteCount(contentId);
    }

    @Override
    public void incrementViewCount(Long contentId) {
        contentJpaRepository.incrementViewCount(contentId);
    }

    /**
     * 将数据库中存储的字符串标签列表转换为需求标签枚举列表。
     *
     * @param tagsList JPA 实体中的标签字符串列表（已由 TagsJsonConverter 从 JSON 转换）
     * @return 需求标签枚举列表
     */
    private List<DemandTag> convertStringTagsToDemandTags(List<String> tagsList) {
        if (tagsList == null || tagsList.isEmpty()) {
            return new ArrayList<>();
        }
        List<DemandTag> tags = new ArrayList<>();
        for (String tagName : tagsList) {
            try {
                tags.add(DemandTag.valueOf(tagName.trim()));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return tags;
    }

    private List<InformationTag> convertStringTagsToInformationTags(List<String> tagsList) {
        if (tagsList == null || tagsList.isEmpty()) {
            return new ArrayList<>();
        }
        List<InformationTag> tags = new ArrayList<>();
        for (String tagName : tagsList) {
            try {
                tags.add(InformationTag.valueOf(tagName.trim()));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return tags;
    }

    /**
     * 将需求标签枚举列表转换为 JPA 实体中的字符串格式。
     * 用于存储到数据库（通过 TagsJsonConverter 转换为 JSON）。
     *
     * @param demandTags 需求标签枚举列表
     * @return 标签字符串列表（最终会通过 TagsJsonConverter 转为 JSON）
     */
    private List<String> convertDemandTagsToStrings(List<DemandTag> demandTags) {
        if (demandTags == null || demandTags.isEmpty()) {
            return List.of();
        }
        return demandTags.stream()
            .map(DemandTag::name)
            .toList();
    }

    /**
     * 将资讯标签枚举列表转换为 JPA 实体中的字符串格式。
     * 用于存储到数据库（通过 TagsJsonConverter 转换为 JSON）。
     *
     * @param informationTags 资讯标签枚举列表
     * @return 标签字符串列表（最终会通过 TagsJsonConverter 转为 JSON）
     */
    private List<String> convertInformationTagsToStrings(List<InformationTag> informationTags) {
        if (informationTags == null || informationTags.isEmpty()) {
            return List.of();
        }
        return informationTags.stream()
            .map(InformationTag::name)
            .toList();
    }

    @Override
    public int updateDemandStatusWithVersion(Long demandId,
                                             com.campushub.campusbackend.domain.content.enums.DemandStatus expectedStatus,
                                             com.campushub.campusbackend.domain.content.enums.DemandStatus newStatus, 
                                             Long expectedVersion) {
        return contentJpaRepository.updateDemandStatusWithVersion(
            demandId, 
            expectedStatus, 
            newStatus, 
            expectedVersion
        );
    }
}

