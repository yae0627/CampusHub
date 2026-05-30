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
      nickname: "测试用户3",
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
    }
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
    }
  ],
  orderIdCounter: 3,

  // 接单请求数据
  orderRequests: [
    {
      requestId: "req-002",
      demandId: "d-001",
      takerId: "00000003",
      takerName: "测试用户3",
      createdDate: "2026-05-20",
    },
  ],
  requestIdCounter: 3,

  // 评价数据
  reviews: [
    
  ],

  // 收藏映射数据 (userId -> Set of contentIds)
  favorites: {
    "00000001": ["d-002", "i-001"], // 测试用户1初始收藏了一些内容
  },

  // 纠纷数据
  disputes: [
    
  ],

  // 纠纷投票数据 (disputeId -> [votes])
  disputeVotes: [
    
  ],

  // 评论数据（统一结构：根据 targetId 和 targetType 关联不同内容）
  comments: [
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
      authorName: "测试用户3",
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
      parentId: "c-002",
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
      reporterName: "测试用户3",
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
      participantName: "测试用户3",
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
      senderName: "测试用户3",
      content: "有空吗？",
      type: "TEXT",
      createdDate: "2026-05-21T18:45:00Z",
      isDeleted: false,
      status: "UNREAD",
    },
  ],

  // 系统通知数据
  notifications: [
    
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
