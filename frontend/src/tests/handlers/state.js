// 共享状态 - 所有 handler 模块共享的内存数据
// 使用 store 对象包装，确保跨模块可修改（ES module 的 let 绑定不可被 import 方赋值）

const store = {
  currentUserId: null,

  users: [
    {
      userId: "00000001",
      studentId: "241880999",
      password: "Password*123",
      nickname: "测试用户1",
      campus: "鼓楼校区",
      email: "",
      avatarUrl: "",
      isAdmin: true,
    },
    {
      userId: "00000002",
      studentId: "241880888",
      password: "Password*123",
      nickname: "测试用户2",
      campus: "仙林校区",
      email: "",
      avatarUrl: "",
      isAdmin: false,
    },
    {
      userId: "00000003",
      studentId: "241880777",
      password: "Password*123",
      nickname: "学霸小王",
      campus: "仙林校区",
      email: "",
      avatarUrl: "",
      isAdmin: false,
    },
  ],

  demands: [
    {
      contentId: "d-001",
      title: "帮忙跑腿：购买鸡翅外卖",
      description: "需要帮忙去食堂购买鸡翅外卖，送到宿舍",
      tags: ["跑腿"],
      reward: 10,
      location: "鼓楼校区",
      deadline: "2026-05-25",
      authorId: "00000001",
      authorName: "测试用户1",
      createdDate: "2026-05-19",
      status: "进行中",
    },
    {
      contentId: "d-002",
      title: "寻找失物：蓝色书包",
      description: "在图书馆二楼丢失的蓝色书包，内有重要资料",
      tags: ["失物招领"],
      reward: 50,
      location: "鼓楼校区",
      deadline: "2026-05-30",
      authorId: "00000002",
      authorName: "测试用户2",
      createdDate: "2026-05-18",
      status: "进行中",
      needApproval: false,
      images: [
        { url: "https://picsum.photos/450/450?random=1" },
        { url: "https://picsum.photos/450/450?random=2" },
      ],
    },
    {
      contentId: "d-999",
      title: "测试评价需求",
      description: "这是一个用于测试评价功能的模拟需求",
      tags: ["测试"],
      reward: 10,
      location: "测试校区",
      deadline: "2026-12-31",
      authorId: "00000001",
      authorName: "测试用户1",
      createdDate: "2026-05-20",
      status: "进行中",
    },
    {
      contentId: "d-dispute-test",
      title: "测试纠纷：代取快递服务",
      description: "需要帮忙去菜鸟驿站代取快递，快递已到，下楼取一下送到宿舍",
      tags: ["跑腿"],
      reward: 20,
      location: "鼓楼校区",
      deadline: "2026-05-26",
      authorId: "00000001",
      authorName: "测试用户1",
      createdDate: "2026-05-21",
      status: "已关闭",
    },
  ],

  informations: [
    {
      contentId: "i-001",
      title: "图书馆即将进行系统升级",
      description:
        "为了提升服务质量，图书馆将于下周进行系统升级，期间可能影响借阅服务",
      tags: ["校园资讯"],
      authorId: "00000002",
      authorName: "测试用户2",
      createdDate: "2026-05-19",
      viewCount: 156,
      likeCount: 28,
      commentCount: 12,
      images: [
        { url: "https://picsum.photos/450/450?random=3" },
        { url: "https://picsum.photos/450/450?random=4" },
        { url: "https://picsum.photos/450/450?random=5" },
        { url: "https://picsum.photos/450/450?random=6" },
      ],
    },
    {
      contentId: "i-002",
      title: "校园篮球赛报名开始",
      description:
        "2026年校园篮球赛正式启动，欢迎各系代队报名参加。报名截止时间为5月25日",
      tags: ["活动通知"],
      authorId: "00000001",
      authorName: "测试用户1",
      createdDate: "2026-05-18",
      viewCount: 432,
      likeCount: 67,
      commentCount: 35,
    },
    {
      contentId: "i-003",
      title: "新学期学习资料共享平台上线",
      description:
        "学校推出新的学习资料共享平台，所有学生可以上传和下载优质学习资料",
      tags: ["学习资料"],
      authorId: "00000002",
      authorName: "测试用户2",
      createdDate: "2026-05-16",
      viewCount: 289,
      likeCount: 45,
      commentCount: 22,
    },
  ],

  // 信用数据
  credits: {
    "00000001": {
      creditScore: 95,
      level: "★★★★★",
      violationCount: 0,
      completedOrderCount: 42,
    },
    "00000002": {
      creditScore: 82,
      level: "★★★★☆",
      violationCount: 1,
      completedOrderCount: 82,
    },
    "00000003": {
      creditScore: 100,
      level: "★★★★★",
      violationCount: 0,
      completedOrderCount: 156,
    },
  },

  // 订单数据
  orders: [
    {
      orderId: "ord-001",
      demandId: "d-001",
      demandTitle: "帮忙跑腿：购买鸡翅外卖",
      publisherId: "00000001", // 测试用户1（需求方）
      takerId: "00000002", // 测试用户2（接单方）
      status: "进行中",
      createdDate: "2026-05-19",
      completedDate: null,
      takerComplete: true, // 接单方已确认完成
      publisherComplete: false,
    },
    {
      orderId: "ord-test-review",
      demandId: "d-999",
      demandTitle: "测试评价需求",
      publisherId: "00000001",
      takerId: "00000002",
      status: "待评价",
      createdDate: "2026-05-20",
      completedDate: "2026-05-20",
      publisherComplete: true,
      takerComplete: true,
      rated: false, // 测试用户1（当前用户）还没评
    },
    {
      orderId: "ord-dispute-test",
      demandId: "d-dispute-test",
      demandTitle: "测试纠纷：代取快递服务",
      publisherId: "00000001", // 甲方：测试用户1（发布方）
      takerId: "00000002", // 乙方：测试用户2（接单方）
      status: "发起纠纷", // 订单已进入纠纷流程，此时对所有用户公开
      createdDate: "2026-05-21",
      completedDate: null,
      publisherCancel: true, // 甲方发起取消
      takerCancel: false, // 乙方未同意取消
      cancelledDate: "2026-05-21",
      publisherComplete: false,
      takerComplete: false,
    },
  ],
  orderIdCounter: 3,

  // 接单请求数据
  orderRequests: [
    {
      requestId: "req-002",
      demandId: "d-001",
      takerId: "00000003",
      takerName: "学霸小王",
      createdDate: "2026-05-20",
    },
  ],
  requestIdCounter: 3,

  // 评价数据
  reviews: [
    {
      reviewId: "rev-mock-001",
      orderId: "ord-test-review",
      fromUserId: "00000002",
      fromUserName: "测试用户2",
      score: 4.8,
      content: "测试用户1非常守时，合作愉快！",
      createdDate: "2026-05-20T10:00:00Z",
    },
  ],

  // 收藏映射数据 (userId -> Set of contentIds)
  favorites: {
    "00000001": ["d-002", "i-001"], // 测试用户1初始收藏了一些内容
  },

  // 纠纷数据
  disputes: [
    {
      disputeId: "dis-dispute-test",
      orderId: "ord-dispute-test",
      publisherId: "00000001", // 甲方
      takerId: "00000002", // 乙方
      initiatorId: "00000001", // 发起人（甲方）
      title: "订单取消纠纷",
      description: "我的快递被另一方偷走了",
      status: "投票中",
      createdDate: "2026-05-21T10:00:00Z", // 当前日期：2026-05-22，只有约14小时，显示在纠纷中心
      totalVoters: 10, // 参与投票的用户数
      agreementVotes: 9, // 同意甲方（发布者）的投票数
      disagreementVotes: 1, // 同意乙方（接单者）的投票数
      abstainVotes: 2, // 弃权投票数
      discussionCount: 5, // 讨论评论数
    },
    {
      disputeId: "dis-old-001",
      orderId: "ord-old-001",
      publisherId: "00000002", // 甲方
      takerId: "00000001", // 乙方
      initiatorId: "00000002", // 发起人（甲方）
      title: "货物损坏纠纷",
      description: "收到的货物已损坏，无法使用",
      status: "投票中", // 会在48小时后自动变为 '已关闭'
      createdDate: "2026-05-19T14:30:00Z", // 3天前，自动进入已关闭状态，显示在管理中心
      totalVoters: 15,
      agreementVotes: 12,
      disagreementVotes: 3,
      abstainVotes: 0,
      discussionCount: 8,
    },
    {
      disputeId: "dis-old-002",
      orderId: "ord-old-002",
      publisherId: "00000001",
      takerId: "00000003",
      initiatorId: "00000003",
      title: "服务不达预期纠纷",
      description: "服务质量未达到预期要求",
      status: "投票中", // 会在48小时后自动变为 '已关闭'
      createdDate: "2026-05-20T09:15:00Z", // 2天前，自动进入已关闭状态，显示在管理中心
      totalVoters: 8,
      agreementVotes: 2,
      disagreementVotes: 6,
      abstainVotes: 0,
      discussionCount: 4,
    },
  ],

  // 纠纷投票数据 (disputeId -> [votes])
  disputeVotes: [
    {
      voteId: "vote-001",
      disputeId: "dis-dispute-test",
      voterId: "00000003", // 学霸小王投票了
      choice: "agreement", // 同意甲方
      createdDate: "2026-05-21T11:00:00Z",
    },
  ],

  // 评论数据（统一结构：根据 targetId 和 targetType 关联不同内容）
  comments: [
    // 纠纷相关评论
    {
      commentId: "c-dis-001",
      targetId: "dis-dispute-test",
      targetType: "dispute",
      authorId: "00000001",
      authorName: "测试用户1",
      authorAvatar: null,
      content: "为什么要偷我的快递",
      createdDate: "2026-05-21T10:05:00Z",
      likeCount: 1,
    },
    {
      commentId: "c-dis-002",
      targetId: "dis-dispute-test",
      targetType: "dispute",
      authorId: "00000002",
      authorName: "测试用户2",
      authorAvatar: null,
      content: "你买的东西太好吃了，我忍不住了",
      createdDate: "2026-05-21T10:15:00Z",
      likeCount: 0,
    },
    // 内容相关评论
    {
      commentId: "c-001",
      targetId: "i-002",
      targetType: "information",
      authorId: "00000002",
      authorName: "测试用户2",
      authorAvatar: null,
      content: "我也想参加篮球赛，有人组队吗？",
      createdDate: "2026-05-19T14:30:00Z",
      likeCount: 5,
      parentId: null,
    },
    {
      commentId: "c-002",
      targetId: "i-002",
      targetType: "information",
      authorId: "00000003",
      authorName: "学霸小王",
      authorAvatar: null,
      content: "今年规则有变化吗？",
      createdDate: "2026-05-20T09:15:00Z",
      likeCount: 2,
      parentId: null,
    },
    {
      commentId: "c-003",
      targetId: "i-002",
      targetType: "information",
      authorId: "00000001",
      authorName: "测试用户1",
      authorAvatar: null,
      content: "据说会有新的裁判团队加入！",
      createdDate: "2026-05-20T10:00:00Z",
      likeCount: 1,
      parentId: "c-002", // 回复学霸小王
    },
  ],

  // 举报数据
  reports: [
    {
      reportId: "rep-001",
      reporterId: "00000002",
      reporterName: "测试用户2",
      targetId: "00000003",
      targetType: "user",
      reason: "该用户发布虚假信息，误导他人",
      createdDate: "2026-05-20T15:30:00Z",
      status: "pending",
      evidence: "https://picsum.photos/300/300?random=7",
    },
    {
      reportId: "rep-002",
      reporterId: "00000003",
      reporterName: "学霸小王",
      targetId: "i-001",
      targetType: "content",
      reason: "该内容包含不当言论",
      createdDate: "2026-05-21T09:00:00Z",
      status: "pending",
      evidence: "https://picsum.photos/300/300?random=8",
    },
  ],

  // 消息对话数据（私聊列表）
  conversations: [
    {
      conversationId: "conv-00000001-00000002",
      participantId: "00000002",
      participantName: "测试用户2",
      participantAvatar: null,
      lastMessage: "好的，我明天去",
      lastMessageTime: "2026-05-22T14:30:00Z",
      unreadCount: 0,
    },
    {
      conversationId: "conv-00000001-00000003",
      participantId: "00000003",
      participantName: "学霸小王",
      participantAvatar: null,
      lastMessage: "有空吗？",
      lastMessageTime: "2026-05-21T18:45:00Z",
      unreadCount: 1,
    },
  ],

  // 消息数据
  messages: [
    {
      messageId: "msg-001",
      conversationId: "conv-00000001-00000002",
      senderId: "00000001",
      senderName: "测试用户1",
      content: "明天还要去图书馆吗",
      type: "TEXT",
      createdDate: "2026-05-22T14:15:00Z",
      isDeleted: false,
      status: "READ",
    },
    {
      messageId: "msg-002",
      conversationId: "conv-00000001-00000002",
      senderId: "00000002",
      senderName: "测试用户2",
      content: "好的，我明天去",
      type: "TEXT",
      createdDate: "2026-05-22T14:30:00Z",
      isDeleted: false,
      status: "READ",
    },
    {
      messageId: "msg-003",
      conversationId: "conv-00000001-00000003",
      senderId: "00000003",
      senderName: "学霸小王",
      content: "有空吗？",
      type: "TEXT",
      createdDate: "2026-05-21T18:45:00Z",
      isDeleted: false,
      status: "UNREAD",
    },
  ],

  // 系统通知数据
  notifications: [
    // ===== 订单通知（都用📦表示） =====
    // 接单请求通知 - 需求方收到
    {
      notificationId: "notif-001",
      userId: "00000001",
      type: "order_requested",
      title: "收到接单请求",
      content: '测试用户2 请求接取您的需求"帮忙跑腿：购买鸡翅外卖"',
      orderId: "ord-001",
      contentId: "d-001",
      relatedUserId: "00000002",
      relatedUserName: "测试用户2",
      isRead: false,
      createdDate: "2026-05-22T10:30:00Z",
    },
    // 接单被接受通知 - 接单方收到
    {
      notificationId: "notif-002",
      userId: "00000002",
      type: "order_accepted",
      title: "接单请求已接受",
      content: '测试用户1 已接受您对需求"帮忙跑腿：购买鸡翅外卖"的接单',
      orderId: "ord-001",
      contentId: "d-001",
      relatedUserId: "00000001",
      relatedUserName: "测试用户1",
      isRead: false,
      createdDate: "2026-05-22T10:45:00Z",
    },
    // 订单创建通知 - 需求方收到（接受接单后）
    {
      notificationId: "notif-003",
      userId: "00000001",
      type: "order_created",
      title: "订单已创建",
      content:
        '您与测试用户2的订单"帮忙跑腿：购买鸡翅外卖"已创建，订单号：ord-001',
      orderId: "ord-001",
      contentId: "d-001",
      relatedUserId: "00000002",
      relatedUserName: "测试用户2",
      isRead: true,
      createdDate: "2026-05-22T10:45:00Z",
    },
    // 接单被拒绝通知 - 接单方收到
    {
      notificationId: "notif-004",
      userId: "00000003",
      type: "order_rejected",
      title: "接单请求已拒绝",
      content: '测试用户2 拒绝了您对需求"寻找失物：蓝色书包"的接单',
      orderId: null,
      contentId: "d-002",
      relatedUserId: "00000002",
      relatedUserName: "测试用户2",
      isRead: true,
      createdDate: "2026-05-22T11:00:00Z",
    },
    // 订单完成通知 - 双方都能看到
    {
      notificationId: "notif-005",
      userId: "00000002",
      type: "order_completed",
      title: "订单已完成",
      content: '测试用户1 已完成订单"帮忙跑腿：购买鸡翅外卖"，请进行评价',
      orderId: "ord-test-review",
      contentId: "d-999",
      relatedUserId: "00000001",
      relatedUserName: "测试用户1",
      isRead: true,
      createdDate: "2026-05-22T12:00:00Z",
    },
    // 订单取消通知 - 另一方收到
    {
      notificationId: "notif-006",
      userId: "00000002",
      type: "order_cancelled",
      title: "订单已取消",
      content: '测试用户1 已取消订单"帮忙跑腿：购买鸡翅外卖"',
      orderId: "ord-001",
      contentId: "d-001",
      relatedUserId: "00000001",
      relatedUserName: "测试用户1",
      isRead: true,
      createdDate: "2026-05-22T11:30:00Z",
    },
    // 订单投诉通知 - 另一方收到
    {
      notificationId: "notif-007",
      userId: "00000002",
      type: "order_disputed",
      title: "订单已投诉",
      content: '测试用户1 对订单"代取快递服务"发起了投诉纠纷',
      orderId: "ord-dispute-test",
      contentId: "d-dispute-test",
      relatedUserId: "00000001",
      relatedUserName: "测试用户1",
      isRead: false,
      createdDate: "2026-05-22T15:20:00Z",
    },
    // 订单被评价通知 - 被评价方收到
    {
      notificationId: "notif-008",
      userId: "00000002",
      type: "order_reviewed",
      title: "已收到一个评价",
      content:
        '测试用户1 对您的服务评分为 4.8 星，评价："测试用户1非常守时，合作愉快！"',
      orderId: "ord-test-review",
      contentId: "d-999",
      relatedUserId: "00000001",
      relatedUserName: "测试用户1",
      isRead: true,
      createdDate: "2026-05-22T12:15:00Z",
    },
    // 订单状态变更通知 - 涉及方收到
    {
      notificationId: "notif-009",
      userId: "00000001",
      type: "order_status_changed",
      title: "订单状态已变更",
      content: '您与测试用户2的订单"帮忙跑腿：购买鸡翅外卖"已进入待评价阶段',
      orderId: "ord-001",
      contentId: "d-001",
      relatedUserId: "00000002",
      relatedUserName: "测试用户2",
      isRead: false,
      createdDate: "2026-05-22T12:05:00Z",
    },
    // ===== 信用相关通知 =====
    {
      notificationId: "notif-010",
      userId: "00000001",
      type: "credit_changed",
      title: "信用分已更新",
      content: "您因完成订单获得 +5 信用分，当前信用分：95",
      orderId: null,
      contentId: null,
      relatedUserId: null,
      relatedUserName: null,
      isRead: true,
      createdDate: "2026-05-22T12:15:00Z",
    },
    {
      notificationId: "notif-011",
      userId: "00000002",
      type: "credit_changed",
      title: "信用分已更新",
      content: "您因取消订单被扣除 -3 信用分，当前信用分：79",
      orderId: null,
      contentId: null,
      relatedUserId: null,
      relatedUserName: null,
      isRead: true,
      createdDate: "2026-05-22T13:00:00Z",
    },
    // ===== 其他通知 =====
    {
      notificationId: "notif-012",
      userId: "00000001",
      type: "interaction_comment",
      title: "有人评论了您的内容",
      content: '测试用户2 评论了您发布的资讯"校园篮球赛报名开始"',
      orderId: null,
      contentId: "i-002",
      relatedUserId: "00000002",
      relatedUserName: "测试用户2",
      isRead: true,
      createdDate: "2026-05-22T14:00:00Z",
    },
    // ===== 测试未读通知转已读 =====
    {
      notificationId: "notif-013",
      userId: "00000001",
      type: "order_requested",
      title: "收到新的接单请求",
      content: '用户小李 请求接取您的需求"帮取快递到宿舍"',
      orderId: "ord-002",
      contentId: "d-003",
      relatedUserId: "00000004",
      relatedUserName: "用户小李",
      isRead: false,
      createdDate: "2026-05-22T16:30:00Z",
    },
  ],
};

function getUserFromToken(authHeader) {
  if (!authHeader) return null;
  let token = authHeader;
  if (token.startsWith("Bearer ")) token = token.substring(7);
  if (token.startsWith("mock-token-")) {
    const studentId = token.substring(11);
    return store.users.find((u) => u.studentId === studentId) || null;
  }
  return null;
}

function getCurrentUser(request) {
  const userFromToken = getUserFromToken(request.headers.get("Authorization"));
  if (userFromToken) {
    return userFromToken;
  }
  if (store.currentUserId) {
    return store.users.find((u) => u.userId === store.currentUserId) || null;
  }
  return null;
}

export { store, getUserFromToken, getCurrentUser };
