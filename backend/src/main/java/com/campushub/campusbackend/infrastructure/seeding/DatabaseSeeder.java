package com.campushub.campusbackend.infrastructure.seeding;

import com.campushub.campusbackend.application.content.dto.request.CreateDemandRequest;
import com.campushub.campusbackend.application.content.dto.request.CreateInformationRequest;
import com.campushub.campusbackend.application.content.service.ContentApplicationService;
import com.campushub.campusbackend.application.dispute.dto.request.CreateDisputeRequest;
import com.campushub.campusbackend.application.dispute.service.DisputeApplicationService;
import com.campushub.campusbackend.application.image.dto.request.UploadImageRequest;
import com.campushub.campusbackend.application.image.service.ImageApplicationService;
import com.campushub.campusbackend.application.order.dto.request.CreateOrderRequest;
import com.campushub.campusbackend.application.order.service.OrderApplicationService;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.application.user.service.AuthApplicationService;
import com.campushub.campusbackend.domain.credit.enums.CreditLevel;
import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;

/**
 * 种子数据写入器，用于前后端联调时初始化数据库。
 * <p>
 * 通过应用服务创建用户和内容，保证密码正确哈希、计数器正确更新。
 * 用户支持幂等（按学号去重），内容每次重建（联调前通过 init-schema.sql 清库）。
 */
@Component
public class DatabaseSeeder {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private final AuthApplicationService authService;
    private final ContentApplicationService contentService;
    private final ImageApplicationService imageService;
    private final OrderApplicationService orderService;
    private final DisputeApplicationService disputeService;
    private final UserRepository userRepository;
    private final CreditRepository creditRepository;

    public DatabaseSeeder(AuthApplicationService authService,
                          ContentApplicationService contentService,
                          ImageApplicationService imageService,
                          OrderApplicationService orderService,
                          DisputeApplicationService disputeService,
                          UserRepository userRepository,
                          CreditRepository creditRepository) {
        this.authService = authService;
        this.contentService = contentService;
        this.imageService = imageService;
        this.orderService = orderService;
        this.disputeService = disputeService;
        this.userRepository = userRepository;
        this.creditRepository = creditRepository;
    }

    // ==================== 用户 ====================

    /**
     * 创建 5 个种子用户，身份与信用严格对应。
     * 已存在的用户会跳过，保证幂等。
     */
    public SeedDataSet seedUsers() {
        SeedDataSet data = new SeedDataSet();

        data.premiumUserId = seedUser("202600201", "Pass123!", "PremiumUser",
                Identity.PREMIUM, UserStatus.NORMAL, 95.0, CreditLevel.HIGH);

        data.normalUserIdA = seedUser("202600202", "Pass123!", "NormalUserA",
                Identity.NORMAL, UserStatus.NORMAL, 80.0, CreditLevel.MEDIUM);

        data.normalUserIdB = seedUser("202600203", "Pass123!", "NormalUserB",
                Identity.NORMAL, UserStatus.NORMAL, 75.0, CreditLevel.MEDIUM);

        data.poorUserId = seedUser("202600204", "Pass123!", "PoorUser",
                Identity.POOR, UserStatus.LOCKED, 45.0, CreditLevel.LOW);

        data.adminUserId = seedUser("202600205", "Pass123!", "AdminUser",
                Identity.ADMIN, UserStatus.NORMAL, 80.0, CreditLevel.MEDIUM);

        log.info("种子用户初始化完成: premium={}, normalA={}, normalB={}, poor={}, admin={}",
                data.premiumUserId, data.normalUserIdA, data.normalUserIdB,
                data.poorUserId, data.adminUserId);

        return data;
    }

    // ==================== 图片种子 ====================

    /**
     * 生成 6 张不同比例和颜色的占位图片，用于瀑布流调试。
     */
    public void seedImages(SeedDataSet data, Long uploaderId) {
        // 不同宽高比的图片：竖版、横版、正方形
        int[][] sizes = {
            {300, 300},  // 1:1 正方形
            {200, 320},  // 5:8 竖版
            {400, 220},  // ~2:1 横版
            {250, 380},  // 竖版
            {360, 240},  // 3:2 横版
            {180, 300},  // 3:5 竖版
        };
        Color[] colors = {
            new Color(102, 126, 234),  // 蓝紫
            new Color(240, 147, 89),   // 暖橙
            new Color(102, 187, 106),  // 绿
            new Color(239, 83, 80),    // 红
            new Color(171, 71, 188),   // 紫
            new Color(255, 202, 40),   // 黄
        };

        for (int i = 0; i < sizes.length; i++) {
            int w = sizes[i][0];
            int h = sizes[i][1];
            Long imageId = generateAndUpload(uploaderId, w, h, colors[i], "seed-img-" + (i + 1));
            data.imageIds.add(imageId);
        }

        log.info("种子图片写入完成: {} 张", data.imageIds.size());
    }

