import { TYPES, checkPlan, examDefaults, examTypes, points, pools, localDate } from '../core.mjs';
import { bankNames, studyMonth, reminderTime } from '../study.mjs';

export const escape = value => String(value ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);
export const button = (label, action, cls = 'secondary', extra = '') => `<button class="${cls}" data-action="${action}" ${extra}>${label}</button>`;
export const selectedAttr = flag => flag ? ' selected' : '';
export const bankLabel = name => `<span class="bank-name" title="${escape(name)}"><span>${escape(name)}</span></span>`;
export const selector = (state, id = 'bank', all = false) => `<select id="${id}" aria-label="${id === 'bank' ? '当前题库' : '日历显示范围'}" ${state.ui.exam && !state.ui.exam.finished ? 'disabled' : ''}>
  ${id === 'calendar-bank' ? `<option value=""${selectedAttr(all)}>全部题库</option>` : ''}${bankNames(state).map(name => `<option value="${escape(name)}"${selectedAttr(!all && state.ui.bank === name)}>${escape(id === 'calendar-bank' && name === '全部题库' ? '单库：' + name : name)}</option>`).join('')}</select>`;

const measureNames = new ResizeObserver(entries => {
  for (const {target} of entries) {
    const overflow = target.firstElementChild.offsetWidth - target.clientWidth;
    target.classList.toggle('long-name', overflow > 1);
    target.style.setProperty('--overflow', -overflow + 'px');
    if (overflow > 1) target.tabIndex = 0;
    else target.removeAttribute('tabindex');
  }
});
export function observeBankNames(root) {
  measureNames.disconnect();
  root.querySelectorAll('.bank-name').forEach(el => measureNames.observe(el));
}

export function reminderForm(settings) {
  return `<section class="settings-section"><h2>学习提醒</h2>
    <div class="setting-row">
      <div><h3><label for="daily-reminder">每日刷题提醒</label></h3><p id="reminder-hint">仅在 HOHO 打开时显示应用内提示，考试期间不打扰。</p></div>
      <input type="checkbox" id="daily-reminder" aria-describedby="reminder-hint" ${settings.dailyReminder?'checked':''}>
    </div>
    <div class="setting-row"><label for="reminder-time">提醒时间</label>
      <input type="time" required id="reminder-time" value="${escape(reminderTime(settings))}"></div>
    <div class="setting-row"><label for="reminder-message">鼓励语</label>
      <input id="reminder-message" type="text" maxlength="100" placeholder="留空时自动轮换鼓励语" value="${escape(settings.customReminderMessage)}"></div>
  </section>`;
}

export function calendar(state, date, all) {
  const today = localDate();
  const m = studyMonth(state, date, all);
  const cells = Array.from({length:m.count}, (_,i) => {
    const key = date.slice(0,8) + String(i+1).padStart(2,'0');
    const count = m.dates.get(key) || 0;
    return button(`<span>${i+1}</span>${count ? `<small>${count}</small>` : ''}`, 'day:'+key, 'day'+(count?' studied':''),
      `aria-label="${m.month} 月 ${i+1} 日，作答 ${count} 题" aria-pressed="${date===key}" ${key===today?'aria-current="date"':''} ${key>today?'disabled':''}`);
  });
  return `<section class="calendar" aria-labelledby="calendar-heading">
    <div class="section-title"><h2 id="calendar-heading">学习日历</h2>${selector(state,'calendar-bank',all)}</div>
    <div class="calendar-layout">
    <div>
      <div class="month-bar"><strong>${m.year} 年 ${m.month} 月</strong>
      <div class="actions">
        ${button('‹','month:-1','quiet small','aria-label="上个月"')}
        ${button('今天','today','secondary small',date === today ? 'disabled' : '')}
        ${button('›','month:1','quiet small',`aria-label="下个月" ${date.slice(0,7) === today.slice(0,7) ? 'disabled' : ''}`)}
      </div></div>
      <div class="month-grid" data-month="${date.slice(0,7)}">${[...'一二三四五六日'].map(s => `<span>${s}</span>`).join('')}${'<i></i>'.repeat(m.offset)}${cells.join('')}</div>
    </div>
    <div class="day-details" aria-live="polite">
      <div class="month-bar"><strong>${m.month} 月 ${m.day} 日${date===today?' · 今天':''}</strong><strong class="ink">共 ${m.dayTotal} 题</strong></div>
      ${[...m.details].map(([name,num])=>`<div class="bank-entry${name===state.ui.bank?' ink':''}">${bankLabel(name)}<span>${num} 题</span></div>`).join('')}
      <p class="month-note">${all?'全部题库':'当前题库'}本月</p><p class="month-totals">${m.total} 题 · ${m.active} 天 · ${m.exams} 场考试</p>
    </div></div>
  </section>`;
}

