// 도시 · 공항 목록 (새 여행 입력칸의 자동완성에 써요)
// 외부 API 없이 앱 안에 넣어둔 목록이라 키도 필요 없고 오프라인에서도 동작해요.
// 항목: { name: 한글 이름, en: 영문(검색용), country, cur: 통화 코드(없으면 통화는 안 바꿈), airports }
// airports의 첫 번째가 기본으로 채워지는 공항이에요.

const C = (name, en, country, cur, ...airports) => ({
  name,
  en,
  country,
  cur,
  airports: airports.map(([code, label]) => ({ code, name: label })),
})

export const CITIES = [
  // ===== 일본 =====
  C('도쿄', 'tokyo', '일본', 'JPY', ['NRT', '나리타'], ['HND', '하네다']),
  C('오사카', 'osaka', '일본', 'JPY', ['KIX', '간사이'], ['ITM', '이타미']),
  C('교토', 'kyoto', '일본', 'JPY', ['KIX', '간사이'], ['ITM', '이타미']),
  C('고베', 'kobe', '일본', 'JPY', ['UKB', '고베'], ['KIX', '간사이']),
  C('후쿠오카', 'fukuoka', '일본', 'JPY', ['FUK', '후쿠오카']),
  C('기타큐슈', 'kitakyushu', '일본', 'JPY', ['KKJ', '기타큐슈']),
  C('벳푸 · 유후인', 'beppu yufuin oita', '일본', 'JPY', ['OIT', '오이타'], ['FUK', '후쿠오카']),
  C('구마모토', 'kumamoto', '일본', 'JPY', ['KMJ', '구마모토']),
  C('나가사키', 'nagasaki', '일본', 'JPY', ['NGS', '나가사키']),
  C('가고시마', 'kagoshima', '일본', 'JPY', ['KOJ', '가고시마']),
  C('미야자키', 'miyazaki', '일본', 'JPY', ['KMI', '미야자키']),
  C('삿포로', 'sapporo', '일본', 'JPY', ['CTS', '신치토세']),
  C('하코다테', 'hakodate', '일본', 'JPY', ['HKD', '하코다테']),
  C('아사히카와', 'asahikawa', '일본', 'JPY', ['AKJ', '아사히카와']),
  C('오키나와', 'okinawa naha', '일본', 'JPY', ['OKA', '나하']),
  C('나고야', 'nagoya', '일본', 'JPY', ['NGO', '주부']),
  C('시즈오카', 'shizuoka', '일본', 'JPY', ['FSZ', '시즈오카']),
  C('센다이', 'sendai', '일본', 'JPY', ['SDJ', '센다이']),
  C('히로시마', 'hiroshima', '일본', 'JPY', ['HIJ', '히로시마']),
  C('마쓰야마', 'matsuyama', '일본', 'JPY', ['MYJ', '마쓰야마']),
  C('다카마쓰', 'takamatsu', '일본', 'JPY', ['TAK', '다카마쓰']),
  C('요나고', 'yonago', '일본', 'JPY', ['YGJ', '요나고']),

  // ===== 대만 · 홍콩 · 마카오 · 중국 =====
  C('타이베이', 'taipei', '대만', 'TWD', ['TPE', '타오위안'], ['TSA', '쑹산']),
  C('가오슝', 'kaohsiung', '대만', 'TWD', ['KHH', '가오슝']),
  C('타이중', 'taichung', '대만', 'TWD', ['RMQ', '타이중']),
  C('홍콩', 'hong kong', '홍콩', 'HKD', ['HKG', '홍콩']),
  C('마카오', 'macau', '마카오', 'HKD', ['MFM', '마카오'], ['HKG', '홍콩']),
  C('상하이', 'shanghai', '중국', 'CNY', ['PVG', '푸둥'], ['SHA', '훙차오']),
  C('베이징', 'beijing', '중국', 'CNY', ['PEK', '서우두'], ['PKX', '다싱']),
  C('칭다오', 'qingdao', '중국', 'CNY', ['TAO', '칭다오']),
  C('장자제', 'zhangjiajie', '중국', 'CNY', ['DYG', '장자제']),
  C('옌지', 'yanji', '중국', 'CNY', ['YNJ', '옌지']),
  C('시안', 'xian', '중국', 'CNY', ['XIY', '시안']),
  C('청두', 'chengdu', '중국', 'CNY', ['TFU', '톈푸'], ['CTU', '솽류']),

  // ===== 동남아 =====
  C('다낭', 'da nang danang', '베트남', 'VND', ['DAD', '다낭']),
  C('호이안', 'hoi an', '베트남', 'VND', ['DAD', '다낭']),
  C('나트랑', 'nha trang', '베트남', 'VND', ['CXR', '깜라인']),
  C('달랏', 'da lat dalat', '베트남', 'VND', ['DLI', '리엔크엉']),
  C('하노이', 'hanoi', '베트남', 'VND', ['HAN', '노이바이']),
  C('호찌민', 'ho chi minh saigon', '베트남', 'VND', ['SGN', '떤선녓']),
  C('푸꾸옥', 'phu quoc', '베트남', 'VND', ['PQC', '푸꾸옥']),
  C('방콕', 'bangkok', '태국', 'THB', ['BKK', '수완나품'], ['DMK', '돈므앙']),
  C('파타야', 'pattaya', '태국', 'THB', ['BKK', '수완나품'], ['UTP', '우타파오']),
  C('치앙마이', 'chiang mai', '태국', 'THB', ['CNX', '치앙마이']),
  C('푸껫', 'phuket', '태국', 'THB', ['HKT', '푸껫']),
  C('코사무이', 'koh samui', '태국', 'THB', ['USM', '사무이']),
  C('싱가포르', 'singapore', '싱가포르', 'SGD', ['SIN', '창이']),
  C('세부', 'cebu', '필리핀', 'PHP', ['CEB', '막탄']),
  C('보홀', 'bohol', '필리핀', 'PHP', ['TAG', '팡라오']),
  C('보라카이', 'boracay', '필리핀', 'PHP', ['MPH', '카티클란']),
  C('마닐라', 'manila', '필리핀', 'PHP', ['MNL', '니노이 아키노']),
  C('클락', 'clark', '필리핀', 'PHP', ['CRK', '클락']),
  C('발리', 'bali denpasar', '인도네시아', null, ['DPS', '응우라라이']),
  C('코타키나발루', 'kota kinabalu', '말레이시아', null, ['BKI', '코타키나발루']),
  C('쿠알라룸푸르', 'kuala lumpur', '말레이시아', null, ['KUL', '쿠알라룸푸르']),

  // ===== 미주 · 대양주 =====
  C('괌', 'guam', '미국', 'USD', ['GUM', '괌']),
  C('사이판', 'saipan', '미국', 'USD', ['SPN', '사이판']),
  C('하와이', 'hawaii honolulu', '미국', 'USD', ['HNL', '호놀룰루']),
  C('로스앤젤레스', 'los angeles la', '미국', 'USD', ['LAX', '로스앤젤레스']),
  C('샌프란시스코', 'san francisco', '미국', 'USD', ['SFO', '샌프란시스코']),
  C('라스베이거스', 'las vegas', '미국', 'USD', ['LAS', '해리 리드']),
  C('시애틀', 'seattle', '미국', 'USD', ['SEA', '시애틀']),
  C('뉴욕', 'new york', '미국', 'USD', ['JFK', '존 F. 케네디'], ['EWR', '뉴어크']),
  C('시드니', 'sydney', '호주', 'AUD', ['SYD', '시드니']),
  C('멜버른', 'melbourne', '호주', 'AUD', ['MEL', '멜버른']),
  C('브리즈번', 'brisbane', '호주', 'AUD', ['BNE', '브리즈번']),

  // ===== 유럽 =====
  C('런던', 'london', '영국', 'GBP', ['LHR', '히스로'], ['LGW', '개트윅']),
  C('파리', 'paris', '프랑스', 'EUR', ['CDG', '샤를 드골'], ['ORY', '오를리']),
  C('니스', 'nice', '프랑스', 'EUR', ['NCE', '니스']),
  C('로마', 'rome roma', '이탈리아', 'EUR', ['FCO', '피우미치노']),
  C('밀라노', 'milan milano', '이탈리아', 'EUR', ['MXP', '말펜사']),
  C('베네치아', 'venice venezia', '이탈리아', 'EUR', ['VCE', '마르코 폴로']),
  C('피렌체', 'florence firenze', '이탈리아', 'EUR', ['FLR', '피렌체'], ['PSA', '피사']),
  C('바르셀로나', 'barcelona', '스페인', 'EUR', ['BCN', '엘프라트']),
  C('마드리드', 'madrid', '스페인', 'EUR', ['MAD', '바라하스']),
  C('리스본', 'lisbon lisboa', '포르투갈', 'EUR', ['LIS', '리스본']),
  C('프랑크푸르트', 'frankfurt', '독일', 'EUR', ['FRA', '프랑크푸르트']),
  C('뮌헨', 'munich', '독일', 'EUR', ['MUC', '뮌헨']),
  C('암스테르담', 'amsterdam', '네덜란드', 'EUR', ['AMS', '스히폴']),
  C('빈', 'vienna wien', '오스트리아', 'EUR', ['VIE', '빈']),
  C('프라하', 'prague praha', '체코', null, ['PRG', '바츨라프 하벨']),
  C('취리히', 'zurich', '스위스', null, ['ZRH', '취리히']),
]

