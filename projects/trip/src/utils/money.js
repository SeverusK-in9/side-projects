// 통화와 금액 표시

// 현지 통화: 기호, 이름, 환율 단위(엔·동은 100단위로 고시돼요)
export const CUR = {
  JPY: { sym: '¥', name: '엔', unit: 100 },
  USD: { sym: '$', name: '달러', unit: 1 },
  EUR: { sym: '€', name: '유로', unit: 1 },
  TWD: { sym: 'NT$', name: '대만달러', unit: 1 },
  THB: { sym: '฿', name: '바트', unit: 1 },
  VND: { sym: '₫', name: '동', unit: 100 },
  CNY: { sym: '元', name: '위안', unit: 1 },
  HKD: { sym: 'HK$', name: '홍콩달러', unit: 1 },
  SGD: { sym: 'S$', name: '싱가포르달러', unit: 1 },
  PHP: { sym: '₱', name: '페소', unit: 1 },
  GBP: { sym: '£', name: '파운드', unit: 1 },
  AUD: { sym: 'A$', name: '호주달러', unit: 1 },
}

export const curOf = (code) => CUR[code] || CUR.JPY

// 12345.6 → "12,346"
export const n0 = (v) => Math.round(+v || 0).toLocaleString('ko-KR')

// 현지 통화 금액 → " · 약 12,000원" (환율이 없으면 빈 문자열)
// 지금은 여행 정보에 직접 넣은 환율만 써요. (자동 환율 기록은 나중 단계)
export function wonText(amount, trip) {
  const rate = +trip.rate
  if (!rate) return ''
  return ' · 약 ' + n0((amount * rate) / curOf(trip.cur).unit) + '원'
}
