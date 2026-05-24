package com.campushub.campusbackend.infrustructure.content.persistence;

import com.campushub.campusbackend.application.content.dto.request.DemandListQuery;
import com.campushub.campusbackend.application.content.dto.request.InformationListQuery;
import com.campushub.campusbackend.domain.content.enums.ContentStatus;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.model.InformationContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.infrustructure.content.jpa.ContentImageJpaEntity;
import com.campushub.campusbackend.infrustructure.content.jpa.ContentJpaEntity;
import com.campushub.campusbackend.infrustructure.content.jpa.SpringDataContentImageJpaRepository;
import com.campushub.campusbackend.infrustructure.content.jpa.SpringDataContentJpaRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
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
        return contentJpaRepository.findById(contentId)
            .filter(entity -> entity.getContentType() == ContentType.DEMAND)
            .map(this::toDemand);
    }

    @Override
    public Optional<InformationContent> findInformationById(Long contentId) {
        return contentJpaRepository.findById(contentId)
            .filter(entity -> entity.getContentType() == ContentType.INFORMATION)
            .map(this::toInformation);
    }

    @Override
    public List<DemandContent> findDemands(DemandListQuery query) {
        Specification<ContentJpaEntity> spec = buildDemandSpecification(query);
        Pageable pageable = buildDemandPageable(query);
        return contentJpaRepository.findAll(spec, pageable).stream()
            .map(this::toDemand)
            .toList();
    }

    @Override
    public List<InformationContent> findInformation(InformationListQuery query) {
        Specification<ContentJpaEntity> spec = buildInformationSpecification(query);
        Pageable pageable = buildInformationPageable(query);
        return contentJpaRepository.findAll(spec, pageable).stream()
            .map(this::toInformation)
            .toList();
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
        demand.setTags(entity.getTags());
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
        demand.setStatus(entity.getStatus());
        demand.setCreatedDate(entity.getCreatedDate());
        demand.setUpdatedDate(entity.getUpdatedDate());
        demand.setImageIds(loadImageIds(entity.getContentId()));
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
        information.setTags(entity.getTags());
        information.setLikeCount(entity.getLikeCount());
        information.setCommentCount(entity.getCommentCount());
        information.setViewCount(entity.getViewCount());
        information.setFavoriteCount(entity.getFavoriteCount());
        information.setStatus(entity.getStatus());
        information.setCreatedDate(entity.getCreatedDate());
        information.setUpdatedDate(entity.getUpdatedDate());
        information.setImageIds(loadImageIds(entity.getContentId()));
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
        entity.setTags(demand.getTags());
        entity.setCampus(demand.getCampus());
        entity.setLocation(demand.getLocation());
        entity.setReward(demand.getReward());
        entity.setDeadline(demand.getDeadline());
        entity.setIsNeedAgree(demand.getIsNeedAgree());
        entity.setDemandStatus(demand.getDemandStatus());
        entity.setLikeCount(0L);
        entity.setCommentCount(0L);
        entity.setViewCount(demand.getViewCount());
        entity.setFavoriteCount(demand.getFavoriteCount());
        entity.setStatus(demand.getStatus());
        entity.setCreatedDate(defaultDate(demand.getCreatedDate()));
        entity.setUpdatedDate(defaultDate(demand.getUpdatedDate()));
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
        entity.setTags(information.getTags());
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
}

