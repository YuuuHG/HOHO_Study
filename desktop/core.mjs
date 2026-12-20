import { dayRecord, DEFAULT_BANK } from './study.mjs';
import { questionRows } from './questions.mjs';
export const TYPES = { single: '单选题', multiple: '多选题', true_false: '判断题' };
export function options(q) { return q.options || q.optionsRaw.split('///'); }
export function correctIndices(q) {
  return q.type === 'multiple' ? [...q.correctAnswer.toUpperCase()].map(x => x.charCodeAt(0) - 65)
    : options(q).flatMap((x, i) => x === q.correctAnswer ? [i] : []);
}
export function canGrade(q) {
  const indices = correctIndices(q);
  return indices.length > 0 && indices.every(i => i >= 0 && i < options(q).length)
    && (q.type !== 'multiple' || (new Set(indices).size === indices.length && new Set(options(q)).size === options(q).length));
}
export function grade(q, selected) {
  if (!canGrade(q) || !selected.length) return null;
  if (q.type !== 'multiple') return options(q)[selected[0]] === q.correctAnswer;
  return [...selected].sort((a, b) => a - b).join(',') === correctIndices(q).sort((a, b) => a - b).join(',');
}
export function answerLabel(q) {
  if (!canGrade(q)) return `答案待核对（原记录：${q.correctAnswer}）`;
  return correctIndices(q).map(i => `${String.fromCharCode(65 + i)}. ${options(q)[i]}`).join('\n');
}
export function emptyState() {
  return {
    desktopSchema: 1, schemaVersion: 4, questions: [], examResults: [], studyDays: [],
    settings: { themeMode: 'SYSTEM', fontScale: 1, customBanks: [] }, migration: null,
    ui: { tab: 'home', bank: DEFAULT_BANK, category: '', order: 'sequential', round: null, review: null, exam: null },
  };
}
export function validateState(state) {
  if (state?.desktopSchema !== 1 || !Array.isArray(state.questions)) throw Error('没有可读取的 HOHO 题库');
  const ids = new Set();
  for (const q of state.questions) {
    if (!Number.isSafeInteger(q.id) || ids.has(q.id)) throw Error('题目 ID 重复或无效');
    ids.add(q.id);
    if (typeof q.text !== 'string' || !q.text.trim() || !Object.hasOwn(TYPES,q.type) || !Array.isArray(q.options) || q.options.length < 2
      || !q.options.every(x => typeof x === 'string') || typeof q.correctAnswer !== 'string' || typeof q.bank !== 'string' || !q.bank.trim()) throw Error('备份中有不完整的题目');
    for (const key of ['answeredCount', 'correctCount', 'errorCount']) if (!Number.isFinite(q[key]) || q[key] < 0) throw Error('无效的学习计数');
  }
  if (!Array.isArray(state.examResults) || !Array.isArray(state.studyDays) || typeof state.ui?.bank !== 'string' || !state.ui.bank.trim()
      || !state.settings || typeof state.settings !== 'object' || Array.isArray(state.settings)) throw Error('备份结构不完整');
  const banks = state.settings.customBanks;
  if (banks != null && (!Array.isArray(banks) || !banks.every(name => typeof name === 'string' && name.trim())))
    throw Error('题库列表格式不正确');
  return state;
}
export function fromBackup(raw) {
  if (raw?.desktopSchema === 1) {
    const local = validateState(structuredClone(raw));
    if (!local.questions.length) throw Error('备份没有题目');
    return local;
  }
  if (raw?.schemaVersion && ![1, 2, 3, 4].includes(raw.schemaVersion)) throw Error('不支持此备份版本');
  const rows = Array.isArray(raw) ? raw : raw?.questions;
  if (!Array.isArray(rows) || !rows.length) throw Error('备份没有题目');
  const questions = rows.map((q, i) => ({
    ...q, id: q.id ?? i + 1, type: q.type || 'single', text: q.text,
    options: q.options || q.optionsRaw?.split('///'), bank: q.bank || DEFAULT_BANK, category: q.category || '未分类',
    explanation: q.explanation || '', tagsRaw: q.tagsRaw ?? q.tags ?? '', needsReview: Boolean(q.needsReview),
    isError: Boolean(q.isError), isMastered: Boolean(q.isMastered), isFavorite: Boolean(q.isFavorite),
    errorCount: q.errorCount ?? 0, answeredCount: q.answeredCount ?? 0, correctCount: q.correctCount ?? 0,
    userSelectedAnswer: q.userSelectedAnswer ?? null, isLastAnswerCorrect: q.isLastAnswerCorrect == null ? null : Boolean(q.isLastAnswerCorrect),
    timestamp: q.timestamp ?? 0,
  }));
  return validateState({ desktopSchema: 1, schemaVersion: 4, questions,
    examResults: raw.examResults || [], studyDays: raw.studyDays || [],
    settings: { themeMode: 'SYSTEM', fontScale: 1, ...raw.settings },
    migration: raw.migration || null,
    ui: { tab: 'home', bank: questions[0].bank, category: '', order: 'sequential', round: null, review: null, exam: null },
  });
}
export function toBackup(state) {
  if (!state.questions.length) throw Error('请先导入题目，再导出备份');
  return { schemaVersion: 4, exportedAt: Date.now(), questions: structuredClone(state.questions),
    examResults: structuredClone(state.examResults), studyDays: structuredClone(state.studyDays), settings: structuredClone(state.settings) };
}
// A question import is an append-only operation, distinct from restoring a full backup.
export function appendQuestions(state, raw, target) {
  if (state.ui.bank !== target || (state.ui.exam && !state.ui.exam.finished)) throw Error('题库状态已变更，请重新选择文件');
  const maxId = state.questions.reduce((m,q)=>Math.max(m,q.id),0);
  const incoming = questionRows(raw).map((q,i)=>({...q,id:maxId+i+1, bank:target}));
  const items = fromBackup({questions:incoming}).questions;
  const round = state.ui.round;
  state.questions = state.questions.concat(items);
  if (round && round.bank === target) {
    const ids = items.filter(q => !round.category || q.category===round.category).map(q=>q.id);
    round.ids = round.ids.concat(round.order === 'random' ? shuffled(ids) : ids);
  }
  return items.length;
}
export function filtered(state, { errors = false, favorites = false, unmastered = false, category = state.ui.category, search = '' } = {}) {
  const query = search.trim().toLocaleLowerCase();
  return state.questions.filter(q => q.bank === state.ui.bank && (!category || q.category === category)
    && (!errors || q.isError) && (!favorites || q.isFavorite) && (!unmastered || !q.isMastered)
    && (!query || `${q.text} ${q.category} ${q.options.join(' ')}`.toLocaleLowerCase().includes(query))).sort((a, b) => a.id - b.id);
}
export function shuffled(items, random = Math.random) {
  const result = [...items];
  for (let i = result.length - 1; i > 0; i--) { const j = Math.floor(random() * (i + 1)); [result[i], result[j]] = [result[j], result[i]]; }
  return result;
}
export function startRound(state) {
  const ids = filtered(state).map(q => q.id);
  state.ui.round = { bank: state.ui.bank, category: state.ui.category, order: state.ui.order,
    ids: state.ui.order === 'random' ? shuffled(ids) : ids, index: 0, answers: {}, startedAt: Date.now(), explicit: true };
  return state.ui.round;
}
export function ensureRound(state) {
  const round = state.ui.round;
  if (!round || round.bank !== state.ui.bank || round.category !== state.ui.category || round.order !== state.ui.order) {
    const created = startRound(state);
    created.explicit = false;
    for (const q of filtered(state)) if (q.userSelectedAnswer != null && q.isLastAnswerCorrect != null) {
      const chosen = q.userSelectedAnswer.split('///');
      created.answers[q.id] = { selected: options(q).flatMap((x, i) => chosen.includes(x) ? [i] : []), submitted: true, result: q.isLastAnswerCorrect };
    }
  }
  return state.ui.round;
}
export function localDate(now = new Date()) {
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
}
export function submit(state, q, selected, mode = 'practice') {
  const result = grade(q, selected);
  if (result == null) return null;
  const day = dayRecord(state, q.bank, localDate());
  day.answeredCount++; if (result) day.correctCount++;
  if (mode === 'review') { if (q.isError) q.isMastered = result; return result; }
  q.answeredCount++;
  if (result) q.correctCount++; else q.errorCount++;
  q.isMastered = q.isError && result;
  q.isError = q.isError || !result;
  if (mode !== 'exam') {
    q.userSelectedAnswer = selected.map(i => options(q)[i]).join('///');
    q.isLastAnswerCorrect = result;
  }
  q.timestamp = Date.now();
  return result;
}
export const examTypes = ['single', 'true_false', 'multiple'];
export function pools(state) {
  const result = { single: [], true_false: [], multiple: [] };
  for (const q of state.questions) if (q.bank === state.ui.bank && canGrade(q) && new Set(options(q)).size === options(q).length) result[q.type].push(q);
  return result;
}
export const points = value => String(value / 100);
export function examDefaults(state, available) {
  const saved = state.ui.examPlans?.find(p => p.bank === state.ui.bank);
  const sections = examTypes.map(type => {
    const max = available[type].length;
    const old = saved?.sections.find(s => s.type === type);
    return { type, enabled: max > 0 && (old?.enabled ?? true), count: Math.min(max, old?.count || (type === 'multiple' ? 20 : 50)),
      pointsHundredths: old?.pointsHundredths || (type === 'multiple' ? 100 : 80) };
  });
  return { bank: state.ui.bank, sections, minutes: saved?.minutes || 60 };
}
export function checkPlan(plan, available) {
  let total = 0, score = 0;
  const seen = new Set();
  for (const s of plan.sections) {
    if (!s.enabled) continue;
    const max = available[s.type]?.length || 0;
    if (!Number.isInteger(s.count) || s.count < 1 || s.count > max || seen.has(s.type))
      throw Error(TYPES[s.type] + '题量应为 1 至 ' + max + ' 道');
    if (!Number.isInteger(s.pointsHundredths) || s.pointsHundredths < 1 || s.pointsHundredths > 99999)
      throw Error(TYPES[s.type] + '每题分值应为 0.01 至 999.99，最多两位小数');
    total += s.count;
    score += s.count * s.pointsHundredths;
    seen.add(s.type);
  }
  if (!total) throw Error('请至少选择一种有可用题目的题型');
  if (!Number.isInteger(plan.minutes) || plan.minutes < 1 || plan.minutes > 180) throw Error('考试时长应为 1 至 180 分钟的整数');
  return {total, score};
}
export function startExam(state, count = 50, minutes = 60) {
  if (state.ui.exam && !state.ui.exam.finished) throw Error('请先完成当前考试');
  const available = pools(state);
  let questions, weights;
  if (typeof count === 'object') {
    const plan = count;
    if (state.ui.bank !== plan.bank) throw Error('题库已变化，请重新选择');
    checkPlan(plan, available);
    const enabled = plan.sections.filter(s => s.enabled);
    questions = shuffled(enabled.flatMap(s => shuffled(available[s.type]).slice(0,s.count)));
    weights = Object.fromEntries(enabled.map(s => [s.type,s.pointsHundredths]));
    minutes = plan.minutes;
    state.ui.examPlans = [...(state.ui.examPlans || []).filter(p => p.bank !== plan.bank), plan];
  } else questions = shuffled(Object.values(available).flat()).slice(0, count);
  state.ui.exam = { bank: state.ui.bank, ids: questions.map(q => q.id), weights, index: 0, answers: {}, startedAt: Date.now(), deadline: Date.now() + minutes * 60000, finished: false };
  return state.ui.exam;
}
export function examDetails(result) {
  try { const rows = JSON.parse(result.detailsJson); return Array.isArray(rows) ? rows : []; } catch { return []; }
}
function examScore(result, details) {
  if (!details.length || details.length !== result.totalQuestions || !details.every(r => Number.isInteger(r.pointsHundredths) && r.pointsHundredths > 0))
    return { earned: Math.floor(result.correctAnswers * 100 / Math.max(1, result.totalQuestions)) * 100, total: 10000 };
  const earned = details.reduce((n,r) => n + (r.isCorrect ? r.pointsHundredths : 0), 0);
  return { earned, total: details.reduce((n,r) => n + r.pointsHundredths, 0) };
}
export function scoreLabel(result, details = examDetails(result)) {
  const {earned,total} = examScore(result, details);
  return points(earned) + ' / ' + points(total) + ' 分';
}
export function finishExam(state) {
  const exam = state.ui.exam;
  if (!exam || exam.finished) return;
  const byId = new Map(state.questions.map(q => [q.id,q]));
  let correct = 0;
  const details = exam.ids.map(id => {
    const q = byId.get(id);
    const selected = exam.answers[id]?.selected || [];
    const result = grade(q, selected) === true;
    if (result) correct++;
    submit(state, q, selected, 'exam');
    return { questionId: id, pointsHundredths: exam.weights?.[q.type], text: q.text, options: options(q), correctAnswer: q.correctAnswer,
      selectedAnswers: selected.map(i => options(q)[i]), explanation: q.explanation, category: q.category, type: q.type, isCorrect: result };
  });
  exam.finished = true;
  exam.correct = correct;
  const durationSeconds = Math.max(0, Math.floor((Math.min(Date.now(), exam.deadline) - exam.startedAt) / 1000));
  state.examResults.unshift({ id: Math.max(0, ...state.examResults.map(x => x.id || 0)) + 1, bank: exam.bank,
    date: Date.now(), totalQuestions: exam.ids.length, correctAnswers: correct, durationSeconds, category: '综合模拟', detailsJson: JSON.stringify(details) });
  const day = dayRecord(state, exam.bank, localDate());
  day.examCount++;
  const {earned,total} = examScore(state.examResults[0],details);
  return Math.floor(earned * 100 / Math.max(1,total));
}
