<script setup>
import { onMounted, ref, watch } from "vue";
import PageLayout from "../components/PageLayout.vue";
import { useCredit } from "../composables/useCredit";

const {
  loading,
  error,
  creditInfo,
  records,
  scorePercent,
  gaugeColor,
  nextLevel,
  levelTag,
  progressSegments,
  fetchCreditData,
} = useCredit();

const showHelp = ref(false);
const displayScore = ref(0);
let animFrame = null;

function animateScore(target) {
  cancelAnimationFrame(animFrame);
  const start = displayScore.value;
  const diff = target - start;
  if (diff === 0) return;
  const duration = 800;
  const startTime = performance.now();

  function step(now) {
    const elapsed = now - startTime;
    const progress = Math.min(elapsed / duration, 1);
    const eased = 1 - Math.pow(1 - progress, 3);
    displayScore.value = Math.round((start + diff * eased) * 10) / 10;
    if (progress < 1) {
      animFrame = requestAnimationFrame(step);
    }
  }
  animFrame = requestAnimationFrame(step);
}

watch(() => creditInfo.value.creditScore, animateScore, { immediate: true });

onMounted(() => {
  fetchCreditData();
});

/** 圆环周长 */
const R = 70;
const circumference = 2 * Math.PI * R;
const dashOffset = (p) => circumference * (1 - p / 100);
</script>

