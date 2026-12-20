// Bank metadata is kept in settings.customBanks for compatibility with Android schema 4.
// Usage data belongs to the corresponding bank even if an empty bank is later refilled.
export const DEFAULT_BANK = '我的题库';
function storedBanks(state) {
  return [...new Set([...state.questions.map(q => q.bank), ...(state.settings.customBanks || [])])];
}
export function bankNames(state) {
  const banks = storedBanks(state);
  return banks.length ? banks : [DEFAULT_BANK];
}
function checkBankOperation(state) {
  if (state.ui.exam && !state.ui.exam.finished) throw Error('请先完成当前考试');
}
function newName(state, name) {
  checkBankOperation(state);
  const bank = name.trim();
  if (!bank) throw Error('请输入题库名称');
  if (storedBanks(state).includes(bank) || state.studyDays.some(d => d.bank === bank)
      || state.examResults.some(e => e.bank === bank)) throw Error('已有同名题库或学习记录，请换一个名称');
  return bank;
}
export function switchBank(state, name) {
  const { ui } = state;
  if (!bankNames(state).includes(name)) throw Error('题库不存在');
  if (ui.bank === name) return;
  checkBankOperation(state);
  // The list permits arbitrary names, including reserved object keys, without collisions.
  const saved = ui.savedRounds || [];
  const previous = saved.find(r => r.bank === name);
  ui.savedRounds = saved.filter(r => r.bank !== name && r.bank !== ui.bank);
  if (ui.round && ui.round.bank === ui.bank && ui.round.ids.length) ui.savedRounds.push(ui.round);
  Object.assign(ui, { bank: name, category: previous?.category || '', order: previous?.order || ui.order,
    round: previous || null, review: null, historyResultId: null, search: '', reviewListScroll: 0, exam: null });
}
export function createBank(state, input) {
  const bank = newName(state, input);
  state.settings.customBanks = [...(state.settings.customBanks || []), bank];
  switchBank(state, bank);
}
export function renameBank(state, input) {
  const bank = newName(state, input);
  const source = state.ui.bank;
  const {ui} = state;
  for (const row of [...state.questions, ...state.studyDays, ...state.examResults, ...ui.savedRounds || [],
    ...ui.examPlans || [], ui.round, ui.exam]) if (row?.bank === source) row.bank = bank;
  state.settings.customBanks = [...(state.settings.customBanks || []).filter(x => x !== source), bank];
  ui.bank = bank;
}
export function deleteBank(state) {
  checkBankOperation(state);
  const source = state.ui.bank;
  if (!state.questions.some(q => q.bank !== source)) throw Error('请保留至少一个有题目的题库');
  switchBank(state, state.questions.find(q => q.bank !== source).bank);
  for (const key of ['questions', 'studyDays', 'examResults']) state[key] = state[key].filter(x => x.bank !== source);
  state.settings.customBanks = (state.settings.customBanks || []).filter(x => x !== source);
  for (const key of ['savedRounds', 'examPlans']) state.ui[key] = (state.ui[key] || []).filter(x => x.bank !== source);
}

export function dayRecord(state, bank, dateKey) {
  let day = state.studyDays.find(d => d.dateKey === dateKey && d.bank === bank);
  if (!day) { day = { dateKey, bank }; state.studyDays.push(day); }
  day.answeredCount ??= 0;
  day.correctCount ??= 0;
  day.examCount ??= 0;
  return day;
}
export function studyMonth(state, date, all = false) {
  const [year, month, day] = date.split('-').map(Number);
  const dates = new Map();
  const details = new Map(bankNames(state).map(name => [name, 0]));
  let total = 0, exams = 0;
  const active = new Set();
  for (const row of state.studyDays) {
    if (row.dateKey === date) details.set(row.bank, (details.get(row.bank) || 0) + (row.answeredCount || 0));
    if (!row.dateKey?.startsWith(date.slice(0, 8)) || (!all && row.bank !== state.ui.bank)) continue;
    total += row.answeredCount || 0;
    exams += row.examCount || 0;
    if (row.answeredCount || row.examCount) active.add(row.dateKey);
    dates.set(row.dateKey, (dates.get(row.dateKey) || 0) + (row.answeredCount || 0));
  }
  return { year, month, day, count: new Date(year, month, 0).getDate(), offset: (new Date(year, month - 1, 1).getDay() + 6) % 7,
    total, exams, active: active.size, dates, details, dayTotal: [...details.values()].reduce((a,b) => a+b,0) };
}
export function moveMonth(date, delta, today) {
  const [year, month, day] = date.split('-').map(Number);
  const end = new Date(year, month + delta, 0);
  const key = [end.getFullYear(), end.getMonth()+1, Math.min(day,end.getDate())].map(n=>String(n).padStart(2,'0')).join('-');
  return key < today ? key : today;
}

export function reminderTime(settings) {
  const {reminderHour = 20, reminderMinute = 30} = settings;
  return [reminderHour,reminderMinute].map(value => String(value).padStart(2,'0')).join(':');
}

// No OS tasks or background services: only fire in the chosen minute, once per local day.
export function dueReminder(state, day, now) {
  const {ui,settings} = state;
  if (!settings.dailyReminder || ui.reminded === day || (ui.exam && !ui.exam.finished)) return null;
  const time = reminderTime({reminderHour:now.getHours(),reminderMinute:now.getMinutes()});
  if (time !== reminderTime(settings)) return null;
  const messages = ['今天也来做几道题吧。','回顾昨天的错题，巩固一个知识点。','抽几分钟，继续上次的练习。'];
  return settings.customReminderMessage?.trim() || messages[now.getDate() % messages.length];
}