// 출발 공항 (국내)
export const HOME_AIRPORTS = [
  { code: 'ICN', name: '인천' },
  { code: 'GMP', name: '김포' },
  { code: 'PUS', name: '김해' },
  { code: 'CJU', name: '제주' },
  { code: 'TAE', name: '대구' },
  { code: 'CJJ', name: '청주' },
  { code: 'MWX', name: '무안' },
]

// 입력한 글자로 도시 찾기: 한글 이름 · 영문 · 나라 · 공항 코드 어디에 있어도 찾아요.
// 이름이 입력한 글자로 시작하는 도시를 앞에 보여줘요.
export function searchCities(query, limit = 8) {
  const q = query.trim().toLowerCase()
  if (!q) return []
  const hit = (c) =>
    c.name.includes(q) ||
    c.en.includes(q) ||
    c.country.includes(q) ||
    c.airports.some((a) => a.code.toLowerCase() === q)
  const starts = (c) => (c.name.startsWith(q) || c.en.startsWith(q) ? 0 : 1)
  return CITIES.filter(hit)
    .sort((a, b) => starts(a) - starts(b))
    .slice(0, limit)
}

// 도시 이름으로 공항 목록 찾기 (도시 칸에 직접 입력한 이름이 목록과 같을 때도 공항 버튼이 나와요)
export const airportsOf = (cityName) =>
  CITIES.find((c) => c.name === (cityName || '').trim())?.airports || []

