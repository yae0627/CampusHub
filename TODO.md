# TODO

## 筛选/搜索优化

当前筛选和搜索在前端完成（`filteredCards` 计算属性），后续需要迁移到后端：

- 后端新增筛选参数支持（校区、标签、关键词、排序）
- 前端改为分页请求，滚动加载或分页器
- 搜索结果高亮

## 历史聊天记录查询

- 聊天页面支持按日期筛选消息（选择某天查看当天聊天记录）
- 聊天页面支持按文本搜索消息（关键词匹配）
- 后端 `GET /api/conversations/:id/messages` 新增 `date` 和 `keyword` 查询参数

## 聊天图片上传

- [x] 聊天输入框图片上传按钮（`ImageUploader` 未能直接复用，采用 `[img:url]` 嵌入方式）
- [ ] 后端 `POST /api/messages` 支持 `imageId` 字段，消息类型扩展 `IMAGE`
- [ ] 聊天图片点击放大预览
- [ ] 图片缩略图 + 原图两级展示

## ~~内容发布页图片上传~~ (已完成)

- [x] `ImageUploader.vue` 可复用多图上传组件（base64 上传，多选，无数量上限）
- [x] `PublishView.vue` 集成 ImageUploader
- [x] `usePublish.js` 提交时携带 `imageIds`

## 实时通知 WebSocket

- [x] WebSocket 连接管理（登录后自动连接，路由切换时检查）
- [x] 实时消息推送 Toast（新消息、系统通知）
- [x] 撤回消息不弹 Toast
- [x] 后端 `WebSocketConfig`：`enableSimpleBroker("/topic", "/queue")` + `setUserDestinationPrefix("/user")`

## 聊天体验优化

- [x] 消息分页加载（初始 20 条最新，上拉加载历史）
- [x] 后端消息排序 DESC
- [x] 输入框固定 viewport 底部，消息区独立滚动
- [x] 输入框自动扩展（最高 150px）
- [ ] 发送后重新加载全页 → 应改为仅追加新消息到列表尾部
