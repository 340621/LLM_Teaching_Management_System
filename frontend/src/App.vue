<script setup>
// No script needed
</script>

<template>
  <router-view />
</template>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  background-color: #f5f7fa;
  color: #303133;
  width: 100%;
  overflow-x: hidden;
}

#app {
  height: 100vh;
  width: 100%;
  max-width: none;
  margin: 0;
  padding: 0;
}
</style>
