/** 供 el-cascader 使用的简化省-市数据（可后续接高德等接口扩展） */
export type CityCascaderOption = {
  value: string
  label: string
  children?: CityCascaderOption[]
}

export const CITY_CASCADER_OPTIONS: CityCascaderOption[] = [
  {
    value: '北京市',
    label: '北京市',
    children: [{ value: '北京市', label: '北京市' }]
  },
  {
    value: '上海市',
    label: '上海市',
    children: [{ value: '上海市', label: '上海市' }]
  },
  {
    value: '天津市',
    label: '天津市',
    children: [{ value: '天津市', label: '天津市' }]
  },
  {
    value: '重庆市',
    label: '重庆市',
    children: [{ value: '重庆市', label: '重庆市' }]
  },
  {
    value: '广东省',
    label: '广东省',
    children: [
      { value: '广州市', label: '广州市' },
      { value: '深圳市', label: '深圳市' },
      { value: '珠海市', label: '珠海市' },
      { value: '佛山市', label: '佛山市' },
      { value: '东莞市', label: '东莞市' },
      { value: '中山市', label: '中山市' },
      { value: '惠州市', label: '惠州市' },
      { value: '汕头市', label: '汕头市' }
    ]
  },
  {
    value: '江苏省',
    label: '江苏省',
    children: [
      { value: '南京市', label: '南京市' },
      { value: '苏州市', label: '苏州市' },
      { value: '无锡市', label: '无锡市' },
      { value: '常州市', label: '常州市' },
      { value: '扬州市', label: '扬州市' }
    ]
  },
  {
    value: '浙江省',
    label: '浙江省',
    children: [
      { value: '杭州市', label: '杭州市' },
      { value: '宁波市', label: '宁波市' },
      { value: '温州市', label: '温州市' },
      { value: '嘉兴市', label: '嘉兴市' },
      { value: '湖州市', label: '湖州市' }
    ]
  },
  {
    value: '四川省',
    label: '四川省',
    children: [
      { value: '成都市', label: '成都市' },
      { value: '绵阳市', label: '绵阳市' },
      { value: '乐山市', label: '乐山市' },
      { value: '宜宾市', label: '宜宾市' }
    ]
  },
  {
    value: '湖北省',
    label: '湖北省',
    children: [
      { value: '武汉市', label: '武汉市' },
      { value: '宜昌市', label: '宜昌市' },
      { value: '襄阳市', label: '襄阳市' }
    ]
  },
  {
    value: '陕西省',
    label: '陕西省',
    children: [
      { value: '西安市', label: '西安市' },
      { value: '咸阳市', label: '咸阳市' }
    ]
  },
  {
    value: '福建省',
    label: '福建省',
    children: [
      { value: '福州市', label: '福州市' },
      { value: '厦门市', label: '厦门市' },
      { value: '泉州市', label: '泉州市' }
    ]
  },
  {
    value: '山东省',
    label: '山东省',
    children: [
      { value: '济南市', label: '济南市' },
      { value: '青岛市', label: '青岛市' },
      { value: '烟台市', label: '烟台市' }
    ]
  },
  {
    value: '辽宁省',
    label: '辽宁省',
    children: [
      { value: '沈阳市', label: '沈阳市' },
      { value: '大连市', label: '大连市' }
    ]
  }
]

/** 根据已保存的城市名还原级联路径，便于 el-cascader 回显 */
export function findCityCascaderPath(cityName: string | null | undefined): string[] | null {
  if (!cityName || !cityName.trim()) return null
  const target = cityName.trim()
  for (const prov of CITY_CASCADER_OPTIONS) {
    const kids = prov.children
    if (!kids?.length) {
      if (prov.value === target || prov.label === target) return [prov.value]
      continue
    }
    for (const c of kids) {
      if (c.value === target || c.label === target) return [prov.value, c.value]
    }
  }
  return null
}
