<!--
  发布需求/咨询页面
  - 用户可以选择发布需求或咨询
  - 需求需要填写标题、内容描述、报酬、地点
  - 咨询需要填写标题、内容描述、地点
  - 提交后显示成功提示，并在2秒后跳转回主页
-->

<script setup>
import PageLayout from "../components/PageLayout.vue";
import ImageUploader from "../components/ImageUploader.vue";
import { usePublish } from "../composables/usePublish";
import { getCampusOptions } from "../utils/campusConverter";

const {
  publishType,
  title,
  content,
  reward,
  location,
  deadline,
  selectedCampus,
  selectedTags,
  needApproval,
  imageIds,
  loading,
  error,
  feedback,
  currentTagOptions,
  toggleTag,
  submit,
} = usePublish();

const campusOptions = getCampusOptions();
</script>

<template>
  <PageLayout to="/home">
    <section class="design-shell">
      <section class="glass-card">
        <h1 class="design-title">
          发布{{ publishType === "demand" ? "需求" : "咨询" }}
        </h1>
        <p class="design-desc">填写信息后点击"发布"提交</p>

        <!-- 错误提示 -->
        <div v-if="error" class="alert alert--error">
          <p>{{ error }}</p>
        </div>

        <!-- 成功提示 -->
        <div v-if="feedback" class="alert alert--success">
          <p>{{ feedback }}</p>
        </div>

        <!-- 发布类型选择 -->
        <div class="chip-row" style="margin-top: 12px">
          <button
            :class="['chip', { 'chip--active': publishType === 'demand' }]"
            type="button"
            @click="publishType = 'demand'"
            :disabled="loading"
          >
            发布需求
          </button>
          <button
            :class="['chip', { 'chip--active': publishType === 'info' }]"
            type="button"
            @click="publishType = 'info'"
            :disabled="loading"
          >
            发布咨询
          </button>
        </div>

        <!-- 表单 -->
        <div class="form-grid">
          <div class="form-item">
            <label class="form-label">标题</label>
            <input
              v-model="title"
              class="input-line"
              type="text"
              placeholder="请输入标题"
              :disabled="loading"
            />
          </div>

          <!-- 标签选择 -->
          <div class="form-item">
            <label class="form-label">分类标签</label>
            <div class="chip-row">
              <button
                v-for="tag in currentTagOptions"
                :key="tag"
                :class="[
                  'tag-chip',
                  { 'tag-chip--active': selectedTags.includes(tag) },
                ]"
                type="button"
                @click="toggleTag(tag)"
                :disabled="loading"
              >
                {{ tag }}
              </button>
            </div>
          </div>

          <div class="form-item">
            <label class="form-label">内容描述</label>
            <textarea
              v-model="content"
              class="textarea-line"
              placeholder="请输入详细描述"
              :disabled="loading"
            ></textarea>
          </div>

          <!-- 需求特有字段 -->
          <template v-if="publishType === 'demand'">
            <div class="form-item">
              <label class="form-label">选择校区</label>
              <select
                v-model="selectedCampus"
                class="input-line select-input"
                :disabled="loading"
              >
                <option value="" disabled>请选择校区</option>
                <option v-for="opt in campusOptions" :key="opt" :value="opt">
                  {{ opt }}
                </option>
              </select>
            </div>

            <div class="form-item">
              <label class="form-label">详细地点</label>
              <input
                v-model="location"
                class="input-line"
                type="text"
                placeholder="例如：鼓楼校区南园2舍"
                :disabled="loading"
              />
            </div>

            <div class="form-item">
              <label class="form-label">截止日期</label>
              <input
                v-model="deadline"
                class="input-line"
                type="date"
                :min="new Date().toISOString().split('T')[0]"
                :disabled="loading"
              />
            </div>

            <div class="form-item">
              <label class="form-label">报酬（元）</label>
              <input
                v-model="reward"
                class="input-line"
                type="number"
                placeholder="请输入报酬金额"
                :disabled="loading"
              />
            </div>

            <div class="form-item">
              <label class="form-label">接单审核</label>
              <div class="switch-row">
                <span class="switch-label">{{
                  needApproval ? "需要我的确认方可接单" : "无需确认，谁快谁得"
                }}</span>
                <input
                  type="checkbox"
                  v-model="needApproval"
                  class="apple-switch"
                  :disabled="loading"
                />
              </div>
            </div>
          </template>
        </div>

        <!-- 图片上传 -->
        <div class="form-item" style="margin-top: 12px">
          <label class="form-label">图片（可选）</label>
          <ImageUploader v-model="imageIds" />
        </div>

        <!-- 提交按钮 -->
        <button
          class="primary-button"
          type="button"
          style="margin-top: 24px; width: 100%"
          @click="submit"
          :disabled="loading"
        >
          {{ loading ? "发布中..." : "发布" }}
        </button>
      </section>
    </section>
  </PageLayout>
</template>

<style scoped>
/* 页面特定样式 */
.alert {
  margin: 12px 0;
  padding: 12px;
  border-radius: 8px;
  font-size: 14px;
}

.alert--error {
  background: rgba(217, 45, 32, 0.08);
  border: 1px solid var(--error);
  color: var(--error);
}

.alert--success {
  background: rgba(18, 183, 106, 0.08);
  border: 1px solid var(--success);
  color: var(--success);
}

.alert p {
  margin: 0;
}

.chip-row {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}

.chip {
  padding: 8px 16px;
  border: 1px solid var(--line-default);
  background: var(--bg-soft);
  color: var(--color-text);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  font-size: 0.95rem;
}

.chip:hover:not(:disabled) {
  background: var(--bg-card);
  border-color: var(--color-primary);
}

.chip--active {
  background: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
}

.chip:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.form-grid {
  margin: 20px 0;
  display: grid;
  gap: 16px;
}

.form-item {
  display: grid;
  gap: 6px;
}

.form-label {
  font-size: 0.95rem;
  font-weight: 500;
}

.select-input {
  appearance: none;
  background-image: url("data:image/svg+xml;charset=UTF-8,%3csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3e%3cpolyline points='6 9 12 15 18 9'%3e%3c/polyline%3e%3c/svg%3e");
  background-repeat: no-repeat;
  background-position: right 12px center;
  background-size: 16px;
  padding-right: 40px;
}

.tag-chip {
  padding: 6px 14px;
  border: 1px solid var(--line-default);
  background: var(--bg-soft);
  border-radius: 99px;
  font-size: 0.85rem;
  cursor: pointer;
  transition: all 0.2s;
}

.tag-chip--active {
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  border-color: var(--color-primary);
  font-weight: 600;
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  background: var(--bg-soft);
  border-radius: 12px;
  border: 1px solid var(--line-default);
}

.switch-label {
  font-size: 0.9rem;
  color: var(--color-text-soft);
}

/* 仿 Apple 风格 Switch 简单实现 */
.apple-switch {
  appearance: none;
  width: 44px;
  height: 24px;
  background: #ccc;
  border-radius: 12px;
  position: relative;
  cursor: pointer;
  transition: background 0.3s;
}

.apple-switch:checked {
  background: var(--color-primary);
}

.apple-switch::before {
  content: "";
  position: absolute;
  width: 20px;
  height: 20px;
  background: white;
  border-radius: 50%;
  top: 2px;
  left: 2px;
  transition: transform 0.3s;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.apple-switch:checked::before {
  transform: translateX(20px);
}

@media (max-width: 768px) {
  .form-grid {
    gap: 12px;
  }
}
</style>
