<template>
  <view class="page">
    <view class="hero">
      <view class="logo">圈</view>
      <text class="hero-title">校园圈</text>
      <text class="hero-sub">校园信息与活动交互平台</text>
      <text class="hero-version">v1.0.0 · uni-app 移动端</text>
    </view>

    <view class="content">
      <view class="card">
        <view class="section-title">项目简介</view>
        <text class="paragraph">
          校园圈是《前端全栈开发技术》期末项目，面向校园场景实现「内容互动 + 活动报名 + 消息通知」三条核心闭环：
          学生可以发布动态、点赞评论收藏、私信同学、报名活动并签到评价；教师可以发布活动、查看报名名单与签到统计；
          管理员可以审核内容、管理通知与用户。前后端与数据库均为真实实现。
        </text>
      </view>

      <view class="card">
        <view class="section-title">技术栈</view>
        <view class="stack-grid">
          <view v-for="item in stack" :key="item" class="stack-item">{{ item }}</view>
        </view>
      </view>

      <view class="card">
        <view class="section-title">角色与演示账号</view>
        <view v-for="item in accounts" :key="item.account" class="account-row">
          <view class="account-role">{{ item.role }}</view>
          <text class="account-name">{{ item.account }} / {{ item.password }}</text>
          <text class="account-desc">{{ item.desc }}</text>
        </view>
      </view>

      <view class="card">
        <view class="section-title">功能清单</view>
        <view v-for="(item, index) in features" :key="index" class="feature-row">
          <view class="feature-no">{{ index + 1 }}</view>
          <text class="feature-text">{{ item }}</text>
        </view>
      </view>

      <view class="card">
        <view class="section-title">运行环境</view>
        <view class="env-row"><text class="env-label">后端接口</text><text class="env-value">http://localhost:3100/api</text></view>
        <view class="env-row"><text class="env-label">H5 端口</text><text class="env-value">5181</text></view>
        <view class="env-row"><text class="env-label">数据库</text><text class="env-value">MySQL campus_community</text></view>
      </view>

      <view class="footer-line">《前端全栈开发技术》期末项目 · uni-app + Spring Boot + MySQL</view>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
const stack = ['uni-app 3.0', 'Vue 3.4', 'Vite 5.2', 'Pinia 2.1', 'Spring Boot 4.1.2', 'Java 17', 'Spring Data JPA', 'Spring Security', 'JWT', 'MySQL 8']
const accounts = [
  { role: '学生', account: '20240101', password: '123456', desc: '林晓雨' },
  { role: '教师', account: 'teacher', password: '123456', desc: '陈思远' },
  { role: '管理员', account: 'admin', password: '123456', desc: '平台管理员' }
]
const features = [
  '动态广场：发布图文动态、话题标签、九宫格图片、审核状态',
  '互动闭环：点赞、评论、回复、收藏、私信作者',
  '活动闭环：教师发布活动 → 学生报名 → 现场签到 → 评价',
  '消息触达：私信聊天、系统通知、未读红点与详情跳转',
  '个人中心：我的动态 / 报名 / 收藏 / 评价、编辑资料',
  '教师端：发布活动、报名名单、签到统计',
  '管理端：内容审核、通知与公告管理、用户管理'
]
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.hero {
  display: flex; flex-direction: column; align-items: center;
  padding: 60rpx 32rpx 50rpx;
  background: linear-gradient(135deg, #3b6ef6, #6f97ff);
  border-radius: 0 0 40rpx 40rpx;
}
.logo {
  width: 116rpx; height: 116rpx; border-radius: 34rpx;
  background-color: rgba(255, 255, 255, 0.24); color: #fff;
  font-size: 60rpx; font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.hero-title { margin-top: 20rpx; font-size: 42rpx; font-weight: 700; color: #fff; }
.hero-sub { margin-top: 8rpx; font-size: 24rpx; color: rgba(255, 255, 255, 0.82); }
.hero-version { margin-top: 12rpx; font-size: 21rpx; color: rgba(255, 255, 255, 0.65); }
.content { padding: 24rpx 24rpx 0; }
.card { background-color: #fff; border-radius: 24rpx; padding: 26rpx; margin-bottom: 20rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.section-title { font-size: 29rpx; font-weight: 700; color: #1f2430; margin-bottom: 14rpx; }
.paragraph { font-size: 25rpx; color: #5b6577; line-height: 1.8; }
.stack-grid { display: flex; flex-direction: row; flex-wrap: wrap; }
.stack-item { height: 52rpx; padding: 0 20rpx; margin: 0 12rpx 12rpx 0; border-radius: 26rpx; background-color: #eaf1ff; color: #3b6ef6; font-size: 22rpx; line-height: 52rpx; }
.account-row { display: flex; flex-direction: row; align-items: center; padding: 12rpx 0; border-bottom: 1rpx solid #f6f8fb; }
.account-row:last-child { border-bottom: none; }
.account-role { width: 110rpx; font-size: 23rpx; color: #3b6ef6; font-weight: 600; }
.account-name { flex: 1; font-size: 24rpx; color: #1f2430; font-family: 'Consolas', monospace; }
.account-desc { font-size: 21rpx; color: #9aa3b2; }
.feature-row { display: flex; flex-direction: row; align-items: flex-start; padding: 10rpx 0; }
.feature-no { width: 38rpx; height: 38rpx; border-radius: 10rpx; background-color: #eaf1ff; color: #3b6ef6; font-size: 19rpx; text-align: center; line-height: 38rpx; margin-right: 14rpx; flex-shrink: 0; }
.feature-text { flex: 1; font-size: 24rpx; color: #5b6577; line-height: 1.6; }
.env-row { display: flex; flex-direction: row; align-items: center; justify-content: space-between; padding: 12rpx 0; border-bottom: 1rpx solid #f6f8fb; }
.env-row:last-child { border-bottom: none; }
.env-label { font-size: 24rpx; color: #8a94a6; }
.env-value { font-size: 23rpx; color: #1f2430; font-family: 'Consolas', monospace; }
.footer-line { margin: 10rpx 0 20rpx; text-align: center; font-size: 21rpx; color: #b6bfcc; }
</style>
