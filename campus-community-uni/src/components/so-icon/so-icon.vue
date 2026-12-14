<template>
  <text class="so-icon" :style="styleObj" @click="handleClick">{{ unicode }}</text>
</template>

<script>
/**
 * 图标组件（自研，替代 uni-ui 的 uni-icons）
 *
 * 背景：本项目使用 uni-app CLI + Vite 工程，uni-icons 组件内部的
 * APP-NVUE 条件编译代码在 H5 下不会被剔除，运行时会报 `weex is not defined`。
 * 因此这里只保留「字体图标」这一条渲染路径，字体以 base64 内联，
 * H5 与微信小程序都能正常显示，不依赖任何平台专有代码。
 */
import { fontData } from './iconfont.js'

export default {
  name: 'SoIcon',
  emits: ['click'],
  props: {
    type: { type: String, default: '' },
    size: { type: [Number, String], default: 16 },
    color: { type: String, default: '#333333' }
  },
  computed: {
    unicode() {
      const hit = fontData.find((item) => item.font_class === this.type)
      return hit ? hit.unicode : ''
    },
    styleObj() {
      const raw = this.size
      const size = /^\d+(\.\d+)?$/.test(String(raw)) ? raw + 'px' : raw
      return {
        color: this.color,
        fontSize: size,
        lineHeight: size
      }
    }
  },
  methods: {
    handleClick(event) {
      this.$emit('click', event)
    }
  }
}
</script>

<style>
.so-icon {
  font-family: 'soicon';
  font-style: normal;
  text-align: center;
  display: inline-block;
  vertical-align: middle;
  /* 关闭系统字体回退造成的首帧闪烁 */
  font-display: block;
}
</style>
