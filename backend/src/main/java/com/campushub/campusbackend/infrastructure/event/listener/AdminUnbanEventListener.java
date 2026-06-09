package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.user.event.AdminPunishUserEvent;
import com.campushub.campusbackend.domain.user.event.AdminUnbanUserEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 管理员解封用户事件监听器。
 *
 * 监听 AdminUnbanUserEvent，将用户信用分重置为 70 分。
 */
@Component
public class AdminUnbanEventListener {

    private static final Logger logger = LoggerFactory.getLogger(AdminUnbanEventListener.class);

    private static final double UNBAN_RESET_SCORE = 70.0;
    private static final double PUNISH_RESET_SCORE = 30.0;

    private final CreditRepository creditRepository;

    public AdminUnbanEventListener(CreditRepository creditRepository) {
        this.creditRepository = creditRepository;
    }

    @EventListener
    public void onAdminUnban(AdminUnbanUserEvent event) {
        try {
            logger.info("处理 AdminUnbanUserEvent: 用户ID={}, 管理员ID={}",
                event.getUserId(), event.getAdminId());

            Credit credit = creditRepository.findByUserId(event.getUserId()).orElse(null);
            if (credit == null) {
                logger.info("用户暂无信用记录，跳过重置: 用户ID={}", event.getUserId());
                return;
            }

            credit.setCreditScore(UNBAN_RESET_SCORE);
            creditRepository.save(credit);

            logger.info("管理员解除处罚，信用分已重置: 用户ID={}, 新信用分={}",
                event.getUserId(), UNBAN_RESET_SCORE);

        } catch (Exception e) {
            logger.error("处理 AdminUnbanUserEvent 失败: 用户ID={}",
                event.getUserId(), e);
        }
    }

    @EventListener
    public void onAdminPunish(AdminPunishUserEvent event) {
        try {
            logger.info("处理 AdminPunishUserEvent: 用户ID={}, 管理员ID={}",
                event.getUserId(), event.getAdminId());

            Credit credit = creditRepository.findByUserId(event.getUserId()).orElse(null);
            if (credit == null) {
                // 用户暂无信用记录，创建默认信用后设为 30
                credit = new Credit();
                credit.setUserId(event.getUserId());
            }

            credit.setCreditScore(PUNISH_RESET_SCORE);
            creditRepository.save(credit);

            logger.info("管理员处罚，信用分已重置: 用户ID={}, 新信用分={}",
                event.getUserId(), PUNISH_RESET_SCORE);

        } catch (Exception e) {
            logger.error("处理 AdminPunishUserEvent 失败: 用户ID={}",
                event.getUserId(), e);
        }
    }
}
