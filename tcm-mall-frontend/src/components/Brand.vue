<template>
  <router-link class="row brand serif" to="/">
    <img :src="'/seal.svg'" width="44" alt="" />
    本草济世
  </router-link>
</template>
<style scoped>
.brand {
  color: inherit;
  font-size: 23px;
  letter-spacing: 0.12em;
  white-space: nowrap;
  font-weight: 700;
}
@media (max-width: 720px) {
  .brand {
    font-size: 18px;
  }
  .brand img {
    width: 34px;
  }
}
</style>
