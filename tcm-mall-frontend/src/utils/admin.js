import { ref, onMounted } from 'vue'
export function usePage(fetchPage, filters = ref({})) {
  const rows = ref([]),
    page = ref(1),
    total = ref(0),
    loading = ref(false)
  let version = 0
  async function load(number = page.value) {
    const current = ++version
    loading.value = true
    try {
      const result = await fetchPage({ ...filters.value, pageNum: number, pageSize: 10 })
      if (current !== version) return
      if (!result.list.length && number > 1) return await load(number - 1)
      page.value = number
      rows.value = result.list
      total.value = result.total
    } finally {
      if (current === version) loading.value = false
    }
  }
  onMounted(() => load())
  return { rows, page, total, load, loading }
}
export function permissionTree(list) {
  const nodes = new Map(list.map((p) => [p.id, { ...p, children: [] }]))
  const roots = []
  for (const node of nodes.values()) {
    const parent = nodes.get(node.parentId)
    if (parent) parent.children.push(node)
    else roots.push(node)
  }
  return roots
}
