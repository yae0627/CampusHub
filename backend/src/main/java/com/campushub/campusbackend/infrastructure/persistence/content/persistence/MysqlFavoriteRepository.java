package com.campushub.campusbackend.infrastructure.persistence.content.persistence;

import com.campushub.campusbackend.application.content.dto.request.FavoriteListQuery;
import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.model.Favorite;
import com.campushub.campusbackend.domain.content.repository.FavoriteRepository;
import com.campushub.campusbackend.infrastructure.persistence.content.jpa.FavoriteJpaEntity;
import com.campushub.campusbackend.infrastructure.persistence.content.jpa.SpringDataFavoriteJpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring Data JPA 的收藏仓储实现。
 */
@Repository
@Primary
public class MysqlFavoriteRepository implements FavoriteRepository {
    private final SpringDataFavoriteJpaRepository favoriteJpaRepository;

    public MysqlFavoriteRepository(SpringDataFavoriteJpaRepository favoriteJpaRepository) {
        this.favoriteJpaRepository = favoriteJpaRepository;
    }

    @Override
    public Optional<Favorite> findByUserIdAndContentId(Long userId, Long contentId) {
        return favoriteJpaRepository.findByUserIdAndContentId(userId, contentId).map(this::toDomain);
    }

    @Override
    public List<Favorite> findByUserId(Long userId, FavoriteListQuery query) {
        Pageable pageable = buildPageable(query);
        if (query == null || query.getContentType() == null || query.getContentType().isBlank()) {
            Page<FavoriteJpaEntity> page = favoriteJpaRepository.findByUserId(userId, pageable);
            return page.stream().map(this::toDomain).toList();
        }
        ContentType type = ContentType.valueOf(query.getContentType().trim().toUpperCase());
        Page<FavoriteJpaEntity> page = favoriteJpaRepository.findByUserIdAndContentType(userId, type, pageable);
        return page.stream().map(this::toDomain).toList();
    }

    @Override
    public long countByUserId(Long userId, String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return favoriteJpaRepository.countByUserId(userId);
        }
        ContentType type = ContentType.valueOf(contentType.trim().toUpperCase());
        return favoriteJpaRepository.countByUserIdAndContentType(userId, type);
    }

    @Override
    public void save(Favorite favorite) {
        FavoriteJpaEntity saved = favoriteJpaRepository.save(toEntity(favorite));
        favorite.setFavoriteId(saved.getFavoriteId());
    }

    @Override
    public void deleteByUserIdAndContentId(Long userId, Long contentId) {
        favoriteJpaRepository.deleteByUserIdAndContentId(userId, contentId);
    }

    @Override
    public boolean existsByUserIdAndContentId(Long userId, Long contentId) {
        return favoriteJpaRepository.existsByUserIdAndContentId(userId, contentId);
    }

    /**
     * 将 JPA 实体转换为收藏领域模型。
     *
     * @param entity 收藏 JPA 实体
     * @return 收藏领域模型
     */
    private Favorite toDomain(FavoriteJpaEntity entity) {
        Favorite favorite = new Favorite();
        favorite.setFavoriteId(entity.getFavoriteId());
        favorite.setUserId(entity.getUserId());
        favorite.setContentId(entity.getContentId());
        favorite.setContentType(entity.getContentType());
        favorite.setCreatedDate(entity.getCreatedDate());
        return favorite;
    }

    /**
     * 将收藏领域模型转换为 JPA 实体。
     *
     * @param favorite 收藏领域模型
     * @return 收藏 JPA 实体
     */
    private FavoriteJpaEntity toEntity(Favorite favorite) {
        FavoriteJpaEntity entity = new FavoriteJpaEntity();
        entity.setFavoriteId(favorite.getFavoriteId());
        entity.setUserId(favorite.getUserId());
        entity.setContentId(favorite.getContentId());
        entity.setContentType(favorite.getContentType());
        entity.setCreatedDate(favorite.getCreatedDate());
        return entity;
    }

    /**
     * 构建收藏列表的分页请求对象，支持自定义排序字段。
     *
     * @param query 收藏列表查询参数
     * @return 分页请求对象
     */
    private Pageable buildPageable(FavoriteListQuery query) {
        int page = query == null || query.getPage() <= 0 ? 0 : query.getPage() - 1;
        int pageSize = query == null || query.getPageSize() <= 0 ? 10 : query.getPageSize();
        Sort sort = Sort.by(Sort.Direction.DESC, "createdDate");
        if (query != null && query.getSortBy() != null && !query.getSortBy().isBlank()) {
            sort = Sort.by(Sort.Direction.DESC, query.getSortBy().trim());
        }
        return PageRequest.of(page, pageSize, sort);
    }
}

