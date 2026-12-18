/* ============================================================
   data.js — 数据字典、示例数据、持久化
   ============================================================ */

const STORAGE_KEY = 'sz_reservoir_bio_v1';

/* ---------- 深圳水库名录（示例） ---------- */
const RESERVOIRS = [
  { id: 'sz',    name: '深圳水库',   basin: '深圳河流域' },
  { id: 'xl',    name: '西丽水库',   basin: '深圳湾流域' },
  { id: 'tg',    name: '铁岗水库',   basin: '珠江口流域' },
  { id: 'sy',    name: '石岩水库',   basin: '珠江口流域' },
  { id: 'ml',    name: '梅林水库',   basin: '深圳河流域' },
  { id: 'qlj',   name: '清林径水库', basin: '龙岗河流域' },
  { id: 'lt',    name: '罗田水库',   basin: '茅洲河流域' },
  { id: 'gm',    name: '公明水库',   basin: '茅洲河流域' },
  { id: 'zkt',   name: '三洲田水库', basin: '盐田河流域' },
  { id: 'gk',    name: '甘坑水库',   basin: '龙岗河流域' },
  { id: 'zq',    name: '正坑水库',   basin: '深圳湾流域' },
  { id: 'hx',    name: '横坑水库',   basin: '坪山河流域' },
];

const PERIODS = ['丰水期', '枯水期'];
const SITES = ['库心 S1', '库湾 S2', '坝前 S3', '入库口 S4'];

/* ---------- 六类数据元信息 ---------- */
const COMMON_COLS = [
  { key: 'sampleDate', label: '采样日期', type: 'date' },
  { key: 'basin',      label: '所属流域', type: 'text' },
  { key: 'period',     label: '水期',     type: 'period' },
  { key: 'site',       label: '点位',     type: 'text' },
  { key: 'seq',        label: '序号',     type: 'num' },
];

const BIO_COLS = [
  { key: 'order',        label: '目',           type: 'text' },
  { key: 'family',       label: '科',           type: 'text' },
  { key: 'genus',        label: '属',           type: 'text' },
  { key: 'species',      label: '种',           type: 'text' },
  { key: 'latin',        label: '拉丁文名',     type: 'text' },
  { key: 'count',        label: '数量（尾）',   type: 'num' },
  { key: 'biomass',      label: '生物量(g)',    type: 'num' },
  { key: 'totalCount',   label: '总数量（尾）', type: 'num' },
  { key: 'totalBiomass', label: '总生物量(g)',  type: 'num' },
];

const CATEGORY_META = {
  phytoplankton: {
    label: '浮游植物', icon: 'i-algae',
    columns: [...COMMON_COLS, ...BIO_COLS],
  },
  zooplankton: {
    label: '浮游动物', icon: 'i-water',
    columns: [...COMMON_COLS, ...BIO_COLS],
  },
  fish: {
    label: '鱼类', icon: 'i-fish',
    columns: [...COMMON_COLS, ...BIO_COLS],
  },
  water: {
    label: '水质', icon: 'i-drop',
    columns: [
      ...COMMON_COLS,
      { key: 'item',       label: '监测指标',   type: 'text' },
      { key: 'value',      label: '检测值',     type: 'num' },
      { key: 'unit',       label: '单位',       type: 'text' },
      { key: 'grade',      label: '水质类别',   type: 'text' },
      { key: 'compliance', label: '达标情况',   type: 'text' },
    ],
  },
  littoral: {
    label: '湖库岸带', icon: 'i-leaf',
    columns: [
      ...COMMON_COLS,
      { key: 'zoneType',     label: '岸带类型',       type: 'text' },
      { key: 'width',        label: '岸带宽度(m)',    type: 'num' },
      { key: 'coverage',     label: '植被覆盖度(%)',  type: 'num' },
      { key: 'dominant',     label: '优势植物',       type: 'text' },
      { key: 'disturbance',  label: '人为干扰程度',   type: 'text' },
    ],
  },
  buffer: {
    label: '缓冲带面积', icon: 'i-chart',
    columns: [
      ...COMMON_COLS,
      { key: 'bufferType', label: '缓冲带类型',     type: 'text' },
      { key: 'area',       label: '面积(km²)',      type: 'num' },
      { key: 'ratio',      label: '占库周比例(%)',  type: 'num' },
      { key: 'landUse',    label: '主要土地利用',   type: 'text' },
      { key: 'source',     label: '数据来源',       type: 'text' },
    ],
  },
};

const CATEGORY_IDS = Object.keys(CATEGORY_META);

/* ---------- 物种/指标样本池 ---------- */
const POOLS = {
  phytoplankton: [
    ['硅藻门','舟形藻科','舟形藻属','舟形藻','Navicula sp.'],
    ['硅藻门','小环藻科','小环藻属','小环藻','Cyclotella sp.'],
    ['绿藻门','栅藻科','栅藻属','斜生栅藻','Scenedesmus obliquus'],
    ['蓝藻门','微囊藻科','微囊藻属','铜绿微囊藻','Microcystis aeruginosa'],
    ['硅藻门','针杆藻科','针杆藻属','针杆藻','Synedra sp.'],
    ['裸藻门','裸藻科','裸藻属','裸藻','Euglena sp.'],
    ['绿藻门','衣藻科','衣藻属','衣藻','Chlamydomonas sp.'],
  ],
  zooplankton: [
    ['轮虫门','臂尾轮虫科','臂尾轮虫属','萼花臂尾轮虫','Brachionus calyciflorus'],
    ['轮虫门','晶囊轮虫科','晶囊轮虫属','晶囊轮虫','Asplanchna sp.'],
    ['枝角目','溞科','溞属','大型溞','Daphnia magna'],
    ['枝角目','溞科','网纹溞属','网纹溞','Ceriodaphnia sp.'],
    ['桡足目','剑水蚤科','剑水蚤属','剑水蚤','Cyclops sp.'],
    ['桡足目','镖水蚤科','镖水蚤属','镖水蚤','Diaptomus sp.'],
  ],
  fish: [
    ['鲤形目','鲤科','鲫属','鲫鱼','Carassius auratus'],
    ['鲤形目','鲤科','鲤属','鲤鱼','Cyprinus carpio'],
    ['鲈形目','丽鱼科','罗非鱼属','尼罗罗非鱼','Oreochromis niloticus'],
    ['鲤形目','鲤科','鲢属','鲢鱼','Hypophthalmichthys molitrix'],
    ['鲤形目','鲤科','鳙属','鳙鱼','Aristichthys nobilis'],
    ['鲶形目','鲶科','鲶属','鲶鱼','Silurus asotus'],
  ],
};

