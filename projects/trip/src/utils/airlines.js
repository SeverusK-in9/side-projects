// 항공사 목록 (항공편 입력칸의 자동완성에 써요)
// code는 편명 앞에 붙는 2글자 코드(IATA)예요. 예: 대한항공 KE → KE701

const A = (code, name, en) => ({ code, name, en })

export const AIRLINES = [
  // ===== 한국 =====
  A('KE', '대한항공', 'korean air'),
  A('OZ', '아시아나항공', 'asiana'),
  A('7C', '제주항공', 'jeju air'),
  A('LJ', '진에어', 'jin air'),
  A('TW', '티웨이항공', 'tway'),
  A('BX', '에어부산', 'air busan'),
  A('RS', '에어서울', 'air seoul'),
  A('ZE', '이스타항공', 'eastar jet'),
  A('YP', '에어프레미아', 'air premia'),
  A('RF', '에어로케이', 'aero k'),

  // ===== 일본 =====
  A('JL', '일본항공', 'japan airlines jal'),
  A('NH', '전일본공수 (ANA)', 'all nippon ana'),
  A('MM', '피치항공', 'peach'),
  A('GK', '젯스타 재팬', 'jetstar japan'),

  // ===== 중화권 =====
  A('CA', '중국국제항공', 'air china'),
  A('MU', '중국동방항공', 'china eastern'),
  A('CZ', '중국남방항공', 'china southern'),
  A('SC', '산둥항공', 'shandong'),
  A('CX', '캐세이퍼시픽', 'cathay pacific'),
  A('UO', '홍콩익스프레스', 'hk express'),
  A('HX', '홍콩항공', 'hong kong airlines'),
  A('NX', '마카오항공', 'air macau'),
  A('BR', '에바항공', 'eva air'),
  A('CI', '중화항공', 'china airlines'),
  A('JX', '스타럭스항공', 'starlux'),
  A('IT', '타이거에어 타이완', 'tigerair taiwan'),

  // ===== 동남아 =====
  A('VN', '베트남항공', 'vietnam airlines'),
  A('VJ', '비엣젯항공', 'vietjet'),
  A('QH', '뱀부항공', 'bamboo'),
  A('TG', '타이항공', 'thai airways'),
  A('XJ', '타이 에어아시아 엑스', 'thai airasia x'),
  A('SQ', '싱가포르항공', 'singapore airlines'),
  A('TR', '스쿠트', 'scoot'),
  A('PR', '필리핀항공', 'philippine airlines'),
  A('5J', '세부퍼시픽', 'cebu pacific'),
  A('Z2', '필리핀 에어아시아', 'philippines airasia'),
  A('MH', '말레이시아항공', 'malaysia airlines'),
  A('D7', '에어아시아 엑스', 'airasia x'),
  A('GA', '가루다인도네시아', 'garuda indonesia'),

  // ===== 미주 · 대양주 · 유럽 · 중동 =====
  A('UA', '유나이티드항공', 'united'),
  A('DL', '델타항공', 'delta'),
  A('AA', '아메리칸항공', 'american'),
  A('HA', '하와이안항공', 'hawaiian'),
  A('QF', '콴타스항공', 'qantas'),
  A('AF', '에어프랑스', 'air france'),
  A('KL', 'KLM 네덜란드항공', 'klm'),
  A('LH', '루프트한자', 'lufthansa'),
  A('BA', '영국항공', 'british airways'),
  A('AY', '핀에어', 'finnair'),
  A('LO', 'LOT 폴란드항공', 'lot polish'),
  A('TK', '터키항공', 'turkish'),
  A('EK', '에미레이트항공', 'emirates'),
  A('QR', '카타르항공', 'qatar'),
]

// 입력한 글자로 항공사 찾기: 한글 이름 · 영문 · 코드 (SuggestInput 항목 모양으로 돌려줘요)
export function suggestAirlines(query, limit = 8) {
  const q = query.trim().toLowerCase()
  if (!q) return []
  const hit = (a) =>
    a.name.toLowerCase().includes(q) || a.en.includes(q) || a.code.toLowerCase() === q
  const starts = (a) => (a.name.startsWith(q) || a.en.startsWith(q) ? 0 : 1)
  return AIRLINES.filter(hit)
    .sort((a, b) => starts(a) - starts(b))
    .slice(0, limit)
    .map((a) => ({ key: a.code, label: a.name, tag: a.code, value: a.name, airline: a }))
}
