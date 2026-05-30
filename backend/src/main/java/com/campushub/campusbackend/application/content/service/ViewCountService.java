package com.campushub.campusbackend.application.content.service;

import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import java.util.Objects;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 浏览量异步更新服务。
 * <p>
 * 将浏览量 +1 操作异步化，避免 GET detail 接口因写库而阻塞。
 * 异步失败时静默丢弃，不影响主流程。
 */
@Service
public class ViewCountService {
    private final ContentRepository contentRepository;

    public ViewCountService(ContentRepository contentRepository) {
        this.contentRepository = Objects.requireNonNull(contentRepository, "contentRepository cannot be null");
    }

    /**
     * 异步递增内容浏览量（原子 SQL）。
     *
     * @param contentId 内容ID
     */
    @Async("viewCountExecutor")
    public void increment(Long contentId) {
        try {
            contentRepository.incrementViewCount(contentId);
        } catch (Exception ignored) {
            // 浏览量非关键数据，更新失败静默丢弃
        }
    }
}