/* ---------- 确定性伪随机 ---------- */
let _seed = 20240517;
function rnd() { _seed = (_seed * 1664525 + 1013904223) % 4294967296; return _seed / 4294967296; }
const pick = (arr) => arr[Math.floor(rnd() * arr.length)];
const rint = (min, max) => Math.floor(rnd() * (max - min + 1)) + min;
const rfloat = (min, max, d = 1) => +(min + rnd() * (max - min)).toFixed(d);

function dateFor(year, period, i) {
  const month = period === '丰水期' ? (6 + (i % 3)) : (12 - (i % 2));
  const m = month > 12 ? month - 12 : month;
  const day = rint(3, 26);
  return `${year}-${String(m).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

function makeRecord(res, cat, year, period, idx) {
  const col = CATEGORY_META[cat].columns;
  const rec = {
    id: `${res.id}-${cat}-${year}-${period}-${idx}`,
    reservoirId: res.id,
    category: cat,
    year,
    period,
    _demo: true,
  };
  col.forEach(c => {
    switch (c.key) {
      case 'sampleDate': rec.sampleDate = dateFor(year, period, idx); break;
      case 'basin':      rec.basin = res.basin; break;
      case 'period':     rec.period = period; break;
      case 'site':       rec.site = SITES[idx % SITES.length]; break;
      case 'seq':        rec.seq = idx + 1; break;
      case 'order': {
        const p = pick(POOLS[cat]);
        rec.order = p[0]; rec.family = p[1]; rec.genus = p[2]; rec.species = p[3]; rec.latin = p[4];
        break;
      }
      case 'family': case 'genus': case 'species': case 'latin': break;
      case 'count':       rec.count = rint(2, 980); break;
      case 'biomass':     rec.biomass = rfloat(0.01, 12, 2); break;
      case 'totalCount':  rec.totalCount = rec.count * rint(2, 8); break;
      case 'totalBiomass':rec.totalBiomass = rfloat(1, 60, 2); break;
      case 'item': {
        const items = [['水温','℃'],['pH','—'],['溶解氧','mg/L'],['化学需氧量','mg/L'],['氨氮','mg/L'],['总磷','mg/L'],['透明度','m']];
        const it = pick(items); rec.item = it[0]; rec.unit = it[1]; break;
      }
      case 'value': {
        const base = { '水温':[18,31], 'pH':[6.8,8.6], '溶解氧':[5.2,9.4], '化学需氧量':[2,14], '氨氮':[0.02,0.9], '总磷':[0.01,0.15], '透明度':[0.6,2.8] };
        const r = base[rec.item] || [0, 10]; rec.value = rfloat(r[0], r[1], 2); break;
      }
      case 'unit': break;
      case 'grade':      rec.grade = pick(['Ⅰ类','Ⅱ类','Ⅲ类','Ⅳ类']); break;
      case 'compliance': rec.compliance = pick(['达标','达标','达标','超标']); break;
      case 'zoneType':   rec.zoneType = pick(['自然岸带','人工硬化岸带','生态护坡']); break;
      case 'width':      rec.width = rint(2, 35); break;
      case 'coverage':   rec.coverage = rint(15, 92); break;
      case 'dominant':   rec.dominant = pick(['狗牙根','香根草','芦苇','狗尾草','白茅']); break;
      case 'disturbance':rec.disturbance = pick(['低','中','高']); break;
      case 'bufferType': rec.bufferType = pick(['林地缓冲带','草地缓冲带','湿地缓冲带']); break;
      case 'area':       rec.area = rfloat(0.2, 8.6, 2); break;
      case 'ratio':      rec.ratio = rint(8, 65); break;
      case 'landUse':    rec.landUse = pick(['林地','草地','农田','建设用地']); break;
      case 'source':     rec.source = pick(['遥感解译','现场测绘','历史资料']); break;
      default:           rec[c.key] = '';
    }
  });
  return rec;
}

function generateDemoData() {
  _seed = 20240517;
  const records = [];
  const years = [2019, 2020, 2021, 2022, 2023, 2024, 2025];
  RESERVOIRS.forEach(res => {
    CATEGORY_IDS.forEach(cat => {
      years.forEach(year => {
        PERIODS.forEach(period => {
          const n = rint(2, 4);
          for (let i = 0; i < n; i++) records.push(makeRecord(res, cat, year, period, i));
        });
      });
    });
  });
  return records;
}

/* ---------- 持久化 ---------- */
function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && Array.isArray(parsed.records)) return parsed;
    }
  } catch (e) { console.warn('读取本地数据失败', e); }
  return { records: generateDemoData(), isDemo: true, version: 1 };
}

function saveState(state) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    return true;
  } catch (e) { console.warn('保存本地数据失败', e); return false; }
}
