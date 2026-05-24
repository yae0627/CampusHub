<script setup>
import { ref, onMounted } from "vue";
import {
  createComment,
  getComments,
  likeComment,
  unlikeComment,
} from "../services/commentApi";

const props = defineProps({
  targetId: {
    type: String,
    required: true,
  },
  targetType: {
    type: String,
    required: true, // 'demand' | 'information'
  },
});

const emit = defineEmits(["commentAdded"]);

const comments = ref([]);
const commentInput = ref("");
const replyingTo = ref(null); // { commentId, authorName, parentId }
const loading = ref(false);

// 获取评论列表
async function fetchComments() {
  loading.value = true;
  try {
    const response = await getComments({
      targetId: props.targetId,
      targetType: props.targetType,
    });
    const data = response?.data || response;
    const allItems = data.items || [];

    // 转换为嵌套结构
    const roots = allItems.filter((c) => !c.parentId);
    const replies = allItems.filter((c) => c.parentId);

    roots.forEach((root) => {
      root.replies = replies.filter((r) => r.parentId === root.commentId);
    });

    // 按时间倒序显示根评论
    comments.value = roots.reverse();
  } catch (err) {
    console.error("加载评论失败:", err);
  } finally {
    loading.value = false;
  }
}

async function toggleCommentLike(comment) {
  try {
    if (comment.liked) {
      const response = await unlikeComment(comment.commentId);
      const data = response?.data || response;
      comment.likeCount = data.likeCount;
      comment.liked = false;
    } else {
      const response = await likeComment(comment.commentId);
      const data = response?.data || response;
      comment.likeCount = data.likeCount;
      comment.liked = true;
    }
  } catch (err) {
    console.error("操作评论点赞失败:", err);
  }
}

function startReply(comment, parent = null) {
  replyingTo.value = {
    commentId: comment.commentId,
    authorName: comment.authorName,
    parentId: parent ? parent.commentId : comment.commentId,
  };
  commentInput.value = "";
  // 自动聚焦输入框
  const inputEl = document.querySelector(".input-line");
  if (inputEl) inputEl.focus();
}

function cancelReply() {
  replyingTo.value = null;
}

async function addComment() {
  if (!commentInput.value.trim()) {
    return;
  }
  try {
    const parentId = replyingTo.value ? replyingTo.value.parentId : null;
    const targetUserName =
      replyingTo.value &&
      replyingTo.value.parentId !== replyingTo.value.commentId
        ? replyingTo.value.authorName
        : null;

    const response = await createComment({
      targetId: props.targetId,
      targetType: props.targetType,
      content: commentInput.value.trim(),
      parentId,
      targetUserName,
    });

    const newComment = response?.data || response;

    if (!parentId) {
      newComment.replies = [];
      comments.value.unshift(newComment);
    } else {
      const parentComment = comments.value.find(
        (c) => c.commentId === parentId,
      );
      if (parentComment) {
        if (!parentComment.replies) parentComment.replies = [];
        parentComment.replies.push(newComment);
      }
    }

    commentInput.value = "";
    replyingTo.value = null;
    emit("commentAdded", newComment);
  } catch (err) {
    console.error("发布评论失败:", err);
  }
}

onMounted(() => {
  if (props.targetId) {
    fetchComments();
  }
});
</script>

