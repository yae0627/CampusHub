package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import com.campushub.campusbackend.domain.credit.event.CreditLevelChangeEvent;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.event.AdminPunishUserEvent;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 信用等级变更事件监听器。
 *
 * 监听 CreditLevelChangeEvent，根据信用等级自动同步用户身份：
 * LOW    → POOR
 * MEDIUM → NORMAL
 * HIGH   → PREMIUM
 * 
 * 管理员身份不受信用等级影响。
 */
@Component
public class CreditLevelChangeEventListener {

    private static final Logger logger = LoggerFactory.getLogger(CreditLevelChangeEventListener.class);

    private final UserRepository userRepository;
    private final DomainEventPublisher eventPublisher;

    public CreditLevelChangeEventListener(UserRepository userRepository,
                                           DomainEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * 处理信用等级变更事件，同步更新用户身份。
     *
     * @param event 信用等级变更事件
     */
    @EventListener
    public void onCreditLevelChanged(CreditLevelChangeEvent event) {
        try {
            logger.info("处理 CreditLevelChangeEvent: 用户ID={}, 旧等级={}, 新等级={}",
                event.getUserId(), event.getOldLevel(), event.getNewLevel());

            User user = userRepository.findById(event.getUserId()).orElse(null);
            Identity oldIdentity = user != null ? user.getIdentity() : null;
            if (user == null) {
                logger.warn("未找到用户: 用户ID={}", event.getUserId());
                return;
            }

            // 管理员身份不受信用等级影响
            if (oldIdentity == Identity.ADMIN) {
                logger.info("用户为管理员，跳过身份同步: 用户ID={}", event.getUserId());
                return;
            }

            Identity expectedIdentity = mapLevelToIdentity(event.getNewLevel());
            if (oldIdentity == expectedIdentity) {
                logger.debug("用户身份已匹配，无需更新: 用户ID={}, 身份={}",
                    event.getUserId(), oldIdentity);
                return;
            }

            user.changeIdentity(expectedIdentity);

            //检查用户身份，对用户进行相应的权限调整
            //用户进入POOR身份，用户进入LOCKED状态，反之则解除LOCKED状态
            if (expectedIdentity == Identity.POOR && oldIdentity != Identity.POOR) {
                user.changeStatus(UserStatus.LOCKED);
                userRepository.save(user);
                eventPublisher.publish(new AdminPunishUserEvent(user.getUserId(), null));
                logger.info("信用降级触发用户锁定，已发布处罚事件: userId={}", user.getUserId());
                return;
            } else if(expectedIdentity != Identity.POOR && oldIdentity == Identity.POOR) {
                user.changeStatus(UserStatus.NORMAL);
            }

            userRepository.save(user);

            logger.info("信用等级变更导致身份同步: 用户ID={}, 旧身份={}, 新身份={}",
                event.getUserId(), oldIdentity, expectedIdentity);

        } catch (Exception e) {
            logger.error("处理 CreditLevelChangeEvent 失败: 用户ID={}",
                event.getUserId(), e);
        }
    }

    /**
     * 将信用等级映射为用户身份。
     *
     * @param level 信用等级
     * @return 对应的用户身份
     */
    private Identity mapLevelToIdentity(CreditLevel level) {
        return switch (level) {
            case LOW -> Identity.POOR;
            case MEDIUM -> Identity.NORMAL;
            case HIGH -> Identity.PREMIUM;
        };
    }
}