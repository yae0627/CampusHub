<script setup>
import { onMounted, ref } from "vue";
import BackFloating from "../components/BackFloating.vue";
import { useCredit } from "../composables/useCredit";

/**
 * 信用中心视图
 *
 * 功能特性：
 * - 三状态 UI：加载中 → 错误提示 → 内容显示
 * - 信用评分显示：圆形进度条展示信用分
 * - 信用等级：根据分数自动判断用户等级
 * - 信用记录：显示信用分变动的历史记录
 * - 帮助说明：用户等级分类和分数恢复方法
 */

const { loading, error, creditInfo, records, role, fetchCreditData } =
  useCredit();

const showHelp = ref(false);

/**
 * 组件挂载时获取数据
 */
onMounted(() => {
  fetchCreditData();
});
</script>

<template>
  <main class="design-page">
    <BackFloating to="/home" />
    <section class="design-shell">
      <section class="glass-card">
        <h1 class="design-title">信用中心</h1>

        <!-- 加载中 -->
        <div v-if="loading" class="state-loading">
          <p>加载中...</p>
        </div>

        <!-- 错误状态 -->
        <div v-else-if="error" class="state-error">
          <p>{{ error }}</p>
          <button
            class="secondary-button"
            type="button"
            @click="fetchCreditData"
          >
            重试
          </button>
        </div>

        <!-- 信用信息 -->
        <template v-else>
          <div class="meter">
            <div
              class="meter-ring"
              :style="{ '--p': `${creditInfo.creditScore}%` }"
            ></div>
            <p>当前信用分数：{{ creditInfo.creditScore }} 分</p>
            <strong :style="{ color: role.color }">{{ role.text }}</strong>
          </div>

          <button
            class="secondary-button"
            type="button"
            @click="showHelp = !showHelp"
          >
            帮助说明
          </button>
          <div v-if="showHelp" class="help-box">
            优质用户：90 分以上，可参与纠纷投票；普通用户：60-90
            分；黑名单用户：60 分以下。 低于 80 分用户每天登录可恢复 1
            分，互评与高质量发布也可恢复信用分。
          </div>

          <h3 style="margin-top: 12px">信用记录</h3>
          <div v-if="records.length === 0" class="state-empty">
            <p>暂无信用变动记录</p>
          </div>
          <ul v-else class="records">
            <li
              v-for="item in records"
              :key="item.id"
              class="record-line"
              :class="{ positive: item.change.startsWith('+') }"
            >
              <span>{{ item.time }} · {{ item.title }}</span>
              <strong>{{ item.change }}</strong>
            </li>
          </ul>
        </template>
      </section>
    </section>
  </main>
</template>

<style scoped>
/* 状态提示 */
.state-loading,
.state-error,
.state-empty {
  text-align: center;
  padding: 30px 20px;
  color: var(--color-text);
}

.state-error {
  display: grid;
  gap: 12px;
}

/* 信用评分圆形 */
.meter {
  margin-top: 10px;
  display: grid;
  justify-items: center;
  gap: 6px;
}
.meter-ring {
  --c: var(--color-primary);
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: conic-gradient(var(--c) var(--p), var(--color-primary-soft) 0);
}

/* 帮助说明 */
.help-box {
  margin-top: 10px;
  border: 1px solid var(--line-default);
  border-radius: 12px;
  background: var(--bg-card);
  padding: 10px;
  color: var(--color-text);
}

/* 信用记录列表 */
.records {
  list-style: none;
  margin: 10px 0 0;
  padding: 0;
  display: grid;
  gap: 8px;
}
.record-line {
  border: 1px solid var(--line-default);
  border-radius: 12px;
  background: var(--bg-card);
  padding: 10px 12px;
  display: flex;
  justify-content: space-between;
  font-size: 0.9rem;
}
.record-line strong {
  font-weight: 700;
  color: var(--error);
}
.record-line.positive strong {
  color: var(--success);
}
</style>