<template>
  <div class="comment-box">
    <h3 class="side-title">评论 ({{ comments.length }})</h3>

    <!-- 回复提示 -->
    <div v-if="replyingTo" class="reply-indicator">
      回复 <strong>{{ replyingTo.authorName }}</strong>
      <button class="cancel-reply" @click="cancelReply">取消</button>
    </div>

    <div class="send-row">
      <input
        v-model="commentInput"
        class="input-line"
        type="text"
        :placeholder="replyingTo ? '回复内容...' : '写下你的评论'"
      />
      <button class="primary-button" type="button" @click="addComment">
        发送
      </button>
    </div>

    <div v-if="loading" class="loading-comments">加载中...</div>

    <div v-else class="comments-list">
      <div v-for="item in comments" :key="item.commentId" class="comment-item">
        <div class="comment-main">
          <div class="comment-header">
            <strong class="comment-author">{{ item.authorName }}</strong>
            <span class="comment-date">{{
              item.createdDate
                ? new Date(item.createdDate).toLocaleString()
                : ""
            }}</span>
          </div>
          <div class="comment-content">{{ item.content }}</div>
          <div class="comment-actions">
            <button
              :class="['action-btn', { 'action-btn--active': item.liked }]"
              @click="toggleCommentLike(item)"
            >
              <span>👍</span> {{ item.likeCount || 0 }}
            </button>
            <button class="action-btn" @click="startReply(item)">
              <span>💬</span> 回复
            </button>
          </div>
        </div>

        <!-- 二级评论区 -->
        <div
          v-if="item.replies && item.replies.length > 0"
          class="replies-area"
        >
          <div
            v-for="reply in item.replies"
            :key="reply.commentId"
            class="reply-item"
          >
            <div class="comment-header">
              <strong class="comment-author">{{ reply.authorName }}</strong>
              <span class="comment-date">{{
                reply.createdDate
                  ? new Date(reply.createdDate).toLocaleString()
                  : ""
              }}</span>
            </div>
            <div class="comment-content">
              <span v-if="reply.targetUserName" class="reply-at"
                >回复 {{ reply.targetUserName }}：</span
              >
              {{ reply.content }}
            </div>
            <div class="comment-actions">
              <button
                :class="['action-btn', { 'action-btn--active': reply.liked }]"
                @click="toggleCommentLike(reply)"
              >
                <span>👍</span> {{ reply.likeCount || 0 }}
              </button>
              <button class="action-btn" @click="startReply(reply, item)">
                <span>💬</span> 回复
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="!loading && comments.length === 0" class="empty-comments">
      暂无评论
    </div>
  </div>
</template>

<style scoped>
.comment-box {
  margin-top: 32px;
}

.side-title {
  font-size: 1.1rem;
  font-weight: 700;
  margin-bottom: 20px;
  color: var(--color-heading);
}

.reply-indicator {
  padding: 8px 12px;
  background: var(--bg-soft);
  border-radius: 8px;
  margin-bottom: 12px;
  font-size: 0.9rem;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.cancel-reply {
  background: none;
  border: none;
  color: var(--color-primary);
  cursor: pointer;
  font-size: 0.8rem;
}

.send-row {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.input-line {
  flex: 1;
  padding: 10px 16px;
  border: 1px solid var(--line-default);
  border-radius: 12px;
  background: var(--bg-input);
  outline: none;
  transition: all 0.2s;
}

.input-line:focus {
  border-color: var(--color-primary);
  background: white;
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.comment-item {
  display: flex;
  flex-direction: column;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}

.comment-author {
  font-size: 0.95rem;
  color: var(--color-heading);
}

.comment-date {
  font-size: 0.8rem;
  color: var(--color-text-soft);
}

.comment-content {
  font-size: 0.95rem;
  line-height: 1.6;
  color: var(--color-text);
  margin-bottom: 8px;
}

.comment-actions {
  display: flex;
  gap: 16px;
}

.action-btn {
  background: none;
  border: none;
  padding: 0;
  font-size: 0.85rem;
  color: var(--color-text-soft);
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: color 0.2s;
}

.action-btn:hover {
  color: var(--color-primary);
}

.action-btn--active {
  color: var(--color-primary);
  font-weight: 600;
}

.replies-area {
  margin-top: 12px;
  padding-left: 16px;
  border-left: 2px solid var(--line-default);
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.reply-item {
  background: var(--bg-soft);
  padding: 10px;
  border-radius: 8px;
}

.reply-at {
  color: var(--color-primary);
  font-weight: 500;
}

.empty-comments {
  text-align: center;
  padding: 40px 0;
  color: var(--color-text-soft);
  font-style: italic;
}

.loading-comments {
  text-align: center;
  padding: 20px 0;
  color: var(--color-text-soft);
}
</style>