<template>
  <PageLayout to="/home">
    <section class="design-shell">
      <!-- 加载 / 错误 -->
      <div v-if="loading" class="glass-card state-msg">加载中...</div>
      <div v-else-if="error" class="glass-card state-msg error">
        <p>{{ error }}</p>
        <button class="btn-retry" @click="fetchCreditData">重试</button>
      </div>

      <template v-else>
        <!-- ====== 仪表盘 & 进度条 ====== -->
        <div class="top-row">
          <div class="glass-card dashboard-card">
            <h1 class="design-title">信用中心</h1>
            <div class="dashboard-body">
            <div class="gauge-wrap">
              <svg class="gauge-svg" viewBox="0 0 156 156">
                <defs>
                  <filter id="creditGlow">
                    <feGaussianBlur stdDeviation="3.5" result="blur" />
                    <feMerge>
                      <feMergeNode in="blur" />
                      <feMergeNode in="SourceGraphic" />
                    </feMerge>
                  </filter>
                </defs>
                <circle
                  class="gauge-bg"
                  cx="78" cy="78" :r="R"
                  fill="none" stroke="var(--line-default)" stroke-width="12"
                />
                <circle
                  class="gauge-fill"
                  cx="78" cy="78" :r="R"
                  fill="none"
                  :stroke="gaugeColor"
                  stroke-width="12"
                  stroke-linecap="round"
                  :stroke-dasharray="circumference"
                  :stroke-dashoffset="dashOffset(scorePercent)"
                  filter="url(#creditGlow)"
                />
                <text x="78" y="74" text-anchor="middle" class="gauge-score">
                  {{ displayScore }}
                </text>
                <text x="78" y="96" text-anchor="middle" class="gauge-label">
                  信用分
                </text>
              </svg>
            </div>

            <div class="dashboard-info">
              <span class="level-tag" :style="{ background: levelTag.bg, color: levelTag.color }">
                {{ levelTag.text }}用户
              </span>

              <div class="next-level" v-if="nextLevel.remain > 0">
                距<span class="next-level-target" :style="{ color: nextLevel.color }">{{ nextLevel.name }}</span>还差
                <strong :style="{ color: nextLevel.color }">{{ nextLevel.remain }}</strong> 分
              </div>
              <div class="next-level done" v-else>已到达最高等级</div>

              <div v-if="creditInfo.violationCount > 0" class="violation-pill warn">
                {{ creditInfo.violationCount }} 次违规记录
              </div>
              <div v-else class="violation-pill clean">无违规记录</div>
            </div>
            </div>
            <!-- end dashboard-body -->
          </div>

          <div class="glass-card progress-card">
            <h3 class="card-label">信用等级</h3>
            <div class="progress-bar">
              <div
                v-for="seg in progressSegments"
                :key="seg.label"
                class="progress-seg"
                :style="{ background: seg.color, flex: seg.range[1] - seg.range[0] }"
              >
                <span class="seg-label">{{ seg.label }}</span>
              </div>
              <div class="progress-marker" :style="{ left: scorePercent + '%' }">
                <div class="marker-dot" :style="{ background: gaugeColor }"></div>
                <span class="marker-val" :style="{ color: gaugeColor }">{{ scorePercent }}</span>
              </div>
            </div>
            <div class="progress-labels">
              <span class="pl-label" style="left: 0%">0</span>
              <span class="pl-label" style="left: 60%">60</span>
              <span class="pl-label" style="left: 90%">90</span>
              <span class="pl-label" style="left: 100%">100</span>
            </div>
            <div class="level-legend">
              <span v-for="seg in progressSegments" :key="seg.label" class="legend-item">
                <span class="legend-dot" :style="{ background: seg.color }"></span>
                {{ seg.label }}：{{ seg.range[0] }}-{{ seg.range[1] }}分
              </span>
            </div>
          </div>
        </div>

        <!-- ====== 信用记录 ====== -->
        <div class="glass-card records-card">
          <div class="records-header">
            <h3 class="card-label">信用记录</h3>
            <button class="help-toggle" @click="showHelp = !showHelp">
              {{ showHelp ? '收起说明' : '帮助说明' }}
            </button>
          </div>

          <div v-if="showHelp" class="help-panel">
            <div class="help-item">
              <span class="help-dot" style="background:#22c55e"></span>
              90分以上：优质用户，可参与纠纷投票
            </div>
            <div class="help-item">
              <span class="help-dot" style="background:#3b82f6"></span>
              60-90分：普通用户，正常使用平台功能
            </div>
            <div class="help-item">
              <span class="help-dot" style="background:#ef4444"></span>
              60分以下：受限用户，部分功能受限
            </div>
            <div class="help-item">
              <span class="help-dot" style="background:#f59e0b"></span>
              低于80分每日登录恢复1分，互评与高质量发布可恢复信用分
            </div>
          </div>

          <div v-if="records.length === 0" class="state-empty">暂无信用变动记录</div>

          <div v-else class="timeline">
            <div
              v-for="(item, i) in records"
              :key="item.id"
              class="tl-item"
            >
              <div class="tl-line">
                <span class="tl-dot" :class="{ pos: item.positive, neg: !item.positive }">
                  {{ item.icon }}
                </span>
                <div v-if="i < records.length - 1" class="tl-connector"></div>
              </div>
              <div class="tl-body">
                <div class="tl-top">
                  <span class="tl-title">{{ item.title }}</span>
                  <span class="tl-time">{{ item.time }}</span>
                </div>
                <span class="tl-delta" :class="{ pos: item.positive, neg: !item.positive }">
                  {{ item.change }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </template>
    </section>
  </PageLayout>
</template>

<style scoped>
/* ====== 全局布局 ====== */
.design-shell {
  display: flex;
  flex-direction: column;
  gap: 20px;
  width: 100%;
}

.design-title {
  margin: 0;
  font-size: 1.8rem;
  font-weight: 700;
  color: var(--color-heading);
}

/* ====== 通用卡片 ====== */
.glass-card {
  background: var(--surface-card-translucent);
  border: 1px solid var(--color-border);
  border-radius: 24px;
  padding: 28px 32px;
}

.card-label {
  margin: 0 0 16px;
  font-size: 1rem;
  font-weight: 700;
  color: var(--color-heading);
}

/* ====== 状态提示 ====== */
.state-msg {
  text-align: center;
  padding: 40px 20px;
  color: var(--color-text-soft);
}
.state-msg.error {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}
.state-empty {
  text-align: center;
  padding: 32px 20px;
  color: var(--color-text-soft);
  font-size: 0.9rem;
}
.btn-retry {
  padding: 8px 20px;
  border: 1px solid var(--color-primary);
  border-radius: 8px;
  background: transparent;
  color: var(--color-primary);
  font-weight: 600;
  cursor: pointer;
}
.btn-retry:hover {
  background: var(--color-primary-soft);
}

/* ====== 顶部两栏 ====== */
.top-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

/* ====== 仪表盘卡片 ====== */
.dashboard-card {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.dashboard-body {
  display: flex;
  align-items: center;
  gap: 32px;
}

.gauge-wrap {
  flex-shrink: 0;
}
.gauge-svg {
  width: 170px;
  height: 170px;
}

.gauge-bg {
  opacity: 0.25;
}
.gauge-fill {
  transition: stroke-dashoffset 1s ease, stroke 0.5s;
  transform: rotate(-90deg);
  transform-origin: 50% 50%;
}
.gauge-score {
  font-size: 36px;
  font-weight: 800;
  fill: var(--color-heading);
}
.gauge-label {
  font-size: 14px;
  fill: var(--color-text-soft);
}

.dashboard-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;
}

.level-tag {
  display: inline-block;
  align-self: flex-start;
  padding: 6px 18px;
  border-radius: 99px;
  font-size: 0.95rem;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.next-level {
  font-size: 0.9rem;
  color: var(--color-text-soft);
  line-height: 1.5;
}
.next-level.done {
  color: #22c55e;
  font-weight: 600;
}
.next-level-target {
  font-weight: 700;
}

.violation-pill {
  align-self: flex-start;
  padding: 4px 12px;
  border-radius: 99px;
  font-size: 0.78rem;
  font-weight: 600;
}
.violation-pill.warn {
  background: #fef2f2;
  color: #dc2626;
  border: 1px solid #fecaca;
}
.violation-pill.clean {
  background: #f0fdf4;
  color: #16a34a;
  border: 1px solid #bbf7d0;
}

/* ====== 分段进度条 ====== */
.progress-bar {
  position: relative;
  display: flex;
  height: 28px;
  border-radius: 14px;
  overflow: hidden;
  margin-bottom: 6px;
}

.progress-seg {
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0.35;
  transition: opacity 0.3s;
}

.seg-label {
  font-size: 0.65rem;
  color: #fff;
  font-weight: 700;
  text-shadow: 0 1px 2px rgba(0,0,0,.3);
}

.progress-marker {
  position: absolute;
  top: -6px;
  transform: translateX(-50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  transition: left 0.8s cubic-bezier(0.4, 0, 0.2, 1);
}

.marker-dot {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 3px solid #fff;
  box-shadow: 0 2px 8px rgba(0,0,0,.18);
}

.marker-val {
  margin-top: 4px;
  font-size: 0.75rem;
  font-weight: 800;
}

.progress-labels {
  position: relative;
  height: 22px;
  font-size: 0.7rem;
  color: var(--color-text-dim);
  margin-bottom: 16px;
}

.pl-label {
  position: absolute;
  transform: translateX(-50%);
}

.level-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}
.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 0.78rem;
  color: var(--color-text-soft);
}
.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

/* ====== 信用记录 ====== */
.records-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.help-toggle {
  padding: 4px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--bg-soft);
  font-size: 0.8rem;
  color: var(--color-text-soft);
  cursor: pointer;
  transition: all 0.2s;
}
.help-toggle:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.help-panel {
  margin: 12px 0 20px;
  padding: 16px 20px;
  background: var(--bg-soft);
  border-radius: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.help-item {
  font-size: 0.82rem;
  color: var(--color-text-soft);
  line-height: 1.5;
  display: flex;
  align-items: flex-start;
  gap: 8px;
}
.help-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 5px;
}

