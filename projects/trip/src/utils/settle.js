// 정산 계산 (프로토타입의 settle()을 옮김)
import { curOf } from './money.js'

// 지출 하나를 원화로 바꿔요. 원화 지출은 그대로, 현지 통화 지출은 "입력할 때 저장한 환율"로 계산해요.
export function krw(e, trip) {
  const amount = +e.amount || 0
  if (e.cur === '₩') return amount
  return (amount * (+e.rate || +trip.rate || 0)) / curOf(trip.cur).unit
}

/**
 * 누가 얼마를 냈고(paid), 얼마만큼 썼고(share), 그래서 얼마를 받거나 보내야 하는지(bal) 계산해요.
 * 송금 목록(tr)은 "가장 많이 보내야 하는 사람 → 가장 많이 받아야 하는 사람" 순서로 짝지어서
 * 송금 횟수를 줄여요. (그리디 방식)
 */
export function settle(trip, expenses) {
  const members = trip.members || []
  const bal = {}
  const paid = {}
  const share = {}
  const add = (obj, k, v) => (obj[k] = (obj[k] || 0) + v)
  for (const m of members) bal[m] = bal[m] || 0

  for (const e of expenses) {
    const w = krw(e, trip)
    if (!w || !e.payer) continue
    const sp = e.split && e.split.length ? e.split : members // 비우면 모두 나눠요
    if (!sp.length) continue
    add(paid, e.payer, w)
    add(bal, e.payer, w)
    for (const m of sp) {
      add(share, m, w / sp.length)
      add(bal, m, -w / sp.length)
    }
  }

  // 받을 사람(+)과 보낼 사람(-)으로 나눠서 큰 금액부터 맞춰요.
  const cr = []
  const de = []
  for (const k in bal) {
    if (bal[k] > 0.5) cr.push([k, bal[k]])
    else if (bal[k] < -0.5) de.push([k, -bal[k]])
  }
  cr.sort((a, b) => b[1] - a[1])
  de.sort((a, b) => b[1] - a[1])

  const tr = []
  let i = 0
  let j = 0
  while (i < de.length && j < cr.length) {
    const x = Math.min(de[i][1], cr[j][1])
    tr.push([de[i][0], cr[j][0], x])
    de[i][1] -= x
    cr[j][1] -= x
    if (de[i][1] < 0.5) i++
    if (cr[j][1] < 0.5) j++
  }
  return { bal, paid, share, tr }
}

// 송금 금액은 10원 단위로 반올림해서 보여줘요.
export const round10 = (x) => Math.round(x / 10) * 10