    private Long generateAndUpload(Long uploaderId, int width, int height, Color color, String name) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        // 绘制简易文字标识
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        String label = width + "×" + height;
        FontMetrics fm = g.getFontMetrics();
        int x = (width - fm.stringWidth(label)) / 2;
        int y = height / 2 + fm.getAscent() / 2 - 4;
        g.drawString(label, x, y);
        g.dispose();

        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ImageIO.write(img, "png", bos);
            byte[] bytes = bos.toByteArray();
            String base64 = Base64.getEncoder().encodeToString(bytes);

            UploadImageRequest req = new UploadImageRequest();
            req.setFileName(name + ".png");
            req.setMimeType("image/png");
            req.setSize((long) bytes.length);
            req.setBase64Content(base64);

            return imageService.upload(req, uploaderId).getImageId();
        } catch (Exception e) {
            throw new RuntimeException("生成种子图片失败: " + name, e);
        }
    }

    // ==================== 资讯种子 ====================

    /**
     * 写入 15 条种子资讯，部分带图片，覆盖 3 个标签和不同标题长度，用于瀑布流调试。
     */
    public void seedInformation(SeedDataSet data) {
        List<Long> imgs = data.imageIds;
        // 图片分配：有图片的索引位置
        int imgIdx = 0;

        // PremiumUser: 3 条（2条有图）
        seedInfo(data, data.premiumUserId, "高数期末复习资料",
            "包含近三年期末考试真题及详细解析，覆盖极限、导数、积分等核心章节。",
            Arrays.asList("LEARNING_MATERIAL"), pickImage(imgs, imgIdx++));
        seedInfo(data, data.premiumUserId, "关于2026年秋季学期研究生入学考试数学大纲解析与复习建议",
            "本文详细解读了2026年新版数学考试大纲的变化，对比往年新增与删除的知识点，并给出了分阶段复习建议和推荐参考书目。",
            Arrays.asList("LEARNING_MATERIAL"), Collections.emptyList());
        seedInfo(data, data.premiumUserId, "本周五鼓楼校区职业规划讲座",
            "学生职业发展中心将于周五下午三点在逸夫楼报告厅举办职业规划讲座，邀请多位校友分享求职经验。",
            Arrays.asList("ACTIVITY_NOTICE"), pickImage(imgs, imgIdx++));

        // NormalUserA: 6 条（4条有图）
        seedInfo(data, data.normalUserIdA, "计算机组成原理实验报告模板",
            "分享一份完整的实验报告 LaTeX 模板，包含封面、目录、代码段和实验结果表格的排版示例，开箱即用。",
            Arrays.asList("LEARNING_MATERIAL"), pickImage(imgs, imgIdx++));
        seedInfo(data, data.normalUserIdA, "仙林校区图书馆延长开放通知",
            "即日起至期末考试结束，仙林校区图书馆闭馆时间从22点延长至24点，周末正常开放。",
            Arrays.asList("CAMPUS_NEWS"), Collections.emptyList());
        seedInfo(data, data.normalUserIdA, "Python数据分析入门工作坊报名",
            "计算机学院将于下周三举办免费的Python数据分析工作坊，限50个名额，先到先得。请携带笔记本电脑参加。",
            Arrays.asList("ACTIVITY_NOTICE"), pickImage(imgs, imgIdx++));
        seedInfo(data, data.normalUserIdA, "数据库系统概论期末复习要点整理",
            "整理了关系代数、SQL查询优化、范式理论、事务与并发控制等章节的核心考点和典型习题。",
            Arrays.asList("LEARNING_MATERIAL"), pickImage(imgs, imgIdx++));
        seedInfo(data, data.normalUserIdA, "校园网IPv6升级公告",
            "信息化中心计划于下周一凌晨进行校园网IPv6升级割接，届时宿舍区网络将中断约2小时，请提前安排。",
            Arrays.asList("CAMPUS_NEWS"), Collections.emptyList());
        seedInfo(data, data.normalUserIdA, "线性代数冲刺笔记",
            "手写整理的线性代数复习笔记，包含矩阵、特征值、二次型等核心定理与证明思路。",
            Arrays.asList("LEARNING_MATERIAL"), pickImage(imgs, imgIdx++));

        // NormalUserB: 6 条（4条有图，剩余的图复用）
        seedInfo(data, data.normalUserIdB, "二手教材交易会",
            "学生会将于本周六在大学生活动中心举办二手教材交易会，欢迎带旧书来交换或低价出售。",
            Arrays.asList("ACTIVITY_NOTICE"), pickImage(imgs, imgIdx++ % imgs.size()));
        seedInfo(data, data.normalUserIdB, "浦口校区食堂新品试吃活动",
            "后勤集团推出10道新菜品，周三中午在浦口校区一食堂免费试吃，欢迎师生评价反馈。",
            Arrays.asList("CAMPUS_NEWS"), Collections.emptyList());
        seedInfo(data, data.normalUserIdB, "校运动会报名通知",
            "2026年春季校运动会定于5月10日至12日举行，各学院本周五前完成运动员报名，项目包括田径、球类和趣味接力。",
            Arrays.asList("ACTIVITY_NOTICE"), pickImage(imgs, imgIdx++ % imgs.size()));
        seedInfo(data, data.normalUserIdB, "全国大学生数学建模竞赛经验分享",
            "去年国赛一等奖团队将分享建模思路、论文写作技巧以及时间分配的实战经验，适合准备参赛的同学。",
            Arrays.asList("CAMPUS_NEWS"), pickImage(imgs, imgIdx++ % imgs.size()));
        seedInfo(data, data.normalUserIdB, "清明节放假及课程调整安排",
            "根据校历安排，清明节4月4日至6日放假，4月3日的课程调至4月8日补上。请关注各院系具体通知。",
            Arrays.asList("CAMPUS_NEWS"), Collections.emptyList());
        seedInfo(data, data.normalUserIdB, "周末紫金山徒步活动",
            "户外社团组织周末紫金山徒步，从白马公园出发途经天文台登顶，全程约8公里，难度适中。自备午餐和水。",
            Arrays.asList("ACTIVITY_NOTICE"), pickImage(imgs, imgIdx++ % imgs.size()));

        log.info("种子资讯写入完成: {} 条", data.informationIds.size());
    }

    // ==================== 需求种子 ====================

    public void seedDemands(SeedDataSet data) {
        List<Long> imgs = data.imageIds;
        int imgIdx = 0;

        // PremiumUser: 2 条（1条有图）
        seedDemand(data, data.premiumUserId, "帮忙代取快递",
            "鼓楼校区南园快递点有一个包裹需要代取，送到北园宿舍楼下，尽量在晚上6点前取到。",
            "GULOU", "鼓楼校区南园快递点",
            BigDecimal.valueOf(10), LocalDateTime.now().plusDays(7),
            Arrays.asList("HELP_ERRAND"), false, pickImage(imgs, imgIdx++));
        seedDemand(data, data.premiumUserId, "寻找微积分笔记",
            "在图书馆自习区丢失了一本微积分笔记本，封面有名字，请在图书馆管理员处归还或联系我，非常感谢！",
            "XIANLIN", "仙林校区图书馆",
            BigDecimal.valueOf(30), LocalDateTime.now().plusDays(14),
            Arrays.asList("LOST_FOUND"), true, Collections.emptyList());

        // NormalUserA: 3 条（2条有图）
        seedDemand(data, data.normalUserIdA, "帮忙打扫宿舍卫生",
            "需要有人帮忙清理宿舍房间，包括地面、窗户和卫生间，约2小时工作量。工具和清洁剂已备好。",
            "PUKOU", "浦口校区学生公寓3栋",
            BigDecimal.valueOf(25), LocalDateTime.now().plusDays(5),
            Arrays.asList("HELP_ERRAND"), false, pickImage(imgs, imgIdx++));
        seedDemand(data, data.normalUserIdA, "二手自行车出售信息",
            "求购一辆二手自行车，最好是山地车，预算200以内，车况良好，有意者请联系我。",
            "GULOU", "鼓楼校区",
            BigDecimal.valueOf(200), LocalDateTime.now().plusDays(10),
            Arrays.asList("SECOND_HAND_TRADE"), false, pickImage(imgs, imgIdx++));
        seedDemand(data, data.normalUserIdA, "代写Python数据分析作业",
            "Python数据分析课设，需要用pandas和matplotlib分析校园消费数据并生成可视化报告，约500行代码。",
            "SUZHOU", "苏州校区",
            BigDecimal.valueOf(50), LocalDateTime.now().plusDays(3),
            Arrays.asList("HELP_ERRAND"), true, Collections.emptyList());

        // NormalUserB: 2 条（1条有图，图片复用）
        seedDemand(data, data.normalUserIdB, "图书馆占座帮忙",
            "需要在图书馆帮我占一个靠窗的安静座位，每天早上8点占好即可，持续一周。",
            "XIANLIN", "仙林校区图书馆",
            BigDecimal.valueOf(5), LocalDateTime.now().plusDays(7),
            Arrays.asList("HELP_ERRAND"), false, pickImage(imgs, imgIdx++ % imgs.size()));
        seedDemand(data, data.normalUserIdB, "求英语四级复习资料",
            "需要一套最新的英语四级真题和词汇书，最好是2025版以上，用完后归还。",
            "PUKOU", "浦口校区",
            BigDecimal.valueOf(15), LocalDateTime.now().plusDays(14),
            Arrays.asList("LEARNING_MATERIAL"), true, Collections.emptyList());

        // PoorUser: 1 条（1张图，复用）
        seedDemand(data, data.poorUserId, "求旧课本一套",
            "大二计算机专业全套旧课本，包括数据结构、操作系统、计算机网络等，价格好商量。",
            "GULOU", "鼓楼校区",
            BigDecimal.valueOf(80), LocalDateTime.now().plusDays(20),
            Arrays.asList("SECOND_HAND_TRADE"), false, pickImage(imgs, imgIdx++ % imgs.size()));

        // AdminUser: 1 条（1张图，复用）
        seedDemand(data, data.adminUserId, "宿舍楼下代收快递",
            "每次帮忙在小粉桥宿舍楼下代收快递并送到二楼房间，长期需求，每次10元。",
            "XIANLIN", "仙林校区小粉桥宿舍",
            BigDecimal.valueOf(10), LocalDateTime.now().plusDays(5),
            Arrays.asList("HELP_ERRAND"), false, pickImage(imgs, imgIdx++ % imgs.size()));

        log.info("种子需求写入完成: {} 条", data.demandIds.size());
    }

    private void seedDemand(SeedDataSet data, Long authorId, String title, String description,
                             String campus, String location, BigDecimal reward, LocalDateTime deadline,
                             List<String> tags, Boolean isNeedAgree, List<Long> imageIds) {
        CreateDemandRequest req = new CreateDemandRequest();
        req.setTitle(title);
        req.setDescription(description);
        req.setCampus(campus);
        req.setLocation(location);
        req.setReward(reward);
        req.setDeadline(deadline);
        req.setTags(tags);
        req.setIsNeedAgree(isNeedAgree != null ? isNeedAgree : Boolean.TRUE);
        req.setImageIds(imageIds);

        Long contentId = contentService.publishDemand(authorId, req).getContentId();
        data.demandIds.add(contentId);
    }

    // ==================== 订单种子 ====================

    public void seedOrders(SeedDataSet data) {
        // 订单1：NormalUserA 接取 PremiumUser 的"帮忙代取快递"（demandIds[0]，isNeedAgree=false）
        Long demandId0 = data.demandIds.get(0);
        Long orderId1 = createOrder(data.normalUserIdA, demandId0);
        data.orderIds.add(orderId1);
        log.info("种子订单1: {} (需求方=PremiumUser, 协助方=NormalUserA)", orderId1);

        // 订单2：NormalUserB 接取 NormalUserA 的"帮忙打扫宿舍卫生"（demandIds[2]，isNeedAgree=false）
        Long demandId2 = data.demandIds.get(2);
        Long orderId2 = createOrder(data.normalUserIdB, demandId2);
        data.orderIds.add(orderId2);
        log.info("种子订单2: {} (需求方=NormalUserA, 协助方=NormalUserB)", orderId2);

        log.info("种子订单写入完成: {} 条", data.orderIds.size());
    }

    private Long createOrder(Long takerId, Long demandId) {
        CreateOrderRequest req = new CreateOrderRequest();
        req.setDemandId(demandId);
        return orderService.createOrder(takerId, req).getOrderId();
    }

    // ==================== 纠纷种子 ====================

    public void seedDisputes(SeedDataSet data) {
        // 纠纷1（进行中 OPEN）：NormalUserA 投诉 NormalUserB（订单2的双方）
        Long orderId1 = data.orderIds.get(1); // 订单2: NormalUserA vs NormalUserB
        CreateDisputeRequest req1 = new CreateDisputeRequest();
        req1.setOrderId(orderId1);
        req1.setReason("协助方未按时完成打扫任务，且中途失联超过24小时，请求平台介入处理。");
        req1.setImages(Collections.emptyList());
        Long disputeId1 = disputeService.createDispute(data.normalUserIdA, req1).getDisputeId();
        data.disputeIds.add(disputeId1);
        log.info("种子纠纷1 (OPEN): {} (投诉人=NormalUserA, 被投诉人=NormalUserB)", disputeId1);

        // 纠纷2（已结束 RESOLVED 和解）：PremiumUser 投诉 NormalUserA（订单1的双方），然后和解
        Long orderId0 = data.orderIds.get(0); // 订单1: PremiumUser vs NormalUserA
        CreateDisputeRequest req2 = new CreateDisputeRequest();
        req2.setOrderId(orderId0);
        req2.setReason("快递取件延误导致包裹被退回，多次沟通无果，请求平台介入处理。");
        req2.setImages(Collections.emptyList());
        Long disputeId2 = disputeService.createDispute(data.premiumUserId, req2).getDisputeId();
        disputeService.reconcileDispute(data.premiumUserId, disputeId2);
        data.disputeIds.add(disputeId2);
        log.info("种子纠纷2 (RESOLVED 已和解): {} (投诉人=PremiumUser, 被投诉人=NormalUserA)", disputeId2);

        log.info("种子纠纷写入完成: {} 条", data.disputeIds.size());
    }

    private List<Long> pickImage(List<Long> images, int index) {
        if (images.isEmpty()) return Collections.emptyList();
        return Collections.singletonList(images.get(index % images.size()));
    }

    private void seedInfo(SeedDataSet data, Long authorId, String title, String description,
                           List<String> tags, List<Long> imageIds) {
        CreateInformationRequest req = new CreateInformationRequest();
        req.setTitle(title);
        req.setDescription(description);
        req.setTags(tags);
        req.setImageIds(imageIds);

        Long contentId = contentService.publishInformation(authorId, req).getContentId();
        data.informationIds.add(contentId);
    }

    // ==================== 内部辅助 ====================

    private Long seedUser(String studentId, String password, String nickname,
                          Identity identity, UserStatus status,
                          double creditScore, CreditLevel expectedLevel) {
        if (userRepository.existsByStudentId(studentId)) {
            User existing = userRepository.findByStudentId(studentId).orElseThrow();
            log.info("用户已存在，跳过: {} (id={})", studentId, existing.getUserId());

            setUserIdentity(existing.getUserId(), identity, status);
            setCreditScore(existing.getUserId(), creditScore, expectedLevel);
            return existing.getUserId();
        }

        Long userId = registerUser(studentId, password, nickname);
        setUserIdentity(userId, identity, status);
        setCreditScore(userId, creditScore, expectedLevel);

        log.info("种子用户已创建: {} (id={}, identity={}, score={})",
                studentId, userId, identity, creditScore);
        return userId;
    }

    private Long registerUser(String studentId, String password, String nickname) {
        RegisterRequest req = new RegisterRequest();
        req.setStudentId(studentId);
        req.setPassword(password);
        req.setConfirmPassword(password);
        req.setNickname(nickname);
        req.setCampus("XIANLIN");
        RegisterResponse res = authService.register(req);
        return Long.parseLong(res.getUserId());
    }

    private void setUserIdentity(Long userId, Identity identity, UserStatus status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在: " + userId));
        user.setIdentity(identity);
        user.setStatus(status);
        userRepository.save(user);
    }

    private void setCreditScore(Long userId, double score, CreditLevel expectedLevel) {
        Credit credit = creditRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("信用记录不存在: " + userId));
        credit.setCreditScore(score);
        creditRepository.save(credit);
    }
}