export function planForm(state) {
  const available = pools(state);
  const initial = examDefaults(state, available);
  return `<section class="exam-plan" aria-label="自定义试卷">
    <div class="exam-row plan-heading"><span>题型</span><span>题量</span><span>每题分值</span></div>
    ${initial.sections.map(({type,enabled,count,pointsHundredths})=>{
      const max = available[type].length;
      const level = TYPES[type];
      const disable = enabled ? '' : 'disabled';
      return `<div class="exam-row">
        <label><input type="checkbox" id="exam-enable-${type}" ${max?'':'disabled'} ${enabled?'checked':''}><span>${level} <small class="muted">可选 ${max}</small></span></label>
        <div class="stepper">
        ${button('−','less:'+type,'quiet small',`aria-label="减少${level}" ${disable}`)}
        <input type="number" id="exam-count-${type}" min="1" step="1" max="${max}" value="${count}" aria-label="${level}题量" ${disable}>
        ${button('+','more:'+type,'quiet small',`aria-label="增加${level}" ${disable}`)}
        </div>
        <input id="exam-points-${type}" type="number" step="0.01" min="0.01" max="999.99" value="${points(pointsHundredths)}" aria-label="${level}每题分值" ${disable}>
      </div>`;
    }).join('')}
    <div class="exam-row duration-row"><label for="exam-minutes">考试时长</label><div class="stepper">
      ${button('−','less:minutes','quiet small','aria-label="减少考试时长"')}
      <input id="exam-minutes" type="number" value="${initial.minutes}" min="1" max="180" step="1" aria-label="考试时长">
      ${button('+','more:minutes','quiet small','aria-label="增加考试时长"')}
    </div><span class="muted">分钟</span></div>
    <div class="plan-total"><strong id="exam-total" aria-live="polite"></strong>${button('开始考试','exam-start','primary')}</div>
  </section>`;
}
export function editPlan(state) {
  const form = document.querySelector('.exam-plan');
  if (!form) return;
  function stepper(input, name, enabled) {
    input.disabled = !enabled;
    const value = Number(input.value);
    form.querySelector(`[data-action="less:${name}"]`).disabled = !enabled || value <= Number(input.min);
    form.querySelector(`[data-action="more:${name}"]`).disabled = !enabled || value >= Number(input.max);
  }
  const sections = examTypes.map(type=>{
    const enabled = form.querySelector('#exam-enable-'+type).checked;
    const qty = form.querySelector('#exam-count-'+type);
    const score = form.querySelector('#exam-points-'+type);
    score.disabled = !enabled;
    stepper(qty, type, enabled);
    return { type, enabled, count: enabled ? Number(qty.value) : Number(qty.defaultValue),
      pointsHundredths: !enabled ? Math.round(Number(score.defaultValue)*100)
        : /^(?:[0-9]{1,3}(?:\.[0-9]{0,2})?|\.[0-9]{1,2})$/.test(score.value) ? Math.round(Number(score.value)*100) : null };
  });
  const minutes = form.querySelector('#exam-minutes');
  stepper(minutes, 'minutes', true);
  const plan = {bank:state.ui.bank, sections, minutes:Number(minutes.value)};
  const totalLabel = form.querySelector('#exam-total');
  const start = form.querySelector('[data-action="exam-start"]');
  try {
    const {total,score} = checkPlan(plan,pools(state));
    totalLabel.textContent = `共 ${total} 题 · 总分 ${points(score)} 分`;
    start.disabled = false;
    return plan;
  } catch (error) {
    totalLabel.textContent = error.message;
    start.disabled = true;
    return null;
  }
}