// SuggestInput에 넘길 모양으로 바꾼 도시 검색 결과
export const suggestCities = (query) =>
  searchCities(query).map((c) => ({
    key: c.name,
    label: c.name,
    sub: c.country,
    tag: c.airports.map((a) => a.code).join(' · '),
    value: c.name,
    city: c,
  }))

// 공항 코드 → 이름 (예: 'FUK' → '후쿠오카'). 목록에 없으면 ''
const AIRPORT_NAMES = new Map([
  ...HOME_AIRPORTS.map((a) => [a.code, a.name]),
  ...CITIES.flatMap((c) => c.airports.map((a) => [a.code, a.name])),
])
export const airportName = (code) => AIRPORT_NAMES.get((code || '').toUpperCase()) || ''

// 항공편 출발 · 도착 칸의 공항 버튼: 이 여행의 공항(출발 · 도착 · 도시의 다른 공항) + 국내 공항
export function flightAirports(trip) {
  const codes = [trip?.home, trip?.airport, ...airportsOf(trip?.dest).map((a) => a.code)]
  const seen = new Set()
  return [
    ...codes.filter(Boolean).map((code) => ({ code, name: airportName(code) })),
    ...HOME_AIRPORTS,
  ].filter((a) => !seen.has(a.code) && seen.add(a.code))
}
