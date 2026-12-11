// 입력 시트에 그릴 입력칸 목록 (프로토타입의 F 설정을 옮김)
// 항목: { key, label, type, options, tour }
//  - type: text(기본) / date / time / number / select / area(여러 줄) / currency / bool
//          payer(결제한 사람) / split(나눌 사람 체크) / localcur(현지 통화 기호 또는 ₩)
//          city(도시 자동완성) / airline(항공사 자동완성) / code(대문자 코드) / place(구글 장소 검색 버튼)
//          airport(공항 코드 + 공항 버튼, suggest: 'home' 국내 | 'dest' 도시의 공항 | 'flight' 여행 공항 + 국내)
//  - tour: true면 분류가 '투어'일 때만 보여요.
// extra: 화면에 칸은 없지만 같이 저장할 값 (예: 구글 장소 검색으로 얻은 좌표)
export const FORMS = {
  trip: {
    name: '여행',
    fields: [
      { key: 'title', label: '여행 이름 (예: 오사카 2박 3일)' },
      { key: 'dest', label: '도시', type: 'city' },
      { key: 'home', label: '출발 공항 코드', type: 'airport', suggest: 'home' },
      { key: 'airport', label: '도착 공항 코드', type: 'airport', suggest: 'dest' },
      { key: 'start', label: '시작일', type: 'date' },
      { key: 'end', label: '종료일', type: 'date' },
      { key: 'cur', label: '현지 통화', type: 'currency' },
      {
        key: 'rate',
        label: '고정 환율 (비우면 자동 환율 · 엔·동은 100단위 원화)',
        type: 'number',
      },
    ],
  },
  flights: {
    name: '항공편',
    fields: [
      { key: 'dir', label: '구분', type: 'select', options: ['가는 편', '오는 편', '기타'] },
      { key: 'air', label: '항공사', type: 'airline' },
      { key: 'no', label: '편명 (예: KE787)', type: 'code' },
      { key: 'from', label: '출발 공항', type: 'airport', suggest: 'flight' },
      { key: 'to', label: '도착 공항', type: 'airport', suggest: 'flight' },
      { key: 'date', label: '날짜', type: 'date' },
      { key: 'dep', label: '출발 시각', type: 'time' },
      { key: 'arr', label: '도착 시각', type: 'time' },
      { key: 'memo', label: '메모 (터미널 · 예약번호)', type: 'area' },
    ],
  },
  hotels: {
    name: '숙소',
    extra: ['placeId', 'lat', 'lng'],
    fields: [
      { key: 'name', label: '숙소 이름', type: 'place', placeType: 'lodging' },
      { key: 'addr', label: '주소' },
      { key: 'in', label: '체크인 날짜', type: 'date' },
      { key: 'cinT', label: '체크인 시각', type: 'time' },
      { key: 'out', label: '체크아웃 날짜', type: 'date' },
      { key: 'coutT', label: '체크아웃 시각', type: 'time' },
      { key: 'conf', label: '예약번호' },
      { key: 'memo', label: '메모', type: 'area' },
    ],
  },
  items: {
    name: '일정',
    extra: ['addr', 'placeId', 'lat', 'lng'],
    fields: [
      { key: 'date', label: '날짜', type: 'date' },
      { key: 'time', label: '시작 시각', type: 'time' },
      { key: 'endT', label: '종료(해산) 시각', type: 'time', tour: true },
      // 투어일 때는 상품명이라 장소 검색 없이 글자로만 받아요. (장소 검색은 집결 장소에서)
      { key: 'title', label: '장소 · 할 일 (투어는 상품명)', type: 'place', plainIfTour: true },
      {
        key: 'cat',
        label: '분류',
        type: 'select',
        options: ['관광', '식사', '쇼핑', '이동', '투어', '숙소', '기타'],
      },
      { key: 'meet', label: '집결 장소', type: 'place', tour: true },
      { key: 'op', label: '여행사 · 예약처', tour: true },
      { key: 'conf', label: '예약번호', tour: true },
      {
        key: 'course',
        label: '코스 · 일정표 (예약 페이지 일정을 붙여 넣어도 돼요. 줄 앞에 "07:40" 같은 시각)',
        type: 'area',
        tour: true,
      },
      { key: 'cost', label: '비용 (현지 통화)', type: 'number' },
      { key: 'link', label: '링크 (예약 · 상품 페이지 주소)', type: 'url' },
      { key: 'memo', label: '메모', type: 'area' },
    ],
  },
  expenses: {
    name: '지출',
    fields: [
      { key: 'title', label: '내용 (예: 야타이 저녁)' },
      { key: 'date', label: '날짜', type: 'date' },
      { key: 'amount', label: '금액', type: 'number' },
      { key: 'cur', label: '통화', type: 'localcur' },
      { key: 'payer', label: '결제한 사람', type: 'payer' },
      { key: 'split', label: '나눌 사람 (비우면 모두)', type: 'split' },
      { key: 'memo', label: '메모', type: 'area' },
    ],
  },
}