/* 时间线 */
.timeline {
  margin-top: 8px;
}

.tl-item {
  display: flex;
  gap: 14px;
}

.tl-line {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
  width: 28px;
}

.tl-dot {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.75rem;
  background: var(--bg-soft);
  border: 2px solid var(--color-border);
  z-index: 1;
  transition: all 0.3s;
}
.tl-dot.pos {
  border-color: #bbf7d0;
  background: #f0fdf4;
}
.tl-dot.neg {
  border-color: #fecaca;
  background: #fef2f2;
}

.tl-connector {
  width: 2px;
  flex: 1;
  min-height: 20px;
  background: var(--color-border);
  margin: 4px 0;
}

.tl-body {
  flex: 1;
  padding: 4px 0 16px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
}
.tl-top {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.tl-title {
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--color-text);
}
.tl-time {
  font-size: 0.72rem;
  color: var(--color-text-dim);
}

.tl-delta {
  font-weight: 700;
  font-size: 0.9rem;
  white-space: nowrap;
}
.tl-delta.pos { color: #16a34a; }
.tl-delta.neg { color: #dc2626; }

/* ====== 响应式 ====== */
@media (max-width: 640px) {
  .glass-card {
    padding: 20px;
  }
  .top-row {
    grid-template-columns: 1fr;
  }
  .dashboard-body {
    flex-direction: column;
    text-align: center;
    gap: 20px;
  }
  .dashboard-info {
    align-items: center;
  }
  .level-tag,
  .violation-pill {
    align-self: center;
  }
  .gauge-svg {
    width: 140px;
    height: 140px;
  }
  .gauge-score {
    font-size: 28px;
  }
  .design-title {
    font-size: 1.5rem;
  }
}
</style>
