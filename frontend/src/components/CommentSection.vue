<script setup>
import { ref, onMounted, computed } from "vue";
import { useRouter } from "vue-router";
import { ThumbsUp, Comment } from "@icon-park/vue-next";
import {
  createComment,
  getComments,
  likeComment,
  unlikeComment,
} from "../services/commentApi";

const props = defineProps({
  targetId: {
    type: [String, Number],
    required: true,
  },
  targetType: {
    type: String,
    required: true,
  },
});

const backendTargetType = computed(() =>
  props.targetType === "information" || props.targetType === "demand"
    ? "CONTENT"
    : props.targetType,
);

const emit = defineEmits(["commentAdded"]);
const router = useRouter();

const comments = ref([]);
const replyingTo = ref(null);
const loading = ref(false);

async function fetchComments() {
  loading.value = true;
  try {
    const response = await getComments({
      targetId: props.targetId,
      targetType: backendTargetType.value,
    });
    const data = response?.data || response;
    comments.value = (data.items || []).reverse();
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

function goToAuthorSpace(authorId) {
  if (authorId) router.push(`/personal-space/${authorId}`);
}

function startReply(comment, parent = null) {
  replyingTo.value = {
    commentId: comment.commentId,
    authorName: comment.authorName,
    parentId: parent ? parent.commentId : comment.commentId,
  };
}

function cancelReply() {
  replyingTo.value = null;
}

async function addComment(text) {
  if (!text.trim()) return;

  const parentCommentId = replyingTo.value
    ? replyingTo.value.parentId
    : null;

  try {
    const response = await createComment({
      targetId: props.targetId,
      targetType: backendTargetType.value,
      text: text.trim(),
      parentCommentId,
    });

    const newComment = response?.data || response;

    if (replyingTo.value) {
      newComment._replyTo = replyingTo.value.authorName;
    }

    if (!parentCommentId) {
      newComment.replies = [];
      comments.value.unshift(newComment);
    } else {
      const parentComment = comments.value.find(
        (c) => c.commentId === parentCommentId,
      );
      if (parentComment) {
        if (!parentComment.replies) parentComment.replies = [];
        parentComment.replies.push(newComment);
      }
    }

    replyingTo.value = null;
    emit("commentAdded", newComment);
  } catch (err) {
    console.error("发布评论失败:", err);
    throw err;
  }
}

onMounted(() => {
  if (props.targetId) {
    fetchComments();
  }
});

defineExpose({ addComment, replyingTo, cancelReply });
</script>

<template>
  <div class="comment-box">
    <h3 class="side-title">评论 ({{ comments.length }})</h3>

    <div v-if="loading" class="loading-comments">加载中...</div>

    <div v-else class="comments-list">
      <div v-for="item in comments" :key="item.commentId" class="comment-item">
        <div class="comment-main">
          <div class="comment-header">
            <div class="comment-author" @click="goToAuthorSpace(item.authorId)">
              <span class="comment-avatar">{{
                (item.authorName || "?").slice(0, 1)
              }}</span>
              <strong class="comment-name">{{ item.authorName }}</strong>
            </div>
            <span class="comment-date">{{
              item.createdDate
                ? new Date(item.createdDate).toLocaleString()
                : ""
            }}</span>
          </div>
          <div class="comment-content">{{ item.text }}</div>
          <div class="comment-actions">
            <button
              :class="['action-btn', { 'action-btn--active': item.liked }]"
              @click="toggleCommentLike(item)"
            >
              <ThumbsUp theme="outline" size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> {{ item.likeCount || 0 }}
            </button>
            <button class="action-btn" @click="startReply(item)">
              <Comment theme="outline" size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 回复
            </button>
          </div>
        </div>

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
              <div class="comment-author" @click="goToAuthorSpace(reply.authorId)">
                <span class="comment-avatar">{{
                  (reply.authorName || "?").slice(0, 1)
                }}</span>
                <strong class="comment-name">{{ reply.authorName }}</strong>
              </div>
              <span class="comment-date">{{
                reply.createdDate
                  ? new Date(reply.createdDate).toLocaleString()
                  : ""
              }}</span>
            </div>
            <div class="comment-content">
              <span class="reply-at">回复 {{ reply._replyTo || item.authorName }}：</span>{{ reply.text }}
            </div>
            <div class="comment-actions">
              <button
                :class="['action-btn', { 'action-btn--active': reply.liked }]"
                @click="toggleCommentLike(reply)"
              >
                <ThumbsUp theme="outline" size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> {{ reply.likeCount || 0 }}
              </button>
              <button class="action-btn" @click="startReply(reply, item)">
                <Comment theme="outline" size="14" style="vertical-align: middle; transform: translateY(2.5px)" /> 回复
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
  padding-bottom: 80px;
}

.side-title {
  font-size: 1.1rem;
  font-weight: 700;
  margin-bottom: 20px;
  color: var(--color-heading);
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
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  transition: opacity 0.2s;
}

.comment-author:hover {
  opacity: 0.7;
}

.comment-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  display: grid;
  place-items: center;
  font-weight: 700;
  font-size: 0.8rem;
  flex-shrink: 0;
}

.comment-name {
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
