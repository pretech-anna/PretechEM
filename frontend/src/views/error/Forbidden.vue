<template>
  <div class="error-page">
    <h1>403</h1>
    <p>没有权限访问该页面</p>
    <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
  </div>
</template>

<style scoped>
.error-page { display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 60vh; gap: 12px; }
h1 { font-size: 64px; margin: 0; color: var(--c-blue); font-family: var(--font-display); }
p { color: var(--ink-500); margin: 0 0 12px; }
</style>
