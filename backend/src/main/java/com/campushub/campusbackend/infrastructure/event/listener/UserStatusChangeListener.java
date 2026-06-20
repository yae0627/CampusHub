package com.campushub.campusbackend.infrastructure.event.listener;

import com.campushub.campusbackend.application.content.dto.request.DemandListQuery;
import com.campushub.campusbackend.application.notification.service.NotificationEventService;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.order.model.Order;
import com.campushub.campusbackend.domain.order.repository.OrderRepository;
import com.campushub.campusbackend.domain.user.event.AdminPunishUserEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 用户处罚事件监听器：处理用户被 LOCKED/BANNED 后的清理逻辑。
 *
 * 1. 自动取消该用户所有 OPEN 状态的需求
 * 2. 通知该用户参与的所有 IN_PROGRESS 订单的对端用户
 */
@Component
public class UserStatusChangeListener {

    private static final Logger logger = LoggerFactory.getLogger(UserStatusChangeListener.class);

    private final ContentRepository contentRepository;
    private final OrderRepository orderRepository;
    private final NotificationEventService notificationEventService;

    public UserStatusChangeListener(ContentRepository contentRepository,
                                 OrderRepository orderRepository,
                                 NotificationEventService notificationEventService) {
        this.contentRepository = contentRepository;
        this.orderRepository = orderRepository;
        this.notificationEventService = notificationEventService;
    }

    @EventListener
    public void onUserPunished(AdminPunishUserEvent event) {
        Long userId = event.getUserId();
        logger.info("处理用户处罚事件: userId={}", userId);

        cancelOpenDemands(userId);
        notifyOrderCounterparties(userId);

        logger.info("用户处罚清理完成: userId={}", userId);
    }

    /**
     * 取消该用户所有 OPEN 状态的需求。
     */
    private void cancelOpenDemands(Long userId) {
        try {
            DemandListQuery query = new DemandListQuery();
            query.setDemandStatus("OPEN");
            query.setPageSize(1000);
            List<DemandContent> openDemands = contentRepository.findDemandsByUserId(userId, query);

            for (DemandContent demand : openDemands) {
                demand.setDemandStatus(DemandStatus.CANCELED);
                contentRepository.saveDemand(demand);
                notificationEventService.notifyDemandAutoCanceled(
                    demand.getContentId(), demand.getTitle(), userId);
                logger.info("需求已自动取消（用户受限）: demandId={}, userId={}", demand.getContentId(), userId);
            }

            if (!openDemands.isEmpty()) {
                logger.info("已取消 {} 条 OPEN 需求: userId={}", openDemands.size(), userId);
            }
        } catch (Exception e) {
            logger.error("取消 OPEN 需求失败: userId={}", userId, e);
        }
    }

    /**
     * 通知该用户参与的 IN_PROGRESS 订单的对端用户。
     */
    private void notifyOrderCounterparties(Long userId) {
        try {
            List<Order> activeOrders = orderRepository.findByUserId(
                userId, null, "IN_PROGRESS", 1, 1000);

            for (Order order : activeOrders) {
                Long counterpartyId = order.getClientId().equals(userId)
                    ? order.getProviderId() : order.getClientId();
                if (counterpartyId == null) continue;

                notificationEventService.notifyOrderCounterpartyRestricted(
                    order.getOrderId(), counterpartyId, userId);
                logger.info("已通知订单对端用户账号受限: orderId={}, counterpartyId={}",
                    order.getOrderId(), counterpartyId);
            }

            if (!activeOrders.isEmpty()) {
                logger.info("已通知 {} 个订单对端用户: userId={}", activeOrders.size(), userId);
            }
        } catch (Exception e) {
            logger.error("通知订单对端失败: userId={}", userId, e);
        }
    }
}
